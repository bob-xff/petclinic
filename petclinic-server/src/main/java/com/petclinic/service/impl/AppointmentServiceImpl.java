package com.petclinic.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.StatusConstant;
import com.petclinic.dto.AppointmentCreateRequest;
import com.petclinic.entity.ClinicAppointment;
import com.petclinic.entity.ClinicDept;
import com.petclinic.entity.ClinicDoctor;
import com.petclinic.entity.ClinicQueueTicket;
import com.petclinic.entity.ClinicVisit;
import com.petclinic.entity.PetInfo;
import com.petclinic.entity.PetOwner;
import com.petclinic.entity.SysUser;
import com.petclinic.mapper.ClinicAppointmentMapper;
import com.petclinic.mapper.ClinicDeptMapper;
import com.petclinic.mapper.ClinicDoctorMapper;
import com.petclinic.mapper.ClinicQueueTicketMapper;
import com.petclinic.mapper.ClinicVisitMapper;
import com.petclinic.mapper.PetInfoMapper;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.mapper.SysUserMapper;
import com.petclinic.service.AppointmentService;
import com.petclinic.service.OwnerService;
import com.petclinic.service.ScheduleService;
import com.petclinic.websocket.QueueWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 门诊预约挂号服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl extends ServiceImpl<ClinicAppointmentMapper, ClinicAppointment> implements AppointmentService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final ScheduleService scheduleService;
    private final OwnerService ownerService;
    private final ClinicVisitMapper clinicVisitMapper;
    private final ClinicQueueTicketMapper clinicQueueTicketMapper;
    private final QueueWebSocketHandler queueWebSocketHandler;
    private final PetInfoMapper petInfoMapper;
    private final PetOwnerMapper petOwnerMapper;
    private final SysUserMapper sysUserMapper;
    private final ClinicDoctorMapper clinicDoctorMapper;
    private final ClinicDeptMapper clinicDeptMapper;

    private LocalDateTime parseAppointStartDateTime(LocalDate appointDate, String timeSlot) {
        if (appointDate == null || StrUtil.isBlank(timeSlot)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "预约日期或时段缺失，无法校验时间规则");
        }
        try {
            String slotStart = timeSlot.split("-")[0].trim();
            LocalTime slotTime = LocalTime.parse(slotStart, TIME_FMT);
            return LocalDateTime.of(appointDate, slotTime);
        } catch (DateTimeParseException | ArrayIndexOutOfBoundsException e) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "预约时段格式非法: " + timeSlot);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClinicAppointment createAppointment(AppointmentCreateRequest request) {
        // 1. 检查宠主爽约限制 (规则2: 爽约2次限制预约7天)
        if (ownerService.checkMissedRestriction(request.getOwnerId())) {
            throw new BusinessException(ErrorCode.MISSED_RESTRICTED);
        }

        // 2. 检查同一宠物在当天是否已有有效预约
        Long activeCount = lambdaQuery()
                .eq(ClinicAppointment::getPetId, request.getPetId())
                .eq(ClinicAppointment::getAppointDate, request.getAppointDate())
                .in(ClinicAppointment::getStatus, StatusConstant.Appointment.BOOKED, StatusConstant.Appointment.CHECKED_IN)
                .count();
        if (activeCount > 0) {
            throw new BusinessException(ErrorCode.APPOINTMENT_CONFLICT);
        }

        // 3. 扣减对应时段号源 (规则1 + 乐观锁)
        boolean deducted = scheduleService.deductSlotCapacity(request.getScheduleId());
        if (!deducted) {
            throw new BusinessException(ErrorCode.SLOT_EXHAUSTED);
        }

        // 4. 保存预约单记录
        String dateStr = request.getAppointDate().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String appointNo = "APT" + dateStr + RandomUtil.randomNumbers(4);
        ClinicAppointment appointment = ClinicAppointment.builder()
                .appointNo(appointNo)
                .ownerId(request.getOwnerId())
                .petId(request.getPetId())
                .doctorId(request.getDoctorId())
                .scheduleId(request.getScheduleId())
                .appointDate(request.getAppointDate())
                .timeSlot(request.getTimeSlot())
                .status(StatusConstant.Appointment.BOOKED)
                .remark(request.getRemark())
                .build();
        save(appointment);

        // 5. 初始化关联就诊单 (Visit 状态机起点)
        String visitNo = "VST" + dateStr + RandomUtil.randomNumbers(4);
        ClinicVisit visit = ClinicVisit.builder()
                .visitNo(visitNo)
                .appointmentId(appointment.getId())
                .ownerId(request.getOwnerId())
                .petId(request.getPetId())
                .doctorId(request.getDoctorId())
                .deptId(request.getDeptId())
                .status(StatusConstant.Visit.BOOKED)
                .version(0)
                .build();
        clinicVisitMapper.insert(visit);

        log.info("成功创建预约单: [{}], 关联就诊单: [{}]", appointNo, visitNo);
        return appointment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelAppointment(Long appointmentId, String cancelReason) {
        ClinicAppointment appointment = getById(appointmentId);
        if (appointment == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "预约单不存在");
        }
        if (!StatusConstant.Appointment.BOOKED.equals(appointment.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前预约状态不支持取消");
        }

        // 严格解析预约时段，检查距就诊时间是否 >= 2 小时 (规则2)
        LocalDateTime appointDateTime = parseAppointStartDateTime(appointment.getAppointDate(), appointment.getTimeSlot());
        if (LocalDateTime.now().plusHours(2).isAfter(appointDateTime)) {
            throw new BusinessException(ErrorCode.CANCEL_DEADLINE_PASSED);
        }

        // 更新预约状态
        appointment.setStatus(StatusConstant.Appointment.CANCELLED);
        appointment.setCancelReason(StrUtil.blankToDefault(cancelReason, "宠主自助取消"));
        updateById(appointment);

        // 释放回退号源容量
        scheduleService.releaseSlotCapacity(appointment.getScheduleId());

        // 更新就诊单状态为已取消
        clinicVisitMapper.update(null, new LambdaUpdateWrapper<ClinicVisit>()
                .set(ClinicVisit::getStatus, StatusConstant.Visit.CANCELLED)
                .eq(ClinicVisit::getAppointmentId, appointmentId));

        log.info("预约单 [{}] 已取消，号源已释放", appointment.getAppointNo());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ClinicQueueTicket checkIn(Long appointmentId) {
        ClinicAppointment appointment = getById(appointmentId);
        if (appointment == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "预约单不存在");
        }
        if (!StatusConstant.Appointment.BOOKED.equals(appointment.getStatus())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "当前预约单不可签到，当前状态: " + appointment.getStatus());
        }

        // 严格校验签到时间窗：预约时段前 30 分钟开放 (规则3)
        LocalDateTime appointDateTime = parseAppointStartDateTime(appointment.getAppointDate(), appointment.getTimeSlot());
        if (LocalDateTime.now().isBefore(appointDateTime.minusMinutes(30))) {
            throw new BusinessException(ErrorCode.CHECK_IN_NOT_OPEN);
        }

        // 更新预约状态为已签到
        appointment.setStatus(StatusConstant.Appointment.CHECKED_IN);
        updateById(appointment);

        // 获取关联就诊单
        ClinicVisit visit = clinicVisitMapper.selectOne(new LambdaQueryWrapper<ClinicVisit>()
                .eq(ClinicVisit::getAppointmentId, appointmentId));
        Long deptId = visit != null && visit.getDeptId() != null ? visit.getDeptId() : 1L;

        // 生成防冲突票号 (A001 格式，校验当天不重复)
        Long todayCount = clinicQueueTicketMapper.selectCount(new LambdaQueryWrapper<ClinicQueueTicket>()
                .ge(ClinicQueueTicket::getCreateTime, LocalDate.now().atStartOfDay()));
        long seq = todayCount + 1;
        String ticketNo = String.format("A%03d", seq);
        while (clinicQueueTicketMapper.selectCount(new LambdaQueryWrapper<ClinicQueueTicket>()
                .eq(ClinicQueueTicket::getTicketNo, ticketNo)
                .ge(ClinicQueueTicket::getCreateTime, LocalDate.now().atStartOfDay())) > 0) {
            seq++;
            ticketNo = String.format("A%03d", seq);
        }

        // 创建排队票
        ClinicQueueTicket ticket = ClinicQueueTicket.builder()
                .ticketNo(ticketNo)
                .appointmentId(appointmentId)
                .deptId(deptId)
                .status(StatusConstant.QueueTicket.WAITING)
                .callCount(0)
                .build();
        clinicQueueTicketMapper.insert(ticket);

        // 更新就诊单状态为候诊中
        if (visit != null) {
            visit.setStatus(StatusConstant.Visit.WAITING);
            clinicVisitMapper.updateById(visit);
        }

        // 广播科室队列变动
        queueWebSocketHandler.broadcastQueueChange(deptId, ticket);

        log.info("预约单 [{}] 签到成功，生成排队票: [{}]", appointment.getAppointNo(), ticketNo);
        return ticket;
    }

    @Override
    public IPage<ClinicAppointment> getMyAppointments(Long ownerId, int pageNum, int pageSize) {
        Page<ClinicAppointment> page = new Page<>(pageNum, pageSize);
        IPage<ClinicAppointment> resultPage = lambdaQuery()
                .eq(ClinicAppointment::getOwnerId, ownerId)
                .orderByDesc(ClinicAppointment::getId)
                .page(page);
        if (resultPage.getRecords() != null) {
            enrichDetailsBatch(resultPage.getRecords());
        }
        return resultPage;
    }

    @Override
    public void enrichDetails(ClinicAppointment app) {
        if (app == null) return;
        enrichDetailsBatch(Collections.singletonList(app));
    }

    @Override
    public void enrichDetailsBatch(List<ClinicAppointment> appointments) {
        if (appointments == null || appointments.isEmpty()) return;

        Set<Long> petIds = appointments.stream().map(ClinicAppointment::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> ownerIds = appointments.stream().map(ClinicAppointment::getOwnerId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> doctorIds = appointments.stream().map(ClinicAppointment::getDoctorId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> appIds = appointments.stream().map(ClinicAppointment::getId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, PetInfo> petMap = petIds.isEmpty() ? Collections.emptyMap() :
                petInfoMapper.selectBatchIds(petIds).stream().collect(Collectors.toMap(PetInfo::getId, Function.identity(), (a, b) -> a));

        Map<Long, PetOwner> ownerMap = ownerIds.isEmpty() ? Collections.emptyMap() :
                petOwnerMapper.selectBatchIds(ownerIds).stream().collect(Collectors.toMap(PetOwner::getId, Function.identity(), (a, b) -> a));

        Map<Long, ClinicDoctor> doctorMap = doctorIds.isEmpty() ? Collections.emptyMap() :
                clinicDoctorMapper.selectBatchIds(doctorIds).stream().collect(Collectors.toMap(ClinicDoctor::getId, Function.identity(), (a, b) -> a));

        Set<Long> userIds = new java.util.HashSet<>();
        ownerMap.values().stream().map(PetOwner::getUserId).filter(Objects::nonNull).forEach(userIds::add);
        doctorMap.values().stream().map(ClinicDoctor::getUserId).filter(Objects::nonNull).forEach(userIds::add);

        Map<Long, SysUser> userMap = userIds.isEmpty() ? Collections.emptyMap() :
                sysUserMapper.selectBatchIds(userIds).stream().collect(Collectors.toMap(SysUser::getId, Function.identity(), (a, b) -> a));

        Set<Long> deptIds = doctorMap.values().stream().map(ClinicDoctor::getDeptId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ClinicDept> deptMap = deptIds.isEmpty() ? Collections.emptyMap() :
                clinicDeptMapper.selectBatchIds(deptIds).stream().collect(Collectors.toMap(ClinicDept::getId, Function.identity(), (a, b) -> a));

        Map<Long, ClinicQueueTicket> ticketMap = appIds.isEmpty() ? Collections.emptyMap() :
                clinicQueueTicketMapper.selectList(new LambdaQueryWrapper<ClinicQueueTicket>().in(ClinicQueueTicket::getAppointmentId, appIds))
                        .stream().collect(Collectors.toMap(ClinicQueueTicket::getAppointmentId, Function.identity(), (a, b) -> a));

        for (ClinicAppointment app : appointments) {
            if (app == null) continue;
            app.setAppointCode(app.getAppointNo());

            PetInfo pet = petMap.get(app.getPetId());
            if (pet != null) {
                app.setPetName(pet.getName());
                app.setSpecies(pet.getSpecies());
                app.setBreed(pet.getBreed());
            }

            PetOwner owner = ownerMap.get(app.getOwnerId());
            if (owner != null && owner.getUserId() != null) {
                SysUser user = userMap.get(owner.getUserId());
                if (user != null) {
                    app.setOwnerName(user.getRealName());
                    app.setOwnerPhone(user.getPhone());
                }
            }

            ClinicDoctor doc = doctorMap.get(app.getDoctorId());
            if (doc != null) {
                if (doc.getUserId() != null) {
                    SysUser u = userMap.get(doc.getUserId());
                    if (u != null) {
                        app.setDoctorName(u.getRealName());
                    }
                }
                if (doc.getDeptId() != null) {
                    ClinicDept dept = deptMap.get(doc.getDeptId());
                    if (dept != null) {
                        app.setDeptName(dept.getDeptName());
                    }
                }
            }

            ClinicQueueTicket ticket = ticketMap.get(app.getId());
            if (ticket != null) {
                app.setTicketNumber(ticket.getTicketNumber());
            }
        }
    }
}
