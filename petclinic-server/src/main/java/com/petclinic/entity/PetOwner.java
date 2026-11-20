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
 * 宠物主客户档案实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("pet_owner")
public class PetOwner extends BaseEntity {

    /**
     * 关联登录账号 ID (sys_user.id)
     */
    private Long userId;

    /**
     * 主人姓名 (关联 sys_user.real_name，非DB列)
     */
    @TableField(exist = false)
    private String name;

    /**
     * 联系手机号 (关联 sys_user.phone，非DB列)
     */
    @TableField(exist = false)
    private String phone;

    /**
     * 性别: 0未知/保密, 1男, 2女
     */
    private Integer gender;

    /**
     * 家庭常住地址
     */
    private String address;

    /**
     * 紧急联系人 (DDL: emergency_contact)
     */
    private String emergencyContact;

    /**
     * 紧急联系电话 (DDL: emergency_phone)
     */
    private String emergencyPhone;

    /**
     * 会员积分 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private Integer points;

    /**
     * 累计爽约次数 (DDL: no_show_count, 规则2: 爽约2次限制预约7天)
     */
    @TableField("no_show_count")
    private Integer missedCount;

    /**
     * 爽约禁约限制截止时间 (DDL: restrict_until)
     */
    @TableField("restrict_until")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime restrictExpireTime;

    /**
     * 档案状态 (关联 sys_user.status，非DB列)
     */
    @TableField(exist = false)
    private String status;

    /**
     * 名下宠物列表 (业务扩展字段，非DB列)
     */
    @TableField(exist = false)
    private java.util.List<PetInfo> pets;

    public String getRealName() {
        return this.name;
    }

    public void setRealName(String realName) {
        this.name = realName;
    }

    public Integer getNoShowCount() {
        return this.missedCount;
    }

    public void setNoShowCount(Integer noShowCount) {
        this.missedCount = noShowCount;
    }

    public Integer getMissCount() {
        return this.missedCount;
    }

    public LocalDateTime getRestrictedUntil() {
        return this.restrictExpireTime;
    }

    public LocalDateTime getRestrictUntil() {
        return this.restrictExpireTime;
    }

    public void setRestrictUntil(LocalDateTime restrictUntil) {
        this.restrictExpireTime = restrictUntil;
    }
}
