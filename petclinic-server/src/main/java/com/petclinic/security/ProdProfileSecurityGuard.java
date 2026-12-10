package com.petclinic.security;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 生产与演示环境安全基线守卫
 * 防止非 local/test 环境下意外开启 H2 控制台、空 CORS 或未设置生产环境变量
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProdProfileSecurityGuard {

    private final Environment environment;

    @Value("${spring.h2.console.enabled:false}")
    private boolean h2ConsoleEnabled;

    @Value("${petclinic.cors.allowed-origin-patterns:}")
    private String corsOriginPatterns;

    @PostConstruct
    public void validateSecurityProfile() {
        boolean isLocalOrTest = environment.acceptsProfiles(Profiles.of("local", "test"));
        if (!isLocalOrTest) {
            if (h2ConsoleEnabled) {
                throw new IllegalStateException("[Security] 禁止在非 local/test 环境开启 H2 Console！");
            }
            if (!StringUtils.hasText(corsOriginPatterns)) {
                throw new IllegalStateException("[Security] 非 local 环境必须显式配置 CORS_ALLOWED_ORIGINS 白名单！");
            }
            log.info("[Security] 非 local 运行配置安全自检通过 (H2 Console 已关闭, CORS 白名单已收紧)");
        }
    }
}
