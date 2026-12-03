package com.petclinic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.petclinic.dto.ChangePasswordRequest;
import com.petclinic.dto.LoginRequest;
import com.petclinic.dto.LoginResponse;
import com.petclinic.dto.RegisterRequest;
import com.petclinic.entity.SysUser;

/**
 * 认证与用户服务接口
 */
public interface AuthService extends IService<SysUser> {

    LoginResponse login(LoginRequest request);

    SysUser register(RegisterRequest request);

    LoginResponse getCurrentUser();

    /**
     * 吊销当前登录令牌
     */
    void logout(String token);

    /**
     * 吊销指定用户此前签发的全部令牌
     */
    void revokeUserTokens(Long userId);

    /**
     * 修改当前用户密码并立即吊销旧令牌
     */
    void changePassword(ChangePasswordRequest request);
}
