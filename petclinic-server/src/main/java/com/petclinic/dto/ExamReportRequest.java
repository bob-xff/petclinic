package com.petclinic.dto;

import cn.hutool.core.util.StrUtil;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 检验报告回填请求
 */
@Data
public class ExamReportRequest {

    private Long examOrderId;

    private String resultSummary;

    private String conclusion;

    private List<Map<String, Object>> indicators;

    private String reportImageUrls;

    private Long reporterId;

    public String resolveResultSummary() {
        if (StrUtil.isNotBlank(resultSummary)) return resultSummary;
        if (StrUtil.isNotBlank(conclusion)) return conclusion;
        return "";
    }
}
