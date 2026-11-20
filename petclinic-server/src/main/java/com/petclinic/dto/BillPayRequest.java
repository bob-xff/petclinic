package com.petclinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 账单支付确认请求
 */
@Data
public class BillPayRequest {

    @NotNull(message = "账单ID不能为空")
    private Long billId;

    @NotBlank(message = "支付渠道不能为空 (如 mock, wechat, alipay, cash)")
    private String payChannel;

    private String transactionNo;

    private Long cashierId;
}
