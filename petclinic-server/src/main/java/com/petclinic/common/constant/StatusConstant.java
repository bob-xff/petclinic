package com.petclinic.common.constant;

/**
 * 业务状态常量字典
 */
public final class StatusConstant {
    private StatusConstant() {}

    /**
     * 通用状态
     */
    public static final String ENABLED = "enabled";
    public static final String DISABLED = "disabled";

    /**
     * 预约状态
     */
    public static final class Appointment {
        public static final String BOOKED = "booked";          // 已预约
        public static final String CHECKED_IN = "checked_in";  // 已签到
        public static final String CANCELLED = "cancelled";    // 已取消
        public static final String MISSED = "missed";          // 爽约
        public static final String COMPLETED = "completed";    // 已完成
    }

    /**
     * 排队号票状态 (3 诊室叫号调度)
     */
    public static final class QueueTicket {
        public static final String WAITING = "waiting";        // 候诊中
        public static final String CALLING = "calling";        // 呼叫中
        public static final String CONSULTING = "consulting";  // 就诊中
        public static final String PASSED = "passed";          // 已过号 (顺延2位)
        public static final String REQUEUE = "requeue";        // 待重排
        public static final String FINISHED = "finished";      // 已完成
    }

    /**
     * 门诊就诊单生命周期状态 (状态机)
     */
    public static final class Visit {
        public static final String BOOKED = "booked";          // 已预约
        public static final String CHECKED_IN = "checked_in";  // 已签到
        public static final String WAITING = "waiting";        // 候诊中
        public static final String CONSULTING = "consulting";  // 就诊中
        public static final String TO_PAY = "to_pay";          // 待缴费 (先诊后付)
        public static final String FINISHED = "finished";      // 已完成
        public static final String PASSED = "passed";          // 已过号
        public static final String CANCELLED = "cancelled";    // 已取消
        public static final String MISSED = "missed";          // 爽约
    }

    /**
     * 病历状态
     */
    public static final class MedRecord {
        public static final String DRAFT = "draft";            // 草稿
        public static final String SUBMITTED = "submitted";    // 已提交 (提交后不可修改，仅可追加)
    }

    /**
     * 处方状态
     */
    public static final class Prescription {
        public static final String PENDING_PAYMENT = "pending_payment"; // 待缴费
        public static final String PAID = "paid";                       // 已缴费
        public static final String DISPENSED = "dispensed";             // 已发药 (已发药不可退)
        public static final String VOIDED = "voided";                   // 已作废
    }

    /**
     * 检查单状态
     */
    public static final class ExamOrder {
        public static final String PENDING_PAYMENT = "pending_payment"; // 待缴费
        public static final String PAID = "paid";                       // 已缴费待检查
        public static final String EXECUTED = "executed";               // 已检查待出报告 (已执行不可退)
        public static final String REPORTED = "reported";               // 已出报告
        public static final String CANCELLED = "cancelled";             // 已取消
    }

    /**
     * 门诊账单支付状态
     */
    public static final class Bill {
        public static final String UNPAID = "unpaid";                     // 待支付
        public static final String PAID = "paid";                         // 已支付
        public static final String REFUNDED = "refunded";                 // 已全额退款
        public static final String PARTIAL_REFUNDED = "partial_refunded"; // 部分退款
    }

    /**
     * 账单项目类型
     */
    public static final class BillItemType {
        public static final String REGISTRATION = "registration"; // 挂号诊查费
        public static final String MEDICINE = "medicine";         // 药品费
        public static final String EXAM = "exam";                 // 检验检查费
        public static final String TREATMENT = "treatment";       // 治疗处置费
        public static final String VACCINE = "vaccine";           // 疫苗免疫费
    }

    /**
     * 疫苗免疫与驱虫类型
     */
    public static final class VaccineType {
        public static final String VACCINE = "vaccine";             // 疫苗
        public static final String DEWORM_INNER = "deworm_inner";   // 体内驱虫
        public static final String DEWORM_OUTER = "deworm_outer";   // 体外驱虫
    }

    /**
     * 评价审核状态
     */
    public static final class Review {
        public static final String PENDING = "pending";   // 待审核
        public static final String APPROVED = "approved"; // 审核通过
        public static final String REJECTED = "rejected"; // 已隐藏/驳回
    }

    /**
     * 消息通知类型
     */
    public static final class NotificationType {
        public static final String QUEUE_CALL = "queue_call";         // 叫号提醒
        public static final String APPOINT_REMIND = "appoint_remind"; // 预约提醒
        public static final String VACCINE_DUE = "vaccine_due";       // 疫苗到期提醒 (提前7天)
        public static final String REVISIT_REMIND = "revisit_remind"; // 复诊提醒
        public static final String SYSTEM = "system";                 // 系统公告
    }
}
