package com.petclinic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 病历追加修正请求参数
 */
@Data
public class MedRecordLogRequest {

    @NotNull(message = "病历ID不能为空")
    private Long recordId;

    @NotNull(message = "兽医ID不能为空")
    private Long doctorId;

    @NotBlank(message = "修改/追加原因不能为空")
    private String modifyReason;

    @NotBlank(message = "追加修正内容不能为空")
    private String appendContent;
}
