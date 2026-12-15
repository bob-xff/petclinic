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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 门诊电子病历实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("med_record")
public class MedRecord extends BaseEntity {

    /**
     * 关联病历修改审计日志
     */
    @TableField(exist = false)
    private List<MedRecordLog> logs;

    /**
     * 病历流水编号 (业务展示字段，非DB列)
     */
    @TableField(exist = false)
    private String recordNo;

    /**
     * 关联就诊记录 ID (clinic_visit.id)
     */
    private Long visitId;

    /**
     * 关联宠物 ID
     */
    private Long petId;

    /**
     * 关联宠物主 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long ownerId;

    /**
     * 主诊兽医 ID
     */
    private Long doctorId;

    /**
     * 就诊科室 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long deptId;

    /**
     * 本次就诊体重 (kg, 规则6: 必填)
     */
    private BigDecimal weight;

    /**
     * 主诉 (规则6: 必填，记录宠物就诊核心症状与发病天数)
     */
    private String chiefComplaint;

    /**
     * 现病史 (发病诱因、病程发展及既往用药)
     */
    private String presentIllness;

    /**
     * 体格检查 (体温、心率、呼吸、黏膜颜色、触诊等)
     */
    private String physicalExam;

    /**
     * 诊断结论 (规则6: 必填，处方须与此诊断关联)
     */
    private String diagnosis;

    /**
     * 医嘱与饲喂注意事项
     */
    private String medicalAdvice;

    /**
     * 病历状态: draft(草稿), submitted(已提交已归档锁定)
     */
    private String status;

    /**
     * 提交归档锁定时间 (DDL: submitted_time)
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime submittedTime;

    /**
     * 建议复诊日期 (业务扩展字段，非DB列，DB存放在clinic_visit.follow_up_date)
     */
    @TableField(exist = false)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "Asia/Shanghai")
    private LocalDate revisitDate;

    /**
     * 是否开启复诊到期站内提醒 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Integer revisitRemind;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String petSpecies;

    @TableField(exist = false)
    private String petBreed;

    @TableField(exist = false)
    private String doctorName;

    @TableField(exist = false)
    private String doctorTitle;

    @TableField(exist = false)
    private String deptName;

    @TableField(exist = false)
    private String prescStatus;

    @TableField(exist = false)
    private List<MedPrescItem> prescriptionItems;

    @TableField(exist = false)
    private List<MedExamOrder> examOrders;
}
