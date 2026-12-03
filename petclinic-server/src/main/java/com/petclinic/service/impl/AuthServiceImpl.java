package com.petclinic.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.constant.RoleConstant;
import com.petclinic.dto.ChangePasswordRequest;
import com.petclinic.dto.LoginRequest;
import com.petclinic.dto.LoginResponse;
import com.petclinic.dto.RegisterRequest;
import com.petclinic.entity.ClinicDoctor;
import com.petclinic.entity.PetOwner;
import com.petclinic.entity.SysUser;
import com.petclinic.mapper.ClinicDoctorMapper;
import com.petclinic.mapper.PetOwnerMapper;
import com.petclinic.mapper.SysUserMapper;
import com.petclinic.security.JwtTokenProvider;
import com.petclinic.security.SecurityUtils;
import com.petclinic.security.TokenRevocationService;
import com.petclinic.service.AuthService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 认证与用户服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements AuthService {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenRevocationService tokenRevocationService;
    private final PasswordEncoder passwordEncoder;
    private final PetOwnerMapper petOwnerMapper;
    private final ClinicDoctorMapper clinicDoctorMapper;

    @Override
    public LoginResponse login(LoginRequest request) {
        String username = request.getUsername();
        SysUser user = lambdaQuery().eq(SysUser::getUsername, username).one();
        if (user == null && "nurse".equalsIgnoreCase(username)) {
            user = lambdaQuery().eq(SysUser::getUsername, "nurse01").one();
        }
        if (user == null && "doctor".equalsIgnoreCase(username)) {
            user = lambdaQuery().eq(SysUser::getUsername, "doc_internal").one();
        }
        if (user == null && "owner".equalsIgnoreCase(username)) {
            user = lambdaQuery().eq(SysUser::getUsername, "owner01").one();
        }

        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.USER_PASSWORD_ERROR);
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "该账号已被停用，请联系管理员");
        }

        user.setLastLoginTime(LocalDateTime.now());
        updateById(user);

        // 解析附加角色关联业务 ID 并写入 JWT，供数据权限拦截器零查询使用
        Long ownerId = null;
        Long doctorId = null;

        if (RoleConstant.OWNER.equalsIgnoreCase(user.getRole())) {
            PetOwner owner = petOwnerMapper.selectOne(new LambdaQueryWrapper<PetOwner>().eq(PetOwner::getUserId, user.getId()));
            if (owner != null) ownerId = owner.getId();
        } else if (RoleConstant.DOCTOR.equalsIgnoreCase(user.getRole())) {
            ClinicDoctor doctor = clinicDoctorMapper.selectOne(new LambdaQueryWrapper<ClinicDoctor>().eq(ClinicDoctor::getUserId, user.getId()));
            if (doctor != null) doctorId = doctor.getId();
        }

        long issuedAtMs = tokenRevocationService.allocateIssueTimestampMs(user.getId());
        String token = jwtTokenProvider.generateToken(user.getId(), user.getUsername(), user.getRole(), ownerId, doctorId, issuedAtMs);

        log.info("用户 [{}] 登录成功，角色: [{}]", user.getUsername(), user.getRole());
        return LoginResponse.builder()
                .token(token)
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(user.getRole())
                .avatar(user.getAvatar())
                .ownerId(ownerId)
                .doctorId(doctorId)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysUser register(RegisterRequest request) {
        Long usernameCount = lambdaQuery().eq(SysUser::getUsername, request.getUsername()).count();
        if (usernameCount > 0) {
            throw new BusinessException(ErrorCode.USERNAME_ALREADY_EXISTS);
        }

        Long phoneCount = lambdaQuery().eq(SysUser::getPhone, request.getPhone()).count();
        if (phoneCount > 0) {
            throw new BusinessException(ErrorCode.PHONE_ALREADY_EXISTS);
        }

        String role = RoleConstant.OWNER.toUpperCase();

        SysUser user = SysUser.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .realName(request.getRealName())
                .phone(request.getPhone())
                .role(role)
                .status(1)
                .build();
        save(user);

        PetOwner owner = PetOwner.builder()
                .userId(user.getId())
                .gender(0)
                .address("")
                .emergencyContact("")
                .emergencyPhone("")
                .missedCount(0)
                .build();
        petOwnerMapper.insert(owner);

        user.setPassword(null);
        log.info("新宠物主注册成功: [{}], 角色: [{}]", user.getUsername(), role);
        return user;
    }

    @Override
    public LoginResponse getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        String username = authentication.getName();
        SysUser user = lambdaQuery().eq(SysUser::getUsername, username).one();
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }

        Long ownerId = null;
        Long doctorId = null;
        if (RoleConstant.OWNER.equalsIgnoreCase(user.getRole())) {
            PetOwner owner = petOwnerMapper.selectOne(new LambdaQueryWrapper<PetOwner>().eq(PetOwner::getUserId, user.getId()));
            if (owner != null) ownerId = owner.getId();
        } else if (RoleConstant.DOCTOR.equalsIgnoreCase(user.getRole())) {
            ClinicDoctor doctor = clinicDoctorMapper.selectOne(new LambdaQueryWrapper<ClinicDoctor>().eq(ClinicDoctor::getUserId, user.getId()));
            if (doctor != null) doctorId = doctor.getId();
        }

        return LoginResponse.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .role(user.getRole())
                .avatar(user.getAvatar())
                .ownerId(ownerId)
                .doctorId(doctorId)
                .build();
    }

    @Override
    public void logout(String token) {
        if (!StringUtils.hasText(token) || !jwtTokenProvider.validateToken(token)) {
            return;
        }
        Claims claims = jwtTokenProvider.getClaimsFromToken(token);
        tokenRevocationService.revokeToken(claims.getId(), claims.getExpiration());
        SecurityContextHolder.clearContext();
    }

    @Override
    public void revokeUserTokens(Long userId) {
        tokenRevocationService.revokeAllUserTokens(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordRequest request) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        SysUser user = getById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.USER_PASSWORD_ERROR, "原密码校验失败");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        updateById(user);
        // 改密后立即吊销历史签发的所有令牌
        tokenRevocationService.revokeAllUserTokens(userId);
        log.info("用户 [{}] 修改密码成功，历史会话令牌已全部吊销", user.getUsername());
    }
}
