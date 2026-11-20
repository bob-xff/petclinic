package com.petclinic.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.entity.ClinicSchedule;
import com.petclinic.mapper.ClinicScheduleMapper;
import com.petclinic.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * 医生排班与号源服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScheduleServiceImpl extends ServiceImpl<ClinicScheduleMapper, ClinicSchedule> implements ScheduleService {

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    private static final List<String> STANDARD_SLOTS = Arrays.asList(
            "08:30", "09:00", "09:30", "10:00", "10:30", "11:00", "11:30",
            "14:00", "14:30", "15:00", "15:30", "16:00", "16:30", "17:00"
    );

    @Override
    public List<ClinicSchedule> getAvailableSlots(Long doctorId, LocalDate workDate) {
        LambdaQueryWrapper<ClinicSchedule> query = new LambdaQueryWrapper<ClinicSchedule>()
                .eq(ClinicSchedule::getDoctorId, doctorId)
                .eq(ClinicSchedule::getWorkDate, workDate)
                .eq(ClinicSchedule::getStatus, 1)
                .orderByAsc(ClinicSchedule::getTimeSlot);
        return list(query);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean generateWeeklySchedules(Long doctorId, Long deptId, LocalDate startDate, int days) {
        for (int i = 0; i < days; i++) {
            LocalDate date = startDate.plusDays(i);
            for (String slot : STANDARD_SLOTS) {
                Long count = lambdaQuery()
                        .eq(ClinicSchedule::getDoctorId, doctorId)
                        .eq(ClinicSchedule::getWorkDate, date)
                        .eq(ClinicSchedule::getTimeSlot, slot)
                        .count();
                if (count == 0) {
                    ClinicSchedule schedule = ClinicSchedule.builder()
                            .doctorId(doctorId)
                            .workDate(date)
                            .timeSlot(slot)
                            .totalCapacity(2) // 规则1: 每 slot 默认 2 个号
                            .bookedCount(0)
                            .version(0)
                            .status(1)
                            .build();
                    save(schedule);
                }
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductSlotCapacity(Long scheduleId) {
        ClinicSchedule schedule = getById(scheduleId);
        if (schedule == null || schedule.getStatus() != 1) {
            return false;
        }
        if (schedule.getBookedCount() >= schedule.getTotalCapacity()) {
            return false;
        }

        // 基于乐观锁 version 更新 booked_count，防止高并发超卖
        boolean updated = lambdaUpdate()
                .set(ClinicSchedule::getBookedCount, schedule.getBookedCount() + 1)
                .set(ClinicSchedule::getVersion, schedule.getVersion() + 1)
                .eq(ClinicSchedule::getId, scheduleId)
                .eq(ClinicSchedule::getVersion, schedule.getVersion())
                .lt(ClinicSchedule::getBookedCount, schedule.getTotalCapacity())
                .update();

        if (updated) {
            log.info("号源排班 [{}] 预扣成功，当前已约: {}", scheduleId, schedule.getBookedCount() + 1);
        }
        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean releaseSlotCapacity(Long scheduleId) {
        ClinicSchedule schedule = getById(scheduleId);
        if (schedule == null || schedule.getBookedCount() <= 0) {
            return false;
        }
        boolean updated = lambdaUpdate()
                .set(ClinicSchedule::getBookedCount, schedule.getBookedCount() - 1)
                .set(ClinicSchedule::getVersion, schedule.getVersion() + 1)
                .eq(ClinicSchedule::getId, scheduleId)
                .gt(ClinicSchedule::getBookedCount, 0)
                .update();

        if (updated) {
            log.info("号源排班 [{}] 释放回退成功，当前已约: {}", scheduleId, schedule.getBookedCount() - 1);
        }
        return updated;
    }
}
