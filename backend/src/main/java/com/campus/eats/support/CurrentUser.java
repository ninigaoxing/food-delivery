package com.campus.eats.support;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 当前登录用户。
 *
 * <p>登录能力接入前（规范 §三.8）：由 {@code security.bootstrap-user-id} 提供固定用户，
 * 与前端 {@code VITE_AUTH_ENABLED=false} 的阶段一致。</p>
 */
@Component
public class CurrentUser {

    private final long id;

    public CurrentUser(@Value("${security.bootstrap-user-id:1}") long id) {
        this.id = id;
    }

    public long id() {
        return id;
    }
}
