package com.petclinic.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 医生叫号请求参数
 */
@Data
public class QueueCallRequest {

    @NotNull(message = "科室ID不能为空")
    private Long deptId;

    @NotNull(message = "医生ID不能为空")
    private Long doctorId;

    private String roomNo;
}
