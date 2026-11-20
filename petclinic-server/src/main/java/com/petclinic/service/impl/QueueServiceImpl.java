package com.petclinic.service.impl;

import cn.hutool.core.util.DesensitizedUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.dto.QueueCallRequest;
import com.petclinic.dto.QueueScreenVO;
import com.petclinic.entity.*;
import com.petclinic.mapper.*;
import com.petclinic.service.QueueService;
import com.petclinic.websocket.QueueWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
        // 1. 优先按队列序号升序检索当前科室/诊室隊首 waiting 状态号票
        ClinicQueueTicket nextTicket = lambdaQuery()
                .eq(ClinicQueueTicket::getDeptId, request.getDeptId())
                .eq(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.WAITING)
                .orderByAsc(ClinicQueueTicket::getId)
                .last("LIMIT 1")
                .one();

        // 若无 waiting 状态，尝试查找顺延 passed 状态的号票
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

        // 2. 更新状态为 calling，并累加呼叫次数
        int currentCallCount = nextTicket.getCallCount() != null ? nextTicket.getCallCount() + 1 : 1;
        nextTicket.setStatus(StatusConstant.QueueTicket.CALLING);
        nextTicket.setCallCount(currentCallCount);
        nextTicket.setCallTime(LocalDateTime.now());
        updateById(nextTicket);

        // 3. 联动更新就诊单状态为就诊中 (consulting)
        ClinicVisit visit = clinicVisitMapper.selectOne(new LambdaQueryWrapper<ClinicVisit>()
                .eq(ClinicVisit::getAppointmentId, nextTicket.getAppointmentId()));
        if (visit != null) {
            visit.setStatus(StatusConstant.Visit.CONSULTING);
            visit.setStartTime(LocalDateTime.now());
            if (request.getDoctorId() != null) {
                visit.setDoctorId(request.getDoctorId());
            }
            clinicVisitMapper.updateById(visit);
        }

        // 4. 通过 WebSocket 广播叫号事件与全量大屏刷新
        queueWebSocketHandler.broadcastRoomCall(request.getRoomNo(), nextTicket);
        queueWebSocketHandler.broadcastScreenUpdate(getScreenData());

        log.info("诊室 [{}] 成功呼叫就诊号票: [{}], 累计呼叫: {} 次",
                request.getRoomNo(), nextTicket.getTicketNo(), currentCallCount);
        return nextTicket;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean passTicket(Long ticketId) {
        ClinicQueueTicket ticket = getById(ticketId);
        if (ticket == null) {
            throw new BusinessException(ErrorCode.QUEUE_TICKET_NOT_FOUND);
        }

        // 规则4: 叫号未到顺延 2 位，再叫不到转"待重排"
        int callCount = ticket.getCallCount() != null ? ticket.getCallCount() : 1;
        if (callCount < 2) {
            ticket.setStatus(StatusConstant.QueueTicket.PASSED);
            updateById(ticket);
            log.info("号票 [{}] 呼叫未到，标记顺延 passed", ticket.getTicketNo());
        } else {
            ticket.setStatus(StatusConstant.QueueTicket.REQUEUE);
            updateById(ticket);

            // 更新就诊单为已过号
            clinicVisitMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<ClinicVisit>()
                    .set(ClinicVisit::getStatus, StatusConstant.Visit.PASSED)
                    .eq(ClinicVisit::getAppointmentId, ticket.getAppointmentId()));

            log.info("号票 [{}] 累计呼叫达上限，转入待重排 requeue", ticket.getTicketNo());
        }

        // 广播大屏更新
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

        // 重新排入候诊队列，重置呼叫次数
        ticket.setStatus(StatusConstant.QueueTicket.WAITING);
        ticket.setCallCount(0);
        updateById(ticket);

        // 更新就诊单为候诊中
        clinicVisitMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<ClinicVisit>()
                .set(ClinicVisit::getStatus, StatusConstant.Visit.WAITING)
                .eq(ClinicVisit::getAppointmentId, ticket.getAppointmentId()));

        queueWebSocketHandler.broadcastScreenUpdate(getScreenData());
        log.info("号票 [{}] 已重新激活入队 waiting", ticket.getTicketNo());
        return true;
    }

    @Override
    public QueueScreenVO getScreenData() {
        // 1. 查询 3 个主要诊室当前呼叫中 (calling) 或就诊中 (consulting) 的信息
        List<ClinicDept> depts = clinicDeptMapper.selectList(new LambdaQueryWrapper<ClinicDept>()
                .eq(ClinicDept::getStatus, 1)
                .last("LIMIT 3"));

        List<QueueScreenVO.RoomCallingVO> roomCallingList = new ArrayList<>();
        for (ClinicDept dept : depts) {
            ClinicQueueTicket callingTicket = lambdaQuery()
                    .eq(ClinicQueueTicket::getDeptId, dept.getId())
                    .in(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.CALLING, StatusConstant.QueueTicket.CONSULTING)
                    .orderByDesc(ClinicQueueTicket::getCallTime)
                    .last("LIMIT 1")
                    .one();

            String ticketNo = "--";
            String maskedPetName = "--";
            String doctorName = "值班兽医师";

            if (callingTicket != null) {
                ticketNo = callingTicket.getTicketNo();
                maskedPetName = resolveMaskedPetName(callingTicket.getAppointmentId());
            }

            roomCallingList.add(QueueScreenVO.RoomCallingVO.builder()
                    .deptName(dept.getDeptName())
                    .roomNo(StrUtil.blankToDefault(dept.getRoomNumber(), "101"))
                    .doctorName(doctorName)
                    .ticketNo(ticketNo)
                    .maskedPetName(maskedPetName)
                    .build());
        }

        // 2. 查询等候前 10 位的号票 (隐私脱敏宠物名)
        List<ClinicQueueTicket> waitingTickets = lambdaQuery()
                .in(ClinicQueueTicket::getStatus, StatusConstant.QueueTicket.WAITING, StatusConstant.QueueTicket.PASSED)
                .orderByAsc(ClinicQueueTicket::getId)
                .last("LIMIT 10")
                .list();

        List<QueueScreenVO.WaitingTicketVO> waitingList = new ArrayList<>();
        int seq = 1;
        for (ClinicQueueTicket t : waitingTickets) {
            ClinicDept dept = clinicDeptMapper.selectById(t.getDeptId());
            String deptName = dept != null ? dept.getDeptName() : "综合门诊";
            String maskedPetName = resolveMaskedPetName(t.getAppointmentId());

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

    private String resolveMaskedPetName(Long appointmentId) {
        if (appointmentId == null) return "宠物**";
        ClinicAppointment appointment = clinicAppointmentMapper.selectById(appointmentId);
        if (appointment != null && appointment.getPetId() != null) {
            PetInfo pet = petInfoMapper.selectById(appointment.getPetId());
            if (pet != null && StrUtil.isNotBlank(pet.getName())) {
                String name = pet.getName();
                if (name.length() <= 1) return name + "*";
                return name.charAt(0) + "**";
            }
        }
        return "爱宠**";
    }
}
