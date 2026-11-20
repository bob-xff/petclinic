package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门诊预约单实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("clinic_appointment")
public class ClinicAppointment extends BaseEntity {

    /**
     * 预约唯一流水号 (如: APT202611170001)
     */
    private String appointNo;

    /**
     * 关联宠物主 ID (pet_owner.id)
     */
    private Long ownerId;

    /**
     * 关联就诊宠物 ID (pet_info.id)
     */
    private Long petId;

    /**
     * 关联预约医生 ID (clinic_doctor.id)
     */
    private Long doctorId;

    /**
     * 挂号科室 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long deptId;

    /**
     * 排班时段 ID (clinic_schedule.id)
     */
    private Long scheduleId;

    /**
     * 预约就诊日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private LocalDate appointDate;

    /**
     * 预约时段 (如: "09:00-09:30")
     */
    private String timeSlot;

    /**
     * 预约状态: booked(已预约), checked_in(已签到), cancelled(已取消), missed(爽约), completed(已就诊)
     */
    private String status;

    /**
     * 取消挂号原因
     */
    private String cancelReason;

    /**
     * 实际签到时间 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime checkInTime;

    /**
     * 挂号备注/初诊症状简述
     */
    private String remark;

    /**
     * 业务展示扩展字段 (非DB持久化列)
     */
    @TableField(exist = false)
    private String appointCode;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String species;

    @TableField(exist = false)
    private String breed;

    @TableField(exist = false)
    private String ownerName;

    @TableField(exist = false)
    private String ownerPhone;

    @TableField(exist = false)
    private String doctorName;

    @TableField(exist = false)
    private String deptName;

    @TableField(exist = false)
    private String ticketNumber;

    public String getAppointCode() {
        return this.appointCode != null ? this.appointCode : this.appointNo;
    }
}
