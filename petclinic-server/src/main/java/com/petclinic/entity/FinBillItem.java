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
 * 门诊收费账单明细项实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("fin_bill_item")
public class FinBillItem extends BaseEntity {

    /**
     * 关联账单 ID (fin_bill.id)
     */
    private Long billId;

    /**
     * 费用项目类型: DRUG(药品), EXAM(检验检查), VACCINE(疫苗), TREATMENT(手术处置), CONSULTATION(挂号诊金)
     */
    private String itemType;

    /**
     * 业务来源关联 ID (处方明细ID / 检查单ID) (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long refId;

    /**
     * 收费项目名称
     */
    private String itemName;

    /**
     * 项目单价
     */
    private BigDecimal unitPrice;

    /**
     * 数量
     */
    private Integer quantity;

    /**
     * 明细小计金额 (DDL: subtotal)
     */
    @TableField("subtotal")
    private BigDecimal itemAmount;

    /**
     * 是否支持退费: 1可退款, 0不可退款 (DDL: refundable)
     */
    private Integer refundable;

    /**
     * 是否已退费: 0未退款, 1已办理退款 (DDL: refunded)
     */
    private Integer refunded;

    /**
     * 退费状态 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String refundStatus;

    public BigDecimal getSubtotal() {
        return this.itemAmount;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.itemAmount = subtotal;
    }
}
