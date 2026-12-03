package com.petclinic.dto;

import cn.hutool.core.util.StrUtil;
import lombok.Data;

/**
 * 账单支付确认请求
 */
@Data
public class BillPayRequest {

    private Long billId;

    private String payChannel;

    private String payMethod;

    private String transactionNo;

    private Long cashierId;

    public String resolvePayChannel() {
        if (StrUtil.isNotBlank(payChannel)) return payChannel;
        if (StrUtil.isNotBlank(payMethod)) return payMethod;
        return "MOCK";
    }
}
