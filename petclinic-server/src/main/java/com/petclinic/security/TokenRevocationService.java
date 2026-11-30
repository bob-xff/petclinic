package com.petclinic.security;

import java.util.Date;

/**
 * JWT 令牌吊销服务接口：支撑单令牌登出失效 (jti 黑名单) 与用户级全会话失效 (改密/禁用/强制下线)
 */
public interface TokenRevocationService {

    /**
     * 吊销单个令牌 (基于 jti 记录至令牌过期时间)
     */
    void revokeToken(String jti, Date expiration);

    /**
     * 判断指定 jti 是否已被吊销
     */
    boolean isTokenRevoked(String jti);

    /**
     * 吊销指定用户此前签发的所有令牌 (如修改密码、禁用账号、主动踢出全端)
     */
    void revokeAllUserTokens(Long userId);

    /**
     * 为用户分配单调递增的令牌签发毫秒时间戳，保证同毫秒内"先吊销后重登"的确定性边界
     */
    long allocateIssueTimestampMs(Long userId);

    /**
     * 判断指定用户在该签发时间戳产生的令牌是否已因全端注销/改密而失效
     */
    boolean isUserTokenInvalidated(Long userId, long issuedAtMs);
}
