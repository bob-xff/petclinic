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

import java.time.LocalDateTime;

/**
 * 门诊排队叫号票实体 (支撑 3 诊室并行调度与大屏显示)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("clinic_queue_ticket")
public class ClinicQueueTicket extends BaseEntity {

    /**
     * 叫号票号 (DDL: ticket_number, 如: A001, B002, C003)
     */
    @TableField("ticket_number")
    private String ticketNo;

    /**
     * 关联预约单 ID (clinic_appointment.id)
     */
    private Long appointmentId;

    /**
     * 关联就诊单 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long visitId;

    /**
     * 宠物主 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long ownerId;

    /**
     * 就诊宠物 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long petId;

    /**
     * 分配科室 ID (clinic_dept.id)
     */
    private Long deptId;

    /**
     * 当前主诊医生 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long doctorId;

    /**
     * 分配诊室房间号 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String roomNo;

    /**
     * 队列类型 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String queueType;

    /**
     * 累计呼叫次数 (规则4: 呼叫未到顺延，再叫不到转待重排)
     */
    private Integer callCount;

    /**
     * 当前队列排序序列号 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Integer sequenceNo;

    /**
     * 排队状态: waiting(候诊中), calling(呼叫中), consulting(就诊中), passed(已过号顺延), requeue(待重排), finished(已接诊完毕)
     */
    private String status;

    /**
     * 最近一次呼叫时间 (DDL: called_time)
     */
    @TableField("called_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime callTime;

    public String getTicketNumber() {
        return this.ticketNo;
    }

    public void setTicketNumber(String ticketNumber) {
        this.ticketNo = ticketNumber;
    }

    public LocalDateTime getCalledTime() {
        return this.callTime;
    }

    public void setCalledTime(LocalDateTime calledTime) {
        this.callTime = calledTime;
    }
}
