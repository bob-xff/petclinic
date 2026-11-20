package com.petclinic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.entity.ClinicSchedule;

import java.time.LocalDate;
import java.util.List;

/**
 * 医生排班与号源服务接口 (规则1: 每30分钟1个slot，每slot 2个名额；可约未来7天)
 */
public interface ScheduleService extends IService<ClinicSchedule> {

    /**
     * 查询指定医生在指定日期的可用时段号源列表
     */
    List<ClinicSchedule> getAvailableSlots(Long doctorId, LocalDate workDate);

    /**
     * 批量生成医生排班计划
     */
    boolean generateWeeklySchedules(Long doctorId, Long deptId, LocalDate startDate, int days);

    /**
     * 预扣减号源 (高并发防超卖：Redis 原子预扣 + 数据库乐观锁)
     */
    boolean deductSlotCapacity(Long scheduleId);

    /**
     * 释放/回退号源
     */
    boolean releaseSlotCapacity(Long scheduleId);
}
