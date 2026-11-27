package com.petclinic.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.petclinic.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 系统用户账号实体 (前台/兽医/管理员/宠物主)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class SysUser extends BaseEntity {

    /**
     * 登录用户名
     */
    private String username;

    /**
     * 加密密码 (仅允许反序列化入参，严禁向客户端序列化输出)
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 用户角色: ADMIN(院长/管理员), DOCTOR(兽医), NURSE(前台/护士), OWNER(宠主)
     */
    private String role;

    /**
     * 手机号码
     */
    private String phone;

    /**
     * 头像图片 URL
     */
    private String avatar;

    /**
     * 账号状态: 1启用, 0禁用
     */
    private Integer status;

    /**
     * 最后登录时间 (DDL: last_login_time)
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "Asia/Shanghai")
    private LocalDateTime lastLoginTime;
}
