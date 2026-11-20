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
 * 门诊处方单主表实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("med_prescription")
public class MedPrescription extends BaseEntity {

    /**
     * 处方流水号 (DDL: prescription_no)
     */
    @TableField("prescription_no")
    private String prescNo;

    /**
     * 关联就诊记录 ID
     */
    private Long visitId;

    /**
     * 关联电子病历 ID
     */
    private Long recordId;

    /**
     * 就诊宠物 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long petId;

    /**
     * 宠物主 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long ownerId;

    /**
     * 开方兽医 ID
     */
    private Long doctorId;

    /**
     * 关联诊断结论 (规则6: 处方必须绑定明确的病历诊断)
     */
    private String diagnosis;

    /**
     * 处方药品总金额
     */
    private BigDecimal totalAmount;

    /**
     * 处方状态: PENDING_PAY(待缴费), PAID(已缴费待发药), DISPENSED(已发药), VOIDED(已作废)
     */
    private String status;

    /**
     * 发药护士/药剂师 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long dispenserId;

    /**
     * 发药时间 (DDL: dispensed_time)
     */
    @TableField("dispensed_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime dispenseTime;

    /**
     * 处方作废原因说明 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String voidReason;

    public String getPrescriptionNo() {
        return this.prescNo;
    }

    public void setPrescriptionNo(String prescriptionNo) {
        this.prescNo = prescriptionNo;
    }

    public LocalDateTime getDispensedTime() {
        return this.dispenseTime;
    }

    public void setDispensedTime(LocalDateTime dispensedTime) {
        this.dispenseTime = dispensedTime;
    }
}
