package com.petclinic.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 提交就诊评价请求
 */
@Data
public class ReviewCreateRequest {

    @NotNull(message = "就诊ID不能为空")
    private Long visitId;

    @NotNull(message = "宠主ID不能为空")
    private Long ownerId;

    private Long doctorId;
    private Long deptId;

    @NotNull(message = "评分不能为空")
    @Min(value = 1, message = "评分最低为1星")
    @Max(value = 5, message = "评分最高为5星")
    private Integer starRating;

    @NotBlank(message = "评价内容不能为空")
    private String content;

    private Integer isAnonymous;
}
