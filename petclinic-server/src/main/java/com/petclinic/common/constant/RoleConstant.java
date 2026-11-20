package com.petclinic.common.constant;

/**
 * 用户角色常量
 */
public final class RoleConstant {
    private RoleConstant() {}

    public static final String ADMIN = "admin";    // 院长/管理员 (PC端)
    public static final String DOCTOR = "doctor";  // 兽医 (PC端)
    public static final String NURSE = "nurse";    // 前台/护士 (PC端)
    public static final String OWNER = "owner";    // 宠物主 (H5端)
}
