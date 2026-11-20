package com.petclinic.controller;

import com.petclinic.common.Result;
import com.petclinic.dto.LoginRequest;
import com.petclinic.dto.LoginResponse;
import com.petclinic.dto.RegisterRequest;
import com.petclinic.entity.SysUser;
import com.petclinic.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户认证与鉴权控制器
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * 用户统一登录认证
     */
    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return Result.ok(response);
    }

    /**
     * 宠物主或员工注册
     */
    @PostMapping("/register")
    public Result<SysUser> register(@Valid @RequestBody RegisterRequest request) {
        SysUser user = authService.register(request);
        return Result.ok("注册成功", user);
    }

    /**
     * 获取当前登录用户身份信息
     */
    @GetMapping({"/info", "/me"})
    public Result<LoginResponse> getInfo() {
        LoginResponse currentUser = authService.getCurrentUser();
        return Result.ok(currentUser);
    }

    /**
     * 用户注销登出
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok("注销成功", null);
    }
}
