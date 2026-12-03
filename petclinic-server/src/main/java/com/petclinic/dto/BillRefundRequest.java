package com.petclinic.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 门诊退款申请请求
 */
@Data
public class BillRefundRequest {

    private Long billId;

    /**
     * 若部分退款，则指定退款收费明细项 ID
     */
    private Long billItemId;

    private BigDecimal refundAmount;

    private String refundReason;
}
