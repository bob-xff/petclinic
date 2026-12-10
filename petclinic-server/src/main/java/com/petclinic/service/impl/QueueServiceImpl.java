package com.petclinic.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.dto.QueueCallRequest;
import com.petclinic.dto.QueueScreenVO;
import com.petclinic.entity.*;
import com.petclinic.mapper.*;
import com.petclinic.security.SecurityUtils;
import com.petclinic.security.datascope.DataScope;
import com.petclinic.service.QueueService;
import com.petclinic.websocket.QueueWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 门诊排队叫号调度服务实现 (支撑 3 诊室并行与大屏实时推送)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QueueServiceImpl extends ServiceImpl<ClinicQueueTicketMapper, ClinicQueueTicket> implements QueueService {

    private final QueueWebSocketHandler queueWebSocketHandler;
    private final ClinicVisitMapper clinicVisitMapper;
    private final ClinicAppointmentMapper clinicAppointmentMapper;
    private final ClinicDeptMapper clinicDeptMapper;
    private final ClinicDoctorMapper clinicDoctorMapper;
    private final SysUserMapper sysUserMapper;
    private final PetInfoMapper petInfoMapper;
    private final PetOwnerMapper petOwnerMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClinicQueueTicket callNext(QueueCallRequest request) {
        String roomNo = StrUtil.blankToDefault(request.getRoomNo(), request.getRoomNumber());
        Long targetDeptId = request.getDeptId();
        if (targetDeptId == null && StrUtil.isNotBlank(roomNo)) {
            ClinicDept dept = clinicDeptMapper.selectOne(new LambdaQueryWrapper<ClinicDept>()
                    .eq(ClinicDept::getRoomNo, roomNo)
                    .last("LIMIT 1"));
            if (dept != null) {
                targetDeptId = dept.getId();
            }
        }
        if (targetDeptId == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "科室或诊室编号不能为空");
        }

        Long targetDoctorId = request.getDoctorId();
        if (targetDoctorId == null) {
            targetDoctorId = SecurityUtils.getCurrentDoctorIdFromToken();
        }
        if (targetDoctorId == null) {
            ClinicDoctor deptDoc = clinicDoctorMapper.selectOne(new LambdaQueryWrapper<ClinicDoctor>()
                    .eq(ClinicDoctor::getDeptId, targetDeptId)
                    .eq(ClinicDoctor::getStatus, 1)
                    .last("LIMIT 1"));
            if (deptDoc != null) {
                targetDoctorId = deptDoc.getId();
            }
        }

        ClinicQueueTicket claimedTicket = null;

        // 通过 CAS 状态条件更新防止并发叫号冲突（最多重试 3 次）
        for (int attempt = 0; attempt < 3; attempt++) {
            ClinicQueueTicket nextTicket = lambdaQuery()
                    .eq(ClinicQueueTicket::getDeptId, targetDeptId)
                    .eq(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.WAITING)
                    .orderByAsc(ClinicQueueTicket::getId)
                    .last("LIMIT 1")
                    .one();

            if (nextTicket == null) {
                nextTicket = lambdaQuery()
                        .eq(ClinicQueueTicket::getDeptId, targetDeptId)
                        .eq(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.PASSED)
                        .orderByAsc(ClinicQueueTicket::getId)
                        .last("LIMIT 1")
                        .one();
            }

            if (nextTicket == null) {
                log.info("科室 [{}] 当前无等待候诊患者", targetDeptId);
                return null;
            }

            int currentCallCount = nextTicket.getCallCount() != null ? nextTicket.getCallCount() + 1 : 1;
            LocalDateTime now = LocalDateTime.now();
            boolean claimed = lambdaUpdate()
                    .set(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.CALLING)
                    .set(ClinicQueueTicket::getCallCount, currentCallCount)
                    .set(ClinicQueueTicket::getCallTime, now)
                    .eq(ClinicQueueTicket::getId, nextTicket.getId())
                    .in(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.WAITING, StatusConstant.QueueTicket.PASSED)
                    .update();

            if (claimed) {
                nextTicket.setStatus(StatusConstant.QueueTicket.CALLING);
                nextTicket.setCallCount(currentCallCount);
                nextTicket.setCallTime(now);
                claimedTicket = nextTicket;
                break;
            }
        }

        if (claimedTicket == null) {
            throw new BusinessException(ErrorCode.QUEUE_TICKET_NOT_FOUND, "当前号源已被其他诊室抢先呼叫，请重试");
        }

        ClinicVisit visit = clinicVisitMapper.selectOne(new LambdaQueryWrapper<ClinicVisit>()
                .eq(ClinicVisit::getAppointmentId, claimedTicket.getAppointmentId()));
        if (visit != null) {
            visit.setStatus(StatusConstant.Visit.CONSULTING);
            visit.setStartTime(LocalDateTime.now());
            if (targetDoctorId != null) {
                visit.setDoctorId(targetDoctorId);
            }
            clinicVisitMapper.updateById(visit);
        }

        queueWebSocketHandler.broadcastRoomCall(roomNo, claimedTicket);
        queueWebSocketHandler.broadcastScreenUpdate(getScreenData());

        log.info("诊室 [{}] 成功呼叫就诊号票: [{}], 累计呼叫: {} 次",
                roomNo, claimedTicket.getTicketNo(), claimedTicket.getCallCount());
        return claimedTicket;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean passTicket(Long ticketId) {
        ClinicQueueTicket ticket = getById(ticketId);
        if (ticket == null) {
            throw new BusinessException(ErrorCode.QUEUE_TICKET_NOT_FOUND);
        }

        int callCount = ticket.getCallCount() != null ? ticket.getCallCount() : 1;
        if (callCount < 2) {
            ticket.setStatus(StatusConstant.QueueTicket.PASSED);
            updateById(ticket);
            log.info("号票 [{}] 呼叫未到，标记顺延 passed", ticket.getTicketNo());
        } else {
            ticket.setStatus(StatusConstant.QueueTicket.REQUEUE);
            updateById(ticket);

            clinicVisitMapper.update(null, new LambdaUpdateWrapper<ClinicVisit>()
                    .set(ClinicVisit::getStatus, StatusConstant.Visit.PASSED)
                    .eq(ClinicVisit::getAppointmentId, ticket.getAppointmentId()));

            log.info("号票 [{}] 累计呼叫达上限，转入待重排 requeue", ticket.getTicketNo());
        }

        queueWebSocketHandler.broadcastScreenUpdate(getScreenData());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean requeueTicket(Long ticketId) {
        ClinicQueueTicket ticket = getById(ticketId);
        if (ticket == null) {
            throw new BusinessException(ErrorCode.QUEUE_TICKET_NOT_FOUND);
        }

        ticket.setStatus(StatusConstant.QueueTicket.WAITING);
        ticket.setCallCount(0);
        updateById(ticket);

        clinicVisitMapper.update(null, new LambdaUpdateWrapper<ClinicVisit>()
                .set(ClinicVisit::getStatus, StatusConstant.Visit.WAITING)
                .eq(ClinicVisit::getAppointmentId, ticket.getAppointmentId()));

        queueWebSocketHandler.broadcastScreenUpdate(getScreenData());
        log.info("号票 [{}] 已重新激活入队 waiting", ticket.getTicketNo());
        return true;
    }

    @Override
    @DataScope(ignore = true)
    public QueueScreenVO getScreenData() {
        boolean staffView = SecurityUtils.isStaff();
        List<ClinicDept> depts = clinicDeptMapper.selectList(new LambdaQueryWrapper<ClinicDept>()
                .eq(ClinicDept::getStatus, 1)
                .last("LIMIT 3"));

        List<ClinicQueueTicket> waitingTickets = lambdaQuery()
                .in(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.WAITING, StatusConstant.QueueTicket.PASSED)
                .orderByAsc(ClinicQueueTicket::getId)
                .last("LIMIT 20")
                .list();

        List<ClinicQueueTicket> requeueTickets = lambdaQuery()
                .in(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.REQUEUE, StatusConstant.QueueTicket.PASSED)
                .orderByDesc(ClinicQueueTicket::getUpdateTime)
                .last("LIMIT 20")
                .list();

        List<Long> deptIds = depts.stream().map(ClinicDept::getId).toList();
        Map<Long, ClinicQueueTicket> activeByDept = new HashMap<>();
        if (!deptIds.isEmpty()) {
            List<ClinicQueueTicket> activeTickets = lambdaQuery()
                    .in(ClinicQueueTicket::getDeptId, deptIds)
                    .in(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.CALLING, StatusConstant.QueueTicket.CONSULTING)
                    .orderByDesc(ClinicQueueTicket::getCallTime)
                    .list();
            for (ClinicQueueTicket t : activeTickets) {
                activeByDept.putIfAbsent(t.getDeptId(), t);
            }
        }

        // 批量装配预约、宠物、科室主治医师，避免 N+1 查询
        Set<Long> allAppointmentIds = new HashSet<>();
        activeByDept.values().stream().map(ClinicQueueTicket::getAppointmentId).filter(Objects::nonNull).forEach(allAppointmentIds::add);
        waitingTickets.stream().map(ClinicQueueTicket::getAppointmentId).filter(Objects::nonNull).forEach(allAppointmentIds::add);
        requeueTickets.stream().map(ClinicQueueTicket::getAppointmentId).filter(Objects::nonNull).forEach(allAppointmentIds::add);

        Map<Long, ClinicAppointment> appointmentMap = allAppointmentIds.isEmpty() ? Collections.emptyMap() :
                clinicAppointmentMapper.selectBatchIds(allAppointmentIds).stream()
                        .collect(Collectors.toMap(ClinicAppointment::getId, Function.identity(), (a, b) -> a));

        Set<Long> petIds = appointmentMap.values().stream().map(ClinicAppointment::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, PetInfo> petMap = petIds.isEmpty() ? Collections.emptyMap() :
                petInfoMapper.selectBatchIds(petIds).stream()
                        .collect(Collectors.toMap(PetInfo::getId, Function.identity(), (a, b) -> a));

        Set<Long> ownerIds = appointmentMap.values().stream().map(ClinicAppointment::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, PetOwner> ownerMap = (staffView && !ownerIds.isEmpty()) ?
                petOwnerMapper.selectBatchIds(ownerIds).stream()
                        .collect(Collectors.toMap(PetOwner::getId, Function.identity(), (a, b) -> a))
                : Collections.emptyMap();

        List<ClinicDoctor> deptDoctors = deptIds.isEmpty() ? Collections.emptyList() :
                clinicDoctorMapper.selectList(new LambdaQueryWrapper<ClinicDoctor>().in(ClinicDoctor::getDeptId, deptIds));
        Map<Long, ClinicDoctor> doctorByDept = new HashMap<>();
        for (ClinicDoctor d : deptDoctors) {
            doctorByDept.putIfAbsent(d.getDeptId(), d);
        }
        Set<Long> doctorIdsFromApps = appointmentMap.values().stream().map(ClinicAppointment::getDoctorId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ClinicDoctor> doctorById = doctorIdsFromApps.isEmpty() ? Collections.emptyMap() :
                clinicDoctorMapper.selectBatchIds(doctorIdsFromApps).stream()
                        .collect(Collectors.toMap(ClinicDoctor::getId, Function.identity(), (a, b) -> a));

        Set<Long> docUserIds = new HashSet<>();
        doctorByDept.values().stream().map(ClinicDoctor::getUserId).filter(Objects::nonNull).forEach(docUserIds::add);
        doctorById.values().stream().map(ClinicDoctor::getUserId).filter(Objects::nonNull).forEach(docUserIds::add);
        ownerMap.values().stream().map(PetOwner::getUserId).filter(Objects::nonNull).forEach(docUserIds::add);
        Map<Long, SysUser> docUserMap = docUserIds.isEmpty() ? Collections.emptyMap() :
                sysUserMapper.selectBatchIds(docUserIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));

        Map<Long, ClinicDept> allDeptMap = clinicDeptMapper.selectList(null).stream()
                .collect(Collectors.toMap(ClinicDept::getId, Function.identity(), (a, b) -> a));

        List<QueueScreenVO.RoomCallingVO> roomCallingList = new ArrayList<>();
        for (ClinicDept dept : depts) {
            ClinicQueueTicket callingTicket = activeByDept.get(dept.getId());
            ClinicDoctor dutyDoc = doctorByDept.get(dept.getId());
            Long doctorId = dutyDoc != null ? dutyDoc.getId() : null;
            Long ticketId = null;
            String ticketNo = "--";
            String maskedPetName = "--";
            String petSpecies = null;
            String petName = null;
            String ownerName = null;
            Integer callCount = null;
            String ticketStatus = null;
            String doctorName = resolveDoctorName(dutyDoc, docUserMap);

            if (callingTicket != null) {
                ticketId = callingTicket.getId();
                ticketNo = callingTicket.getTicketNo();
                callCount = callingTicket.getCallCount();
                ticketStatus = callingTicket.getStatus();
                ClinicAppointment app = appointmentMap.get(callingTicket.getAppointmentId());
                if (app != null) {
                    PetInfo pet = petMap.get(app.getPetId());
                    maskedPetName = maskPetName(pet);
                    petSpecies = pet != null ? pet.getSpecies() : null;
                    if (staffView && pet != null) {
                        petName = pet.getName();
                    }
                    if (staffView && app.getOwnerId() != null) {
                        PetOwner owner = ownerMap.get(app.getOwnerId());
                        if (owner != null && owner.getUserId() != null) {
                            SysUser ownerUser = docUserMap.get(owner.getUserId());
                            if (ownerUser != null) ownerName = ownerUser.getRealName();
                        }
                    }
                    if (app.getDoctorId() != null && doctorById.containsKey(app.getDoctorId())) {
                        doctorId = app.getDoctorId();
                        doctorName = resolveDoctorName(doctorById.get(app.getDoctorId()), docUserMap);
                    }
                }
            }

            roomCallingList.add(QueueScreenVO.RoomCallingVO.builder()
                    .deptId(dept.getId())
                    .doctorId(doctorId)
                    .ticketId(ticketId)
                    .deptName(dept.getDeptName())
                    .roomNo(StrUtil.blankToDefault(dept.getRoomNumber(), "101"))
                    .doctorName(doctorName)
                    .ticketNo(ticketNo)
                    .maskedPetName(maskedPetName)
                    .petSpecies(petSpecies)
                    .callCount(callCount)
                    .status(ticketStatus)
                    .petName(petName)
                    .ownerName(ownerName)
                    .build());
        }

        LocalDateTime now = LocalDateTime.now();
        List<QueueScreenVO.WaitingTicketVO> waitingList = toTicketVOList(waitingTickets, allDeptMap, appointmentMap, petMap, ownerMap, docUserMap, staffView, now);
        List<QueueScreenVO.WaitingTicketVO> passedList = toTicketVOList(requeueTickets, allDeptMap, appointmentMap, petMap, ownerMap, docUserMap, staffView, now);

        return QueueScreenVO.builder()
                .consultingRooms(roomCallingList)
                .waitingList(waitingList)
                .passedList(passedList)
                .build();
    }

    private List<QueueScreenVO.WaitingTicketVO> toTicketVOList(
            List<ClinicQueueTicket> source,
            Map<Long, ClinicDept> deptMap,
            Map<Long, ClinicAppointment> appointmentMap,
            Map<Long, PetInfo> petMap,
            Map<Long, PetOwner> ownerMap,
            Map<Long, SysUser> userMap,
            boolean staffView,
            LocalDateTime now) {
        List<QueueScreenVO.WaitingTicketVO> list = new ArrayList<>();
        int seq = 1;
        for (ClinicQueueTicket t : source) {
            ClinicDept dept = deptMap.get(t.getDeptId());
            String deptName = dept != null ? dept.getDeptName() : "综合门诊";
            ClinicAppointment app = appointmentMap.get(t.getAppointmentId());
            PetInfo pet = app != null ? petMap.get(app.getPetId()) : null;
            String maskedPetName = maskPetName(pet);
            String ownerName = null;
            if (staffView && app != null && app.getOwnerId() != null) {
                PetOwner owner = ownerMap.get(app.getOwnerId());
                if (owner != null && owner.getUserId() != null && userMap.containsKey(owner.getUserId())) {
                    ownerName = userMap.get(owner.getUserId()).getRealName();
                }
            }
            int waitMins = t.getCreateTime() != null ? (int) Math.max(0, Duration.between(t.getCreateTime(), now).toMinutes()) : seq * 5;
            list.add(QueueScreenVO.WaitingTicketVO.builder()
                    .ticketId(t.getId())
                    .deptId(t.getDeptId())
                    .ticketNo(t.getTicketNo())
                    .maskedPetName(maskedPetName)
                    .petSpecies(pet != null ? pet.getSpecies() : null)
                    .deptName(deptName)
                    .sequenceNo(seq++)
                    .status(t.getStatus())
                    .callCount(t.getCallCount())
                    .waitMinutes(waitMins)
                    .petName(staffView && pet != null ? pet.getName() : null)
                    .ownerName(ownerName)
                    .build());
        }
        return list;
    }

    private String resolveDoctorName(ClinicDoctor doc, Map<Long, SysUser> userMap) {
        if (doc != null && doc.getUserId() != null) {
            SysUser u = userMap.get(doc.getUserId());
            if (u != null && StrUtil.isNotBlank(u.getRealName())) {
                return u.getRealName();
            }
        }
        return "值班兽医师";
    }

    private String maskPetName(PetInfo pet) {
        if (pet != null && StrUtil.isNotBlank(pet.getName())) {
            String name = pet.getName();
            if (name.length() <= 1) return name + "*";
            return name.charAt(0) + "**";
        }
        return "爱宠**";
    }

    @Override
    public List<ClinicQueueTicket> getWaitingQueue(Long deptId) {
        return lambdaQuery()
                .eq(ClinicQueueTicket::getDeptId, deptId)
                .in(ClinicQueueTicket::getStatus,
                        StatusConstant.QueueTicket.WAITING,
                        StatusConstant.QueueTicket.CALLING,
                        StatusConstant.QueueTicket.PASSED)
                .orderByAsc(ClinicQueueTicket::getId)
                .list();
    }
}
