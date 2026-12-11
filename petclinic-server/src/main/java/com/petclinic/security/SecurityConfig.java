package com.petclinic.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petclinic.common.ErrorCode;
import com.petclinic.common.Result;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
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

    @Value("${spring.h2.console.enabled:false}")
    private boolean h2ConsoleEnabled;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 禁用 CSRF（前后端分离无状态 JWT 模式）
                .csrf(AbstractHttpConfigurer::disable)
                // 开启跨域支持（配合 CorsFilter）
                .cors(Customizer.withDefaults())
                // 会话管理设置为无状态
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 请求授权规则
                .authorizeHttpRequests(auth -> {
                    // 登录、注册、登出开放端点 (/auth/info 与 /auth/me 需认证)
                    auth.requestMatchers("/api/v1/auth/login", "/api/v1/auth/register", "/api/v1/auth/logout").permitAll();
                    // 候诊大屏公共端点及轮询接口 (只读 GET)
                    auth.requestMatchers(HttpMethod.GET, "/screen/**", "/api/v1/queue/screen/**").permitAll();
                    // 公共科室、医生、可用号源时段、公开评价及字典数据仅开放只读 GET 查询，写接口必须认证鉴权
                    auth.requestMatchers(HttpMethod.GET,
                            "/api/v1/depts/**",
                            "/api/v1/departments/**",
                            "/api/v1/doctors/**",
                            "/api/v1/dicts/**",
                            "/api/v1/reviews/public",
                            "/api/v1/reviews/page",
                            "/api/v1/schedules/available-slots",
                            "/api/v1/schedules/available",
                            "/api/v1/schedules/slots",
                            "/api/v1/schedules/week"
                    ).permitAll();
                    // WebSocket 连接端点
                    auth.requestMatchers("/ws/**", "/ws/queue/**").permitAll();
                    // 已上传检验影像只读读取 (128位随机UUID文件名) 与静态资源
                    auth.requestMatchers(HttpMethod.GET, "/uploads/**").permitAll();
                    auth.requestMatchers("/error", "/favicon.ico").permitAll();
                    // 仅当 local profile 显式开启 H2 控制台时放行
                    if (h2ConsoleEnabled) {
                        auth.requestMatchers("/h2-console/**").permitAll();
                    }
                    // 其他请求均需认证
                    auth.anyRequest().authenticated();
                })
                // 限制同源 frame，防止点击劫持同时兼容本地 H2 控制台
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                // 异常响应处理 (返回 401/403 统一 JSON 格式)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            try (PrintWriter writer = response.getWriter()) {
                                writer.write(objectMapper.writeValueAsString(
                                        Result.fail(ErrorCode.UNAUTHORIZED.getCode(), "认证失效或未提供访问令牌")
                                ));
                            }
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            try (PrintWriter writer = response.getWriter()) {
                                writer.write(objectMapper.writeValueAsString(
                                        Result.fail(ErrorCode.FORBIDDEN.getCode(), "无权访问此资源")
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
