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
import java.time.LocalDateTime;

/**
 * 门诊就诊记录主表实体 (全生命周期状态机)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("clinic_visit")
public class ClinicVisit extends BaseEntity {

    /**
     * 就诊流水号 (如: VST202611170001)
     */
    private String visitNo;

    /**
     * 关联预约单 ID
     */
    private Long appointmentId;

    /**
     * 关联排队票号 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long ticketId;

    /**
     * 宠物主 ID
     */
    private Long ownerId;

    /**
     * 就诊宠物 ID (规则5: 一次诊次 = 一只宠物)
     */
    private Long petId;

    /**
     * 接诊医生 ID
     */
    private Long doctorId;

    /**
     * 就诊科室 ID
     */
    private Long deptId;

    /**
     * 就诊状态: booked(已约), checked_in(已签到), waiting(候诊中), consulting(接诊中), to_pay(待缴费), finished(已完成), passed(过号), cancelled(取消), missed(爽约)
     */
    private String status;

    /**
     * 签到时间 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime checkInTime;

    /**
     * 医生开始接诊时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime startTime;

    /**
     * 就诊结束时间 (DDL: end_time)
     */
    @TableField("end_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime finishTime;

    /**
     * 建议复诊日期 (DDL: follow_up_date)
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private LocalDate followUpDate;

    /**
     * 复诊注意事项与叮嘱 (DDL: follow_up_note)
     */
    private String followUpNote;

    /**
     * 乐观锁版本号
     */
    @Version
    private Integer version;
}
