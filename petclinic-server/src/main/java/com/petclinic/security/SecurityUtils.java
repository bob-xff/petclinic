package com.petclinic.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.petclinic.common.BusinessException;
import com.petclinic.common.ErrorCode;
import com.petclinic.entity.ClinicDoctor;
import com.petclinic.entity.PetOwner;
import com.petclinic.mapper.ClinicDoctorMapper;
import com.petclinic.mapper.PetOwnerMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;

/**
 * 安全上下文工具类：提取当前已认证用户的 userId、角色、ownerId/doctorId 与业务归属校验
 */
public final class SecurityUtils {

    private SecurityUtils() {}

    public static Authentication getAuthentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return auth;
    }

    public static Long getCurrentUserId() {
        return getDetailLong("userId");
    }

    public static Long getCurrentOwnerIdFromToken() {
        return getDetailLong("ownerId");
    }

    public static Long getCurrentDoctorIdFromToken() {
        return getDetailLong("doctorId");
    }

    private static Long getDetailLong(String key) {
        Authentication auth = getAuthentication();
        if (auth == null) {
            return null;
        }
        Object details = auth.getDetails();
        if (details instanceof Map<?, ?> map) {
            Object val = map.get(key);
            if (val instanceof Number number) {
                return number.longValue();
            }
        }
        return null;
    }

    public static String getCurrentUsername() {
        Authentication auth = getAuthentication();
        return auth != null ? auth.getName() : null;
    }

    public static String getCurrentRole() {
        Authentication auth = getAuthentication();
        if (auth == null) {
            return null;
        }
        Object details = auth.getDetails();
        if (details instanceof Map<?, ?> map && map.get("role") != null) {
            return map.get("role").toString().toUpperCase();
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            String name = authority.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                return name.substring(5).toUpperCase();
            }
        }
        return null;
    }

    public static boolean isOwner() {
        return "OWNER".equalsIgnoreCase(getCurrentRole());
    }

    public static boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(getCurrentRole());
    }

    public static boolean isDoctor() {
        return "DOCTOR".equalsIgnoreCase(getCurrentRole());
    }

    public static boolean isNurse() {
        return "NURSE".equalsIgnoreCase(getCurrentRole());
    }

    public static boolean isStaff() {
        String role = getCurrentRole();
        return "ADMIN".equalsIgnoreCase(role) || "DOCTOR".equalsIgnoreCase(role) || "NURSE".equalsIgnoreCase(role);
    }

    /**
     * 解析当前登录宠主对应的 pet_owner.id (优先读取 JWT 载荷，未命中时回查 DB)
     */
    public static Long resolveCurrentOwnerId(PetOwnerMapper petOwnerMapper) {
        Long tokenOwnerId = getCurrentOwnerIdFromToken();
        if (tokenOwnerId != null) {
            return tokenOwnerId;
        }
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        PetOwner owner = petOwnerMapper.selectOne(
                new LambdaQueryWrapper<PetOwner>().eq(PetOwner::getUserId, userId)
        );
        if (owner == null) {
            throw new AccessDeniedException("未找到当前账号对应的宠主档案");
        }
        return owner.getId();
    }

    /**
     * 解析当前登录医生对应的 clinic_doctor.id (优先读取 JWT 载荷，未命中时回查 DB)
     */
    public static Long resolveCurrentDoctorId(ClinicDoctorMapper clinicDoctorMapper) {
        Long tokenDoctorId = getCurrentDoctorIdFromToken();
        if (tokenDoctorId != null) {
            return tokenDoctorId;
        }
        Long userId = getCurrentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        ClinicDoctor doctor = clinicDoctorMapper.selectOne(
                new LambdaQueryWrapper<ClinicDoctor>().eq(ClinicDoctor::getUserId, userId)
        );
        return doctor != null ? doctor.getId() : null;
    }

    /**
     * 若当前用户为宠主，校验目标资源归属必须为本人；医护及管理员放行
     */
    public static void assertOwnerOrStaff(Long resourceOwnerId, PetOwnerMapper petOwnerMapper) {
        if (isStaff()) {
            return;
        }
        if (isOwner()) {
            Long currentOwnerId = resolveCurrentOwnerId(petOwnerMapper);
            if (resourceOwnerId == null || !currentOwnerId.equals(resourceOwnerId)) {
                throw new AccessDeniedException("无权访问或操作其他宠主的数据");
            }
            return;
        }
        throw new AccessDeniedException("无权访问该资源");
    }
}
