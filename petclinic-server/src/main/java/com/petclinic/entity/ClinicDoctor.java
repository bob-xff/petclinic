package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 门诊兽医信息实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("clinic_doctor")
public class ClinicDoctor extends BaseEntity {

    /**
     * 关联系统用户 ID (sys_user.id)
     */
    private Long userId;

    /**
     * 所属科室 ID (clinic_dept.id)
     */
    private Long deptId;

    /**
     * 兽医姓名 (关联 sys_user.real_name，非DB列)
     */
    @TableField(exist = false)
    private String doctorName;

    /**
     * 职称 (如: 主任医师, 主治兽医师, 执业兽医师)
     */
    private String title;

    /**
     * 擅长专长描述 (如: 犬猫软组织外科、消化系统疾病)
     */
    private String specialty;

    /**
     * 门诊挂号费用 (DDL: consultation_fee)
     */
    @TableField("consultation_fee")
    private BigDecimal regFee;

    /**
     * 医生个人介绍 (扩展展示字段，非DB列)
     */
    @TableField(exist = false)
    private String intro;

    /**
     * 头像图片 URL (关联 sys_user.avatar，非DB列)
     */
    @TableField(exist = false)
    private String avatar;

    /**
     * 在职/出诊状态: 1正常出诊, 0停诊休假
     */
    private Integer status;

    public BigDecimal getConsultationFee() {
        return this.regFee;
    }

    public void setConsultationFee(BigDecimal consultationFee) {
        this.regFee = consultationFee;
    }
}
