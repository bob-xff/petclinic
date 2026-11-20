package com.petclinic.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

/**
 * 创建预约挂号请求参数
 */
@Data
public class AppointmentCreateRequest {

    @NotNull(message = "宠物主人ID不能为空")
    private Long ownerId;

    @NotNull(message = "宠物ID不能为空")
    private Long petId;

    @NotNull(message = "就诊医生ID不能为空")
    private Long doctorId;

    @NotNull(message = "挂号科室ID不能为空")
    private Long deptId;

    @NotNull(message = "号源排班ID不能为空")
    private Long scheduleId;

    @NotNull(message = "预约日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate appointDate;

    @NotNull(message = "预约时段不能为空")
    private String timeSlot;

    private String remark;
}
