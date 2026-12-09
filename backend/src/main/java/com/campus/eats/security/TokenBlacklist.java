package com.campus.eats.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登出 Token 黑名单（openspec tasks 4.6）。
 *
 * <p>JWT 本身无状态，登出必须由服务端记住「这个 Token 已作废」。这里用内存
 * {@link ConcurrentHashMap} 保存 Token → 自然过期时间，过期后自动清理：
 * 单机、零依赖，适合课程项目；多实例部署时应替换为 Redis 等共享存储。</p>
 */
@Component
public class TokenBlacklist {

    private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    /** 登出时登记；保留到 Token 自身过期即可，之后签名校验也会拒绝。 */
    public void revoke(String token, Instant expiresAt) {
        purgeExpired();
        revokedTokens.put(token, expiresAt);
    }

    public boolean isRevoked(String token) {
        Instant expiresAt = revokedTokens.get(token);
        if (expiresAt == null) {
            return false;
        }
        if (!expiresAt.isAfter(Instant.now())) {
            revokedTokens.remove(token);
            return false;
        }
        return true;
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        revokedTokens.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
    }
}
