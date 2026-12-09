package com.campus.eats.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 签发与解析（规范 §三.8，openspec tasks 4.2）。
 *
 * <p>算法由密钥长度决定（jjwt 默认取最强 HMAC）：密钥来自 {@code security.jwt.secret}，
 * 生产必须用环境变量 {@code SECURITY_JWT_SECRET} 提供且长度 ≥ 32 字节，否则启动失败；
 * 本地/测试关闭鉴权时用随机临时密钥兜底。
 * Token 的 {@code sub} 存用户 id，{@code role} 存角色，过期时间由
 * {@code security.jwt.expire-seconds} 控制。</p>
 */
@Component
public class JwtUtils {

    private final SecretKey key;
    private final long expireSeconds;

    public JwtUtils(@Value("${security.jwt.secret:}") String secret,
                    @Value("${security.jwt.expire-seconds:7200}") long expireSeconds,
                    @Value("${security.enabled:true}") boolean securityEnabled) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            if (securityEnabled) {
                throw new IllegalStateException(
                        "security.jwt.secret 必须通过环境变量 SECURITY_JWT_SECRET 提供，且至少 32 字节");
            }
            // 本地/测试关闭鉴权时用随机密钥兜底：没有可被伪造的固定默认值，重启后 token 自然失效。
            bytes = (UUID.randomUUID().toString().replace("-", "")
                    + UUID.randomUUID().toString().replace("-", "")).getBytes(StandardCharsets.UTF_8);
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.expireSeconds = expireSeconds;
    }

    /** 默认有效期（秒），登录接口据此返回 {@code expiresIn}。 */
    public long expireSeconds() {
        return expireSeconds;
    }

    public String issue(long userId, String role) {
        return issue(userId, role, expireSeconds);
    }

    /**
     * 按指定有效期签发；{@code ttlSeconds} 为负数时可生成一个已过期的 Token，仅供测试使用。
     */
    public String issue(long userId, String role, long ttlSeconds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(Long.toString(userId))
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key)
                .compact();
    }

    /**
     * 校验签名并解析出用户身份。
     *
     * @throws io.jsonwebtoken.ExpiredJwtException Token 已过期
     * @throws io.jsonwebtoken.JwtException        签名错误、格式错误等
     */
    public UserClaims parse(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        String role = claims.get("role", String.class);
        return new UserClaims(Long.parseLong(claims.getSubject()), role == null ? "user" : role,
                claims.getExpiration().toInstant());
    }

    /** 解析结果：业务层只依赖用户 id、角色与过期时间（登出黑名单需要）。 */
    public record UserClaims(long userId, String role, Instant expiresAt) {
    }
}
