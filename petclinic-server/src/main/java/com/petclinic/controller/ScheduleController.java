package com.petclinic.controller;

import com.petclinic.common.Result;
import com.petclinic.entity.ClinicSchedule;
import com.petclinic.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 医生排班与号源时段控制器 (规则1: 每30分钟1个slot，每slot 2个名额；可约未来7天)
 */
@RestController
@RequestMapping("/api/v1/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;

    /**
     * 查询周视图排班 (支持 /schedules, /schedules/week 与 /schedules/list)
     */
    @GetMapping(value = {"", "/week", "/list"})
    public Result<List<ClinicSchedule>> getWeekSchedule(
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate) {
        if (startDate == null) {
            startDate = LocalDate.now();
        }
        LocalDate endDate = startDate.plusDays(7);
        var query = scheduleService.lambdaQuery()
                .ge(ClinicSchedule::getWorkDate, startDate)
                .le(ClinicSchedule::getWorkDate, endDate);
        if (doctorId != null) {
            query.eq(ClinicSchedule::getDoctorId, doctorId);
        }
        if (deptId != null) {
            query.eq(ClinicSchedule::getDeptId, deptId);
        }
        return Result.ok(query.list());
    }

    /**
     * 查询指定医生在某天的可用号源时段 (供移动端/PC端挂号选择)
     */
    @GetMapping(value = {"/available", "/slots", "/available-slots"})
    public Result<List<ClinicSchedule>> getAvailableSlots(
            @RequestParam(required = false) Long doctorId,
            @RequestParam(name = "workDate", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate workDate,
            @RequestParam(name = "date", required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate date) {
        LocalDate queryDate = workDate != null ? workDate : date;
        if (queryDate == null) {
            queryDate = LocalDate.now();
        }
        List<ClinicSchedule> slots = scheduleService.getAvailableSlots(doctorId, queryDate);
        return Result.ok(slots);
    }

    /**
     * 批量自动生成周排班计划
     */
    @PostMapping(value = {"/batch-generate", "/batch"})
    public Result<Boolean> generateWeeklySchedules(
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) Long deptId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(defaultValue = "7") int days,
            @RequestBody(required = false) java.util.Map<String, Object> body) {
        if (doctorId == null && body != null && body.get("doctorId") != null) {
            doctorId = Long.valueOf(body.get("doctorId").toString());
        }
        if (deptId == null && body != null && body.get("deptId") != null) {
            deptId = Long.valueOf(body.get("deptId").toString());
        }
        if (startDate == null && body != null && body.get("startDate") != null) {
            startDate = LocalDate.parse(body.get("startDate").toString());
        }
        if (startDate == null) {
            startDate = LocalDate.now();
        }
        boolean success = scheduleService.generateWeeklySchedules(doctorId, deptId, startDate, days);
        return Result.ok(success);
    }

    /**
     * 查询排班详情 (限定数字正则防止截胡)
     */
    @GetMapping("/{id:\\d+}")
    public Result<ClinicSchedule> getScheduleById(@PathVariable Long id) {
        ClinicSchedule schedule = scheduleService.getById(id);
        return Result.ok(schedule);
    }

    /**
     * 手动新增单条号源
     */
    @PostMapping
    public Result<Boolean> createSchedule(@RequestBody ClinicSchedule schedule) {
        boolean saved = scheduleService.save(schedule);
        return Result.ok(saved);
    }

    /**
     * 修改排班时段
     */
    @PutMapping("/{id:\\d+}")
    public Result<Boolean> updateSchedule(@PathVariable Long id, @RequestBody ClinicSchedule schedule) {
        schedule.setId(id);
        boolean updated = scheduleService.updateById(schedule);
        return Result.ok(updated);
    }

    /**
     * 删除排班
     */
    @DeleteMapping("/{id:\\d+}")
    public Result<Boolean> deleteSchedule(@PathVariable Long id) {
        boolean removed = scheduleService.removeById(id);
        return Result.ok(removed);
    }
}
