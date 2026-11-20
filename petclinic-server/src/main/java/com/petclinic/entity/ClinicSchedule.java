package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 医生出诊排班与号源时段实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("clinic_schedule")
public class ClinicSchedule extends BaseEntity {

    /**
     * 关联兽医 ID (clinic_doctor.id)
     */
    private Long doctorId;

    /**
     * 所属科室 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long deptId;

    /**
     * 排班就诊日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private LocalDate workDate;

    /**
     * 30分钟就诊时段 (如: "09:00", "09:30")
     */
    private String timeSlot;

    /**
     * 号源总容量 (规则1: 每 slot 默认 2 个号)
     */
    private Integer totalCapacity;

    /**
     * 当前已预约数量
     */
    private Integer bookedCount;

    /**
     * 乐观锁版本号 (防高并发超卖双保险)
     */
    @Version
    private Integer version;

    /**
     * 号源状态: 1正常开放预约, 0已约满或手动关闭
     */
    private Integer status;
}
