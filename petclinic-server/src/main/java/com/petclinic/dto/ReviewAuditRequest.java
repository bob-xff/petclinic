package com.petclinic.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 评价审核与回复请求
 */
@Data
public class ReviewAuditRequest {

    private Long reviewId;

    @NotBlank(message = "审核状态不能为空: approved(通过), rejected(驳回)")
    private String status;

    private String auditReply;
}
