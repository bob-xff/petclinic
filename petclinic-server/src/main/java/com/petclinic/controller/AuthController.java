package com.petclinic.controller;

import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.Result;
import com.petclinic.dto.ChangePasswordRequest;
import com.petclinic.dto.LoginRequest;
import com.petclinic.dto.LoginResponse;
import com.petclinic.dto.RegisterRequest;
import com.petclinic.entity.SysUser;
import com.petclinic.security.SecurityUtils;
import com.petclinic.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户认证与鉴权控制器
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return Result.ok(response);
    }

    @PostMapping("/register")
    public Result<SysUser> register(@Valid @RequestBody RegisterRequest request) {
        SysUser user = authService.register(request);
        return Result.ok("注册成功", user);
    }

    @GetMapping({"/info", "/me"})
    public Result<LoginResponse> getInfo() {
        LoginResponse currentUser = authService.getCurrentUser();
        return Result.ok(currentUser);
    }

    /**
     * 注销当前令牌：将其 jti 加入服务端黑名单立即失效
     */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            authService.logout(bearer.substring(7));
        }
        return Result.ok("注销成功，当前令牌已吊销", null);
    }

    /**
     * 全端登出：使当前账号此前签发的所有令牌立即失效
     */
    @PostMapping("/logout-all")
    public Result<Void> logoutAll() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        authService.revokeUserTokens(userId);
        return Result.ok("已注销全部登录会话", null);
    }

    /**
     * 修改登录密码并强制失效全部历史令牌
     */
    @RequestMapping(value = "/password", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return Result.ok("密码修改成功，请使用新密码重新登录", null);
    }

    /**
     * 管理员强制吊销指定用户的全部活跃令牌
     */
    @PostMapping("/users/{userId:\\d+}/revoke")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> revokeUserSessions(@PathVariable Long userId) {
        authService.revokeUserTokens(userId);
        return Result.ok("已吊销指定用户的全部登录令牌", null);
    }
}
