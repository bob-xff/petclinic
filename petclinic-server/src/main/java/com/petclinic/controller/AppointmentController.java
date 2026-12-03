package com.petclinic.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.AppointmentCreateRequest;
import com.petclinic.entity.ClinicAppointment;
import com.petclinic.entity.ClinicQueueTicket;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 门诊预约挂号控制器 (规则1: 7天预约; 规则2: 提前2小时取消; 规则3: 提前30分钟签到)
 */
@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final PetOwnerMapper petOwnerMapper;

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'NURSE', 'ADMIN')")
    public Result<ClinicAppointment> createAppointment(@Valid @RequestBody AppointmentCreateRequest request) {
        if (SecurityUtils.isOwner()) {
            request.setOwnerId(SecurityUtils.resolveCurrentOwnerId(petOwnerMapper));
        }
        ClinicAppointment appointment = appointmentService.createAppointment(request);
        return Result.ok("预约挂号成功", appointment);
    }

    @PostMapping("/walk-in")
    @PreAuthorize("hasAnyRole('NURSE', 'ADMIN')")
    public Result<ClinicAppointment> createWalkInAppointment(@Valid @RequestBody AppointmentCreateRequest request) {
        ClinicAppointment appointment = appointmentService.createAppointment(request);
        return Result.ok("现场加号登记成功", appointment);
    }

    @RequestMapping(value = "/{id:\\d+}/cancel", method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('OWNER', 'NURSE', 'ADMIN')")
    public Result<Boolean> cancelAppointment(
            @PathVariable Long id,
            @RequestParam(defaultValue = "用户主动取消") String reason) {
        ClinicAppointment existing = appointmentService.getById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "预约单不存在");
        }
        SecurityUtils.assertOwnerOrStaff(existing.getOwnerId(), petOwnerMapper);
        boolean cancelled = appointmentService.cancelAppointment(id, reason);
        return Result.ok("预约已取消", cancelled);
    }

    @RequestMapping(value = "/{id:\\d+}/check-in", method = {RequestMethod.PUT, RequestMethod.POST})
    @PreAuthorize("hasAnyRole('OWNER', 'NURSE', 'ADMIN')")
    public Result<ClinicQueueTicket> checkIn(@PathVariable Long id) {
        ClinicAppointment existing = appointmentService.getById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "预约单不存在");
        }
        SecurityUtils.assertOwnerOrStaff(existing.getOwnerId(), petOwnerMapper);
        ClinicQueueTicket ticket = appointmentService.checkIn(id);
        return Result.ok("签到成功，已进入排队队列", ticket);
    }

    @GetMapping("/code/{appointCode}")
    @PreAuthorize("hasAnyRole('NURSE', 'DOCTOR', 'ADMIN')")
    public Result<ClinicAppointment> getAppointmentByCode(@PathVariable String appointCode) {
        ClinicAppointment appointment = appointmentService.getOne(
                new LambdaQueryWrapper<ClinicAppointment>().eq(ClinicAppointment::getAppointNo, appointCode)
        );
        appointmentService.enrichDetails(appointment);
        return Result.ok(appointment);
    }

    @GetMapping({"", "/page", "/list"})
    @PreAuthorize("hasAnyRole('NURSE', 'DOCTOR', 'ADMIN')")
    public Result<PageResult<ClinicAppointment>> listAppointments(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) String status) {
        Page<ClinicAppointment> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<ClinicAppointment> wrapper = new LambdaQueryWrapper<>();
        if (ownerId != null) {
            wrapper.eq(ClinicAppointment::getOwnerId, ownerId);
        }
        if (doctorId != null) {
            wrapper.eq(ClinicAppointment::getDoctorId, doctorId);
        }
        if (status != null && !status.isEmpty()) {
            wrapper.eq(ClinicAppointment::getStatus, status);
        }
        wrapper.orderByDesc(ClinicAppointment::getAppointDate);
        IPage<ClinicAppointment> resultPage = appointmentService.page(page, wrapper);
        if (resultPage.getRecords() != null) {
            appointmentService.enrichDetailsBatch(resultPage.getRecords());
        }
        return Result.ok(PageResult.of(resultPage));
    }

    @GetMapping("/my")
    public Result<PageResult<ClinicAppointment>> getMyAppointments(
            @RequestParam(required = false) Long ownerId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        Long effectiveOwnerId = ownerId;
        if (SecurityUtils.isOwner() || effectiveOwnerId == null) {
            effectiveOwnerId = SecurityUtils.resolveCurrentOwnerId(petOwnerMapper);
        }
        IPage<ClinicAppointment> page = appointmentService.getMyAppointments(effectiveOwnerId, pageNum, pageSize);
        return Result.ok(PageResult.of(page));
    }

    @GetMapping("/available-dates")
    public Result<java.util.List<String>> getAvailableDates() {
        java.util.List<String> dates = new java.util.ArrayList<>();
        java.time.LocalDate today = java.time.LocalDate.now();
        for (int i = 0; i < 7; i++) {
            dates.add(today.plusDays(i).toString());
        }
        return Result.ok(dates);
    }

    @GetMapping("/{id:\\d+}")
    public Result<ClinicAppointment> getAppointmentById(@PathVariable Long id) {
        ClinicAppointment appointment = appointmentService.getById(id);
        if (appointment != null) {
            SecurityUtils.assertOwnerOrStaff(appointment.getOwnerId(), petOwnerMapper);
            appointmentService.enrichDetails(appointment);
        }
        return Result.ok(appointment);
    }
}
