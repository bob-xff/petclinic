package com.petclinic.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.Result;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

/**
 * Spring Security 6 核心安全配置
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 禁用 CSRF（前后端分离无状态模式）
                .csrf(AbstractHttpConfigurer::disable)
                // 开启跨域支持（配合 CorsFilter）
                .cors(Customizer.withDefaults())
                // 会话管理设置为无状态
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 请求授权规则
                .authorizeHttpRequests(auth -> auth
                        // 登录注册开放端点
                        .requestMatchers("/api/v1/auth/**").permitAll()
                        // 候诊大屏公共端点及轮询接口
                        .requestMatchers("/screen/**", "/api/v1/queue/screen/**").permitAll()
                        // 公共科室、医生、可用号源时段、公开评价及字典数据开放查询
                        .requestMatchers("/api/v1/depts/**", "/api/v1/doctors/**", "/api/v1/dicts/**", "/api/v1/reviews/page", "/api/v1/schedules/available-slots", "/api/v1/schedules/week").permitAll()
                        // WebSocket 连接端点
                        .requestMatchers("/ws/**", "/ws/queue/**").permitAll()
                        // 静态资源与错误路径及H2控制台
                        .requestMatchers("/error", "/favicon.ico", "/h2-console/**").permitAll()
                        // 其他请求均需认证
                        .anyRequest().authenticated()
                )
                .headers(headers -> headers.frameOptions(frame -> frame.disable()))
                // 异常响应处理 (返回 401/403 统一 JSON 格式)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            try (PrintWriter writer = response.getWriter()) {
                                writer.write(objectMapper.writeValueAsString(
                                        Result.fail(ErrorCode.UNAUTHORIZED.getCode(), "认证失效或未提供访问令牌: " + authException.getMessage())
                                ));
                            }
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            try (PrintWriter writer = response.getWriter()) {
                                writer.write(objectMapper.writeValueAsString(
                                        Result.fail(ErrorCode.FORBIDDEN.getCode(), "无权访问此资源: " + accessDeniedException.getMessage())
                                ));
                            }
                        })
                )
                // 添加 JWT 过滤器
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
