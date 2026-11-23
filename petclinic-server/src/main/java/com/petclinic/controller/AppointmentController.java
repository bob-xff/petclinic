package com.petclinic.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.petclinic.common.PageResult;
import com.petclinic.common.Result;
import com.petclinic.dto.AppointmentCreateRequest;
import com.petclinic.entity.ClinicAppointment;
import com.petclinic.entity.ClinicQueueTicket;
import com.petclinic.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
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

    /**
     * 创建预约挂号单 (规则1: 占用号源)
     */
    @PostMapping
    public Result<ClinicAppointment> createAppointment(@Valid @RequestBody AppointmentCreateRequest request) {
        ClinicAppointment appointment = appointmentService.createAppointment(request);
        return Result.ok("预约挂号成功", appointment);
    }

    /**
     * 现场加号/现场发号 (PC端前台接待)
     */
    @PostMapping("/walk-in")
    public Result<ClinicAppointment> createWalkInAppointment(@Valid @RequestBody AppointmentCreateRequest request) {
        ClinicAppointment appointment = appointmentService.createAppointment(request);
        return Result.ok("现场加号登记成功", appointment);
    }

    /**
     * 取消挂号单 (规则2: 提前 2 小时允许免费取消，兼容 PUT 与 POST)
     */
    @RequestMapping(value = "/{id:\\d+}/cancel", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<Boolean> cancelAppointment(
            @PathVariable Long id,
            @RequestParam(defaultValue = "用户主动取消") String reason) {
        boolean cancelled = appointmentService.cancelAppointment(id, reason);
        return Result.ok("预约已取消", cancelled);
    }

    /**
     * 前台或扫码签到取号 (规则3: 就诊前30分钟开放签到，生成排队票，兼容 PUT 与 POST)
     */
    @RequestMapping(value = "/{id:\\d+}/check-in", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<ClinicQueueTicket> checkIn(@PathVariable Long id) {
        ClinicQueueTicket ticket = appointmentService.checkIn(id);
        return Result.ok("签到成功，已进入排队队列", ticket);
    }

    /**
     * 预约码检索 (签到台扫码/核销码快速查询)
     */
    @GetMapping("/code/{appointCode}")
    public Result<ClinicAppointment> getAppointmentByCode(@PathVariable String appointCode) {
        ClinicAppointment appointment = appointmentService.getOne(
                new LambdaQueryWrapper<ClinicAppointment>().eq(ClinicAppointment::getAppointNo, appointCode)
        );
        appointmentService.enrichDetails(appointment);
        return Result.ok(appointment);
    }

    /**
     * 分页查询预约记录 (兼容 /page, /list 与直接路径)
     */
    @GetMapping({"", "/page", "/list"})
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
            resultPage.getRecords().forEach(appointmentService::enrichDetails);
        }
        return Result.ok(PageResult.of(resultPage));
    }

    /**
     * 查询我的挂号预约记录 (H5 宠主端)
     */
    @GetMapping("/my")
    public Result<PageResult<ClinicAppointment>> getMyAppointments(
            @RequestParam(required = false) Long ownerId,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        IPage<ClinicAppointment> page = appointmentService.getMyAppointments(ownerId, pageNum, pageSize);
        return Result.ok(PageResult.of(page));
    }

    /**
     * 查询未来7天可预约日期列表
     */
    @GetMapping("/available-dates")
    public Result<java.util.List<String>> getAvailableDates() {
        java.util.List<String> dates = new java.util.ArrayList<>();
        java.time.LocalDate today = java.time.LocalDate.now();
        for (int i = 0; i < 7; i++) {
            dates.add(today.plusDays(i).toString());
        }
        return Result.ok(dates);
    }

    /**
     * 查询预约详情
     */
    @GetMapping("/{id:\\d+}")
    public Result<ClinicAppointment> getAppointmentById(@PathVariable Long id) {
        ClinicAppointment appointment = appointmentService.getById(id);
        appointmentService.enrichDetails(appointment);
        return Result.ok(appointment);
    }
}
