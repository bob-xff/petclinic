package com.petclinic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.LoginRequest;
import com.petclinic.dto.LoginResponse;
import com.petclinic.dto.RegisterRequest;
import com.petclinic.entity.SysUser;

/**
 * 认证与用户服务接口
 */
public interface AuthService extends IService<SysUser> {

    /**
     * 用户统一登录
     */
    LoginResponse login(LoginRequest request);

    /**
     * 用户注册
     */
    SysUser register(RegisterRequest request);

    /**
     * 获取当前登录用户信息
     */
    LoginResponse getCurrentUser();
}
