package com.petclinic.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Date;

/**
 * JWT 请求认证拦截过滤器 (含 jti 黑名单与用户级失效水位线校验)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenRevocationService tokenRevocationService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            String token = resolveToken(request);
            if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {
                Claims claims = jwtTokenProvider.getClaimsFromToken(token);
                String jti = claims.getId();
                Object userIdObj = claims.get("userId");
                Long userId = (userIdObj instanceof Number number) ? number.longValue() : null;
                Object iatMsObj = claims.get("iatMs");
                long issuedAtMs = (iatMsObj instanceof Number number)
                        ? number.longValue()
                        : (claims.getIssuedAt() != null ? claims.getIssuedAt().getTime() : 0L);

                if (tokenRevocationService.isTokenRevoked(jti)) {
                    log.warn("[Security] 拒绝已吊销的 JWT 令牌 jti={}", jti);
                } else if (tokenRevocationService.isUserTokenInvalidated(userId, issuedAtMs)) {
                    log.warn("[Security] 拒绝已全端失效的历史 JWT 令牌 userId={}, jti={}", userId, jti);
                } else {
                    Authentication authentication = jwtTokenProvider.getAuthentication(token, claims);
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            }
        } catch (Exception e) {
            log.error("无法在安全上下文中设置用户身份认证: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
