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
import com.petclinic.security.datascope.DataScope;
import com.petclinic.service.QueueService;
import com.petclinic.websocket.QueueWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClinicQueueTicket callNext(QueueCallRequest request) {
        ClinicQueueTicket claimedTicket = null;

        // 通过 CAS 状态条件更新防止并发叫号冲突（最多重试 3 次）
        for (int attempt = 0; attempt < 3; attempt++) {
            ClinicQueueTicket nextTicket = lambdaQuery()
                    .eq(ClinicQueueTicket::getDeptId, request.getDeptId())
                    .eq(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.WAITING)
                    .orderByAsc(ClinicQueueTicket::getId)
                    .last("LIMIT 1")
                    .one();

            if (nextTicket == null) {
                nextTicket = lambdaQuery()
                        .eq(ClinicQueueTicket::getDeptId, request.getDeptId())
                        .eq(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.PASSED)
                        .orderByAsc(ClinicQueueTicket::getId)
                        .last("LIMIT 1")
                        .one();
            }

            if (nextTicket == null) {
                log.info("科室 [{}] 当前无等待候诊患者", request.getDeptId());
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
            if (request.getDoctorId() != null) {
                visit.setDoctorId(request.getDoctorId());
            }
            clinicVisitMapper.updateById(visit);
        }

        queueWebSocketHandler.broadcastRoomCall(request.getRoomNo(), claimedTicket);
        queueWebSocketHandler.broadcastScreenUpdate(getScreenData());

        log.info("诊室 [{}] 成功呼叫就诊号票: [{}], 累计呼叫: {} 次",
                request.getRoomNo(), claimedTicket.getTicketNo(), claimedTicket.getCallCount());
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
        List<ClinicDept> depts = clinicDeptMapper.selectList(new LambdaQueryWrapper<ClinicDept>()
                .eq(ClinicDept::getStatus, 1)
                .last("LIMIT 3"));

        List<ClinicQueueTicket> waitingTickets = lambdaQuery()
                .in(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.WAITING, StatusConstant.QueueTicket.PASSED)
                .orderByAsc(ClinicQueueTicket::getId)
                .last("LIMIT 10")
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

        Map<Long, ClinicAppointment> appointmentMap = allAppointmentIds.isEmpty() ? Collections.emptyMap() :
                clinicAppointmentMapper.selectBatchIds(allAppointmentIds).stream()
                        .collect(Collectors.toMap(ClinicAppointment::getId, Function.identity(), (a, b) -> a));

        Set<Long> petIds = appointmentMap.values().stream().map(ClinicAppointment::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, PetInfo> petMap = petIds.isEmpty() ? Collections.emptyMap() :
                petInfoMapper.selectBatchIds(petIds).stream()
                        .collect(Collectors.toMap(PetInfo::getId, Function.identity(), (a, b) -> a));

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
        Map<Long, SysUser> docUserMap = docUserIds.isEmpty() ? Collections.emptyMap() :
                sysUserMapper.selectBatchIds(docUserIds).stream()
                        .collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));

        Map<Long, ClinicDept> allDeptMap = clinicDeptMapper.selectList(null).stream()
                .collect(Collectors.toMap(ClinicDept::getId, Function.identity(), (a, b) -> a));

        List<QueueScreenVO.RoomCallingVO> roomCallingList = new ArrayList<>();
        for (ClinicDept dept : depts) {
            ClinicQueueTicket callingTicket = activeByDept.get(dept.getId());
            String ticketNo = "--";
            String maskedPetName = "--";
            String doctorName = resolveDoctorName(doctorByDept.get(dept.getId()), docUserMap);

            if (callingTicket != null) {
                ticketNo = callingTicket.getTicketNo();
                ClinicAppointment app = appointmentMap.get(callingTicket.getAppointmentId());
                if (app != null) {
                    maskedPetName = maskPetName(petMap.get(app.getPetId()));
                    if (app.getDoctorId() != null && doctorById.containsKey(app.getDoctorId())) {
                        doctorName = resolveDoctorName(doctorById.get(app.getDoctorId()), docUserMap);
                    }
                }
            }

            roomCallingList.add(QueueScreenVO.RoomCallingVO.builder()
                    .deptName(dept.getDeptName())
                    .roomNo(StrUtil.blankToDefault(dept.getRoomNumber(), "101"))
                    .doctorName(doctorName)
                    .ticketNo(ticketNo)
                    .maskedPetName(maskedPetName)
                    .build());
        }

        List<QueueScreenVO.WaitingTicketVO> waitingList = new ArrayList<>();
        int seq = 1;
        for (ClinicQueueTicket t : waitingTickets) {
            ClinicDept dept = allDeptMap.get(t.getDeptId());
            String deptName = dept != null ? dept.getDeptName() : "综合门诊";
            ClinicAppointment app = appointmentMap.get(t.getAppointmentId());
            String maskedPetName = app != null ? maskPetName(petMap.get(app.getPetId())) : "爱宠**";

            waitingList.add(QueueScreenVO.WaitingTicketVO.builder()
                    .ticketNo(t.getTicketNo())
                    .deptName(deptName)
                    .maskedPetName(maskedPetName)
                    .sequenceNo(seq++)
                    .build());
        }

        return QueueScreenVO.builder()
                .consultingRooms(roomCallingList)
                .waitingList(waitingList)
                .build();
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
