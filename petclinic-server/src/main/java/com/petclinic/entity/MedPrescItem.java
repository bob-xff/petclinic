package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 处方药品明细实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("med_presc_item")
public class MedPrescItem extends BaseEntity {

    /**
     * 关联处方主表 ID (DDL: prescription_id)
     */
    @TableField("prescription_id")
    private Long prescId;

    /**
     * 药品字典ID (DDL: drug_dict_id)
     */
    private Long drugDictId;

    /**
     * 药品通用名 (DDL: drug_name)
     */
    @TableField("drug_name")
    private String medicineName;

    /**
     * 药品编码/字典编码 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String medicineCode;

    /**
     * 规格包装 (如: 0.25g*20片/盒)
     */
    private String specification;

    /**
     * 给药途径/用法 (如: 口服, 滴眼, 皮下注射, 外用)
     */
    private String usageMethod;

    /**
     * 给药频次 (如: 每日2次 BID, 每日3次 TID, 隔日1次 QOD)
     */
    private String frequency;

    /**
     * 用药天数
     */
    private Integer days;

    /**
     * 药品开具数量
     */
    private Integer quantity;

    /**
     * 计量包装单位 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String unit;

    /**
     * 药品单价
     */
    private BigDecimal unitPrice;

    /**
     * 金额小计 (quantity * unitPrice)
     */
    private BigDecimal subtotal;

    public Long getPrescriptionId() {
        return this.prescId;
    }

    public void setPrescriptionId(Long prescriptionId) {
        this.prescId = prescriptionId;
    }

    public String getDrugName() {
        return this.medicineName;
    }

    public void setDrugName(String drugName) {
        this.medicineName = drugName;
    }
}
