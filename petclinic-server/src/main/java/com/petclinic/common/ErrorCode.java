package com.petclinic.common;

import lombok.Getter;

/**
 * 统一错误码定义
 */
@Getter
public enum ErrorCode {

    // 基础 HTTP 状态码映射
    SUCCESS(200, "操作成功"),
    BAD_REQUEST(400, "参数错误或非法请求"),
    UNAUTHORIZED(401, "未认证或凭证已失效"),
    FORBIDDEN(403, "无权限访问当前资源"),
    NOT_FOUND(404, "请求的资源不存在"),
    INTERNAL_SERVER_ERROR(500, "系统内部服务器错误"),

    // 门诊业务规则错误码 (1000 - 1999)
    SLOT_EXHAUSTED(1001, "该时段号源已售罄，号源不足"),
    APPOINTMENT_CONFLICT(1002, "当前宠物在该时段已有预约，请勿重复预约"),
    MISSED_RESTRICTED(1003, "近期累计爽约达2次，已被限制预约7天"),
    RECORD_SUBMITTED_LOCKED(1004, "病历已正式提交归档，不可修改，仅可追加修正记录"),
    PRESCRIPTION_DISPENSED(1005, "处方药品已调配发放，不可作废或退费"),
    EXAM_ALREADY_EXECUTED(1006, "检查项目已执行，不可申请退费"),
    CANCEL_DEADLINE_PASSED(1007, "距离就诊不足2小时，已过免费取消时限，请按时就诊"),
    CHECK_IN_NOT_OPEN(1008, "尚未进入签到时段（仅支持就诊前30分钟内签到）"),
    QUEUE_TICKET_NOT_FOUND(1009, "排队号票不存在或状态已失效"),
    CALL_PASS_LIMIT_REACHED(1010, "已达到叫号顺延上限，转入待重排队列"),
    VISIT_STATUS_INVALID(1011, "当前就诊状态流转不合法"),
    USER_NOT_FOUND(1012, "用户不存在"),
    USER_PASSWORD_ERROR(1013, "用户名或密码错误"),
    PHONE_ALREADY_EXISTS(1014, "该手机号已被注册"),
    USERNAME_ALREADY_EXISTS(1015, "用户名已存在");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
