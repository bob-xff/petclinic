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
 * 门诊收费账单主表实体 (先诊后付)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("fin_bill")
public class FinBill extends BaseEntity {

    /**
     * 账单流水号 (如: BILL202611170001)
     */
    private String billNo;

    /**
     * 关联就诊记录 ID
     */
    private Long visitId;

    /**
     * 关联宠物主 ID
     */
    private Long ownerId;

    /**
     * 关联就诊宠物 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long petId;

    /**
     * 账单应收总金额
     */
    private BigDecimal totalAmount;

    /**
     * 优惠/减免金额 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private BigDecimal discountAmount;

    /**
     * 实际支付金额 (DDL: paid_amount)
     */
    @TableField("paid_amount")
    private BigDecimal actualAmount;

    /**
     * 支付方式 (DDL: pay_method, WECHAT, ALIPAY, CASH, MOCK)
     */
    @TableField("pay_method")
    private String payChannel;

    /**
     * 账单状态 (DDL: status, UNPAID(待缴费), PAID(已缴费), REFUNDED(全额退款), PARTIAL_REFUND(部分退款))
     */
    @TableField("status")
    private String payStatus;

    /**
     * 支付成功完成时间 (DDL: paid_time)
     */
    @TableField("paid_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime payTime;

    /**
     * 外部支付交易交易流水号 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String transactionNo;

    /**
     * 收银员/操作前台 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long cashierId;

    /**
     * 业务展示扩展字段 (非DB列)
     */
    @TableField(exist = false)
    private String billNumber;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String species;

    @TableField(exist = false)
    private String ownerName;

    @TableField(exist = false)
    private String ownerPhone;

    @TableField(exist = false)
    private String doctorName;

    public String getBillNumber() {
        return this.billNumber != null ? this.billNumber : this.billNo;
    }

    public BigDecimal getPaidAmount() {
        return this.actualAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        this.actualAmount = paidAmount;
    }

    public String getPayMethod() {
        return this.payChannel;
    }

    public void setPayMethod(String payMethod) {
        this.payChannel = payMethod;
    }

    public String getStatus() {
        return this.payStatus;
    }

    public void setStatus(String status) {
        this.payStatus = status;
    }

    public LocalDateTime getPaidTime() {
        return this.payTime;
    }

    public void setPaidTime(LocalDateTime paidTime) {
        this.payTime = paidTime;
    }
}
