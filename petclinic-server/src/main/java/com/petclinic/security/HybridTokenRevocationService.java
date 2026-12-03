package com.petclinic.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 混合式令牌吊销存储实现：
 * - 始终维护本地带 TTL 自动清理的内存黑名单 (零外部依赖可独立运行)
 * - 当开启 petclinic.security.redis-revocation-enabled=true 且 Redis 可达时，自动双写/校验分布式黑名单
 */
@Slf4j
@Service
public class HybridTokenRevocationService implements TokenRevocationService {

    private static final String KEY_REVOKED_JTI = "petclinic:auth:revoked:jti:";
    private static final String KEY_USER_VALID_AFTER = "petclinic:auth:user_valid_after:";
    private static final long DEFAULT_TTL_MS = 24 * 60 * 60 * 1000L;

    private final Map<String, Long> localRevokedJtis = new ConcurrentHashMap<>();
    private final Map<Long, Long> localUserCutoffMs = new ConcurrentHashMap<>();
    private final Map<Long, Long> localLastIssuedMs = new ConcurrentHashMap<>();

    @Value("${petclinic.security.redis-revocation-enabled:false}")
    private boolean redisRevocationEnabled;

    @Autowired(required = false)
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public void revokeToken(String jti, Date expiration) {
        if (!StringUtils.hasText(jti)) {
            return;
        }
        long now = System.currentTimeMillis();
        long expireAtMs = (expiration != null && expiration.getTime() > now)
                ? expiration.getTime()
                : (now + DEFAULT_TTL_MS);

        cleanupExpiredJtis(now);
        localRevokedJtis.put(jti, expireAtMs);

        if (isRedisActive()) {
            try {
                long ttlMs = Math.max(1000L, expireAtMs - now);
                stringRedisTemplate.opsForValue().set(KEY_REVOKED_JTI + jti, "1", Duration.ofMillis(ttlMs));
            } catch (Exception e) {
                log.warn("[Security] Redis 写入 jti 黑名单失败，已降级使用本地黑名单: {}", e.getMessage());
            }
        }
        log.info("[Security] 已吊销令牌 jti={}", jti);
    }

    @Override
    public boolean isTokenRevoked(String jti) {
        if (!StringUtils.hasText(jti)) {
            return false;
        }
        long now = System.currentTimeMillis();
        Long localExp = localRevokedJtis.get(jti);
        if (localExp != null) {
            if (localExp > now) {
                return true;
            }
            localRevokedJtis.remove(jti);
        }

        if (isRedisActive()) {
            try {
                Boolean exists = stringRedisTemplate.hasKey(KEY_REVOKED_JTI + jti);
                if (Boolean.TRUE.equals(exists)) {
                    return true;
                }
            } catch (Exception e) {
                log.warn("[Security] Redis 校验 jti 黑名单异常，回退本地校验: {}", e.getMessage());
            }
        }
        return false;
    }

    @Override
    public synchronized void revokeAllUserTokens(Long userId) {
        if (userId == null) {
            return;
        }
        long lastIssued = localLastIssuedMs.getOrDefault(userId, 0L);
        long prevCutoff = localUserCutoffMs.getOrDefault(userId, 0L);
        long cutoffMs = Math.max(System.currentTimeMillis(), Math.max(lastIssued, prevCutoff));
        localUserCutoffMs.put(userId, cutoffMs);

        if (isRedisActive()) {
            try {
                stringRedisTemplate.opsForValue().set(
                        KEY_USER_VALID_AFTER + userId,
                        String.valueOf(cutoffMs),
                        Duration.ofMillis(DEFAULT_TTL_MS)
                );
            } catch (Exception e) {
                log.warn("[Security] Redis 写入用户令牌失效水位线失败，已降级使用本地水位线: {}", e.getMessage());
            }
        }
        log.info("[Security] 已吊销用户 [userId={}] 此前签发的全部令牌 (cutoffMs={})", userId, cutoffMs);
    }

    @Override
    public synchronized long allocateIssueTimestampMs(Long userId) {
        long now = System.currentTimeMillis();
        if (userId == null) {
            return now;
        }
        long cutoff = localUserCutoffMs.getOrDefault(userId, 0L);
        long lastIssued = localLastIssuedMs.getOrDefault(userId, 0L);
        long allocated = Math.max(now, Math.max(cutoff + 1, lastIssued + 1));
        localLastIssuedMs.put(userId, allocated);
        return allocated;
    }

    @Override
    public boolean isUserTokenInvalidated(Long userId, long issuedAtMs) {
        if (userId == null || issuedAtMs <= 0) {
            return false;
        }
        Long cutoffMs = localUserCutoffMs.get(userId);
        if (cutoffMs == null && isRedisActive()) {
            try {
                String val = stringRedisTemplate.opsForValue().get(KEY_USER_VALID_AFTER + userId);
                if (StringUtils.hasText(val)) {
                    cutoffMs = Long.parseLong(val);
                    localUserCutoffMs.put(userId, cutoffMs);
                }
            } catch (Exception e) {
                log.warn("[Security] Redis 读取用户令牌水位线异常: {}", e.getMessage());
            }
        }
        return cutoffMs != null && issuedAtMs <= cutoffMs;
    }

    private boolean isRedisActive() {
        return redisRevocationEnabled && stringRedisTemplate != null;
    }

    private void cleanupExpiredJtis(long now) {
        if (localRevokedJtis.size() > 500) {
            localRevokedJtis.entrySet().removeIf(entry -> entry.getValue() <= now);
        }
    }
}
