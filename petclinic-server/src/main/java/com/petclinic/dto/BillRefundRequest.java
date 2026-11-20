package com.petclinic.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 门诊退款申请请求
 */
@Data
public class BillRefundRequest {

    @NotNull(message = "账单ID不能为空")
    private Long billId;

    /**
     * 若部分退款，则指定退款收费明细项 ID
     */
    private Long billItemId;

    private String refundReason;
}
