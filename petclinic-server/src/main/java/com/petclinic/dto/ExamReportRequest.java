package com.petclinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 检验报告回填请求
 */
@Data
public class ExamReportRequest {

    @NotNull(message = "检查单ID不能为空")
    private Long examOrderId;

    @NotBlank(message = "检验指标数值或结果总结不能为空")
    private String resultSummary;

    private String reportImageUrls;

    @NotNull(message = "出具报告医生ID不能为空")
    private Long reporterId;
}
