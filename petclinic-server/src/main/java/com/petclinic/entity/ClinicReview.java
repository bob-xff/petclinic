package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 宠物主就诊服务满意度评价实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("clinic_review")
public class ClinicReview extends BaseEntity {

    /**
     * 关联就诊记录 ID
     */
    private Long visitId;

    /**
     * 关联宠物主 ID
     */
    private Long ownerId;

    /**
     * 评价兽医 ID
     */
    private Long doctorId;

    /**
     * 评价科室 ID (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Long deptId;

    /**
     * 满意度星级评分 (1 到 5 星, DDL: rating)
     */
    @TableField("rating")
    private Integer starRating;

    /**
     * 评价正文内容
     */
    private String content;

    /**
     * 是否匿名发表: 0-公开, 1-匿名脱敏展示
     */
    private Integer isAnonymous;

    /**
     * 审核管理状态: PENDING(待审), APPROVED(审核通过), REJECTED(驳回), HIDDEN(隐藏)
     */
    private String status;

    /**
     * 医护工作台回复内容 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private String auditReply;

    @TableField(exist = false)
    private String doctorReply;

    @TableField(exist = false)
    private java.time.LocalDateTime replyTime;

    public Integer getRating() {
        return this.starRating;
    }

    public void setRating(Integer rating) {
        this.starRating = rating;
    }
}
