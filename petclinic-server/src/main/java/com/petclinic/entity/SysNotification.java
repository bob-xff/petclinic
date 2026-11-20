package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 站内通知与提醒实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("sys_notification")
public class SysNotification extends BaseEntity {

    /**
     * 接收用户 ID (sys_user.id)
     */
    private Long userId;

    /**
     * 关联宠物主 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long ownerId;

    /**
     * 通知消息标题
     */
    private String title;

    /**
     * 消息详细正文
     */
    private String content;

    /**
     * 消息业务类型: VACCINE_REMINDER, APPOINTMENT, QUEUE_CALL, FOLLOW_UP, SYSTEM
     */
    private String type;

    /**
     * 是否已读: 0-未读, 1-已读
     */
    private Integer isRead;

    /**
     * 关联业务实体主键ID (DDL: related_id)
     */
    private Long relatedId;

    /**
     * 关联业务实体类别 (DDL: related_type)
     */
    private String relatedType;

    /**
     * 读取查看时间 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime readTime;
}
