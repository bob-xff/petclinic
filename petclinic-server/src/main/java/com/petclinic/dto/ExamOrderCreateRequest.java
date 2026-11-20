package com.petclinic.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 开立化验/检查申请单请求
 */
@Data
public class ExamOrderCreateRequest {

    @NotNull(message = "就诊ID不能为空")
    private Long visitId;

    private Long recordId;

    private Long petId;

    private Long ownerId;

    private Long doctorId;

    private Long examTypeDictId;

    private String examType;

    private String examName;

    private BigDecimal cost;

    // 前端多选检查项目列表
    private List<Long> examItemIds;

    // 临床申请备注/检查关注重点
    private String notes;
}
