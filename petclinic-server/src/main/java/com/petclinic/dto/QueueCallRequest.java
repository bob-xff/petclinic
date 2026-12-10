package com.petclinic.dto;

import lombok.Data;

/**
 * 医生/前台叫号请求参数
 */
@Data
public class QueueCallRequest {

    private Long deptId;

    private Long doctorId;

    private String roomNo;

    private String roomNumber;
}
