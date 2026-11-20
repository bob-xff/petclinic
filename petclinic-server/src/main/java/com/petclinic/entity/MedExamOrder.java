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
import java.time.LocalDateTime;

/**
 * 检验检查申请单与报告结果实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("med_exam_order")
public class MedExamOrder extends BaseEntity {

    /**
     * 检查单号 (DDL: exam_no)
     */
    @TableField("exam_no")
    private String orderNo;

    /**
     * 关联就诊记录 ID
     */
    private Long visitId;

    /**
     * 关联病历 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long recordId;

    /**
     * 检查宠物 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long petId;

    /**
     * 宠物主 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long ownerId;

    /**
     * 开单兽医 ID
     */
    private Long doctorId;

    /**
     * 检查类型字典ID (DDL: exam_type_dict_id)
     */
    private Long examTypeDictId;

    /**
     * 检查类型 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String examType;

    /**
     * 检查项目名称 (如: 猫全套生化16项)
     */
    private String examName;

    /**
     * 检查收费单价 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private BigDecimal cost;

    /**
     * 申请单执行状态: PENDING_PAY(待缴费), PAID(已缴费待采样), EXECUTED(已采检), REPORTED(已出报告)
     */
    private String status;

    /**
     * 采样/化验操作人员 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long executorId;

    /**
     * 实际采样/执行时间 (DDL: executed_time)
     */
    @TableField("executed_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime executeTime;

    /**
     * 检验数值结果与文字诊断意见摘要
     */
    private String resultSummary;

    /**
     * 检验详细结果指标数据 (DDL: result_detail)
     */
    private String resultDetail;

    /**
     * 检查报告图像附件地址 (DDL: report_image)
     */
    @TableField("report_image")
    private String reportImageUrls;

    /**
     * 报告录入审核医师 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long reporterId;

    /**
     * 业务展示扩展字段 (非DB持久化列)
     */
    @TableField(exist = false)
    private String orderNumber;

    @TableField(exist = false)
    private String itemName;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String species;

    @TableField(exist = false)
    private String breed;

    @TableField(exist = false)
    private String ownerName;

    @TableField(exist = false)
    private String doctorName;

    public String getOrderNumber() {
        return this.orderNumber != null ? this.orderNumber : this.orderNo;
    }

    public String getItemName() {
        return this.itemName != null ? this.itemName : this.examName;
    }

    /**
     * 报告出具时间 (DDL: reported_time)
     */
    @TableField("reported_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime reportTime;

    public String getExamNo() {
        return this.orderNo;
    }

    public void setExamNo(String examNo) {
        this.orderNo = examNo;
    }

    public LocalDateTime getExecutedTime() {
        return this.executeTime;
    }

    public void setExecutedTime(LocalDateTime executedTime) {
        this.executeTime = executedTime;
    }

    public LocalDateTime getReportedTime() {
        return this.reportTime;
    }

    public void setReportedTime(LocalDateTime reportedTime) {
        this.reportTime = reportedTime;
    }

    public String getReportImage() {
        return this.reportImageUrls;
    }

    public void setReportImage(String reportImage) {
        this.reportImageUrls = reportImage;
    }
}
