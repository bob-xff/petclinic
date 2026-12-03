package com.petclinic.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * JWT Token 产生、解析与校验组件 (基于 JJWT 0.12.5，支持 jti 吊销与业务归属载荷)
 */
@Slf4j
@Component
public class JwtTokenProvider {

    private static final String DEV_FALLBACK_SECRET = "cGV0Y2xpbmljLXNlY3JldC1rZXktZm9yLWp3dC10b2tlbi1hdXRoZW50aWNhdGlvbi0yMDI2";

    @Value("${jwt.secret:}")
    private String jwtSecret;

    @Value("${jwt.expiration:86400000}")
    private long jwtExpirationInMs;

    private final Environment environment;

    public JwtTokenProvider(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    public void validateSecret() {
        boolean isLocalOrTest = Arrays.stream(environment.getActiveProfiles())
                .anyMatch(p -> "local".equalsIgnoreCase(p) || "test".equalsIgnoreCase(p))
                || environment.getActiveProfiles().length == 0;

        if (!StringUtils.hasText(jwtSecret)) {
            if (isLocalOrTest) {
                jwtSecret = DEV_FALLBACK_SECRET;
                log.warn("[Security] 未配置环境变量 JWT_SECRET，当前 local/test 环境使用本地开发签名密钥。生产部署前请务必设置 >= 32 字节的 JWT_SECRET！");
            } else {
                throw new IllegalStateException("非本地环境必须通过环境变量 JWT_SECRET 配置不少于 32 字节的 JWT 密钥");
            }
        }
        if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("jwt.secret 长度不足 32 字节，无法满足 HMAC-SHA 密钥强度要求");
        }
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String username, String role) {
        return generateToken(userId, username, role, null, null, System.currentTimeMillis());
    }

    public String generateToken(Long userId, String username, String role, Long ownerId, Long doctorId) {
        return generateToken(userId, username, role, ownerId, doctorId, System.currentTimeMillis());
    }

    /**
     * 生成包含 jti、单调 iatMs、用户身份、角色与业务归属 ID 的 JWT Token
     */
    public String generateToken(Long userId, String username, String role, Long ownerId, Long doctorId, long issuedAtMs) {
        Date now = new Date(issuedAtMs);
        Date expiryDate = new Date(System.currentTimeMillis() + jwtExpirationInMs);

        var builder = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(username)
                .claim("userId", userId)
                .claim("iatMs", issuedAtMs)
                .claim("role", role != null ? role.toUpperCase() : "OWNER")
                .issuedAt(now)
                .expiration(expiryDate);

        if (ownerId != null) {
            builder.claim("ownerId", ownerId);
        }
        if (doctorId != null) {
            builder.claim("doctorId", doctorId);
        }
        return builder.signWith(getSigningKey()).compact();
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("无效的 JWT Token: {}", e.getMessage());
            return false;
        }
    }

    public Claims getClaimsFromToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String getJtiFromToken(String token) {
        return getClaimsFromToken(token).getId();
    }

    public Date getIssuedAtFromToken(String token) {
        return getClaimsFromToken(token).getIssuedAt();
    }

    public Date getExpirationFromToken(String token) {
        return getClaimsFromToken(token).getExpiration();
    }

    public String getUsernameFromToken(String token) {
        return getClaimsFromToken(token).getSubject();
    }

    public Long getUserIdFromToken(String token) {
        Object userId = getClaimsFromToken(token).get("userId");
        if (userId instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    public String getRoleFromToken(String token) {
        return (String) getClaimsFromToken(token).get("role");
    }

    /**
     * 从 Claims 中构建 Spring Security Authentication 认证对象
     */
    public Authentication getAuthentication(String token) {
        return getAuthentication(token, getClaimsFromToken(token));
    }

    public Authentication getAuthentication(String token, Claims claims) {
        String username = claims.getSubject();
        String role = (String) claims.get("role");
        String normalizedRole = role != null ? role.toUpperCase() : "ANONYMOUS";

        List<GrantedAuthority> authorities = Collections.singletonList(
                new SimpleGrantedAuthority("ROLE_" + normalizedRole)
        );

        User principal = new User(username, "", authorities);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(principal, token, authorities);

        Map<String, Object> details = new HashMap<>();
        putLongIfPresent(details, "userId", claims.get("userId"));
        putLongIfPresent(details, "ownerId", claims.get("ownerId"));
        putLongIfPresent(details, "doctorId", claims.get("doctorId"));
        details.put("role", normalizedRole);
        details.put("jti", claims.getId());
        auth.setDetails(details);
        return auth;
    }

    private void putLongIfPresent(Map<String, Object> target, String key, Object val) {
        if (val instanceof Number number) {
            target.put(key, number.longValue());
        }
    }
}
