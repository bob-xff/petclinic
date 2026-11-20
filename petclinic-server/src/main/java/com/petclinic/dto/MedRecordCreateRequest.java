package com.petclinic.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 录入病历请求参数
 */
@Data
public class MedRecordCreateRequest {

    @NotNull(message = "就诊ID不能为空")
    private Long visitId;

    private Long petId;

    private Long ownerId;

    private Long doctorId;

    private Long deptId;

    @NotNull(message = "本次就诊体重必填")
    private BigDecimal weight;

    @NotBlank(message = "主诉必填")
    private String chiefComplaint;

    private String presentIllness;

    private String physicalExam;

    @NotBlank(message = "诊断结论必填")
    private String diagnosis;

    private String medicalAdvice;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate revisitDate;

    private Integer revisitRemind;
}
