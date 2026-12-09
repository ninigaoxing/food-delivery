package com.campus.eats.support;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.exception.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 当前登录用户。
 *
 * <p>优先从 SecurityContext 读取 {@link com.campus.eats.security.JwtAuthenticationFilter}
 * 解析出的用户 id；只有 {@code security.enabled=false}（登录接入前的联调阶段）时，
 * 才退回 {@code security.bootstrap-user-id} 固定用户。</p>
 */
@Component
public class CurrentUser {

    private final boolean securityEnabled;
    private final long bootstrapUserId;

    public CurrentUser(@Value("${security.enabled:true}") boolean securityEnabled,
                       @Value("${security.bootstrap-user-id:1}") long bootstrapUserId) {
        this.securityEnabled = securityEnabled;
        this.bootstrapUserId = bootstrapUserId;
    }

    public long id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof Long userId) {
            return userId;
        }
        if (!securityEnabled) {
            return bootstrapUserId;
        }
        throw BizException.of(ErrorCode.UNAUTHORIZED);
    }
}
