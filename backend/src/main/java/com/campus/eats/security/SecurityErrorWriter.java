package com.campus.eats.security;

import com.campus.eats.common.Result;
import com.campus.eats.constant.ErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 安全层错误响应：Security 过滤器/入口点不经过 {@code @RestControllerAdvice}，
 * 需要手写与 {@link Result} 一致的 JSON，前端拦截器才能按 {@code code} 分支处理。
 */
final class SecurityErrorWriter {

    private SecurityErrorWriter() {
    }

    static void unauthorized(HttpServletResponse response, JsonMapper jsonMapper, ErrorCode errorCode)
            throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json;charset=UTF-8");
        jsonMapper.writeValue(response.getOutputStream(), Result.fail(errorCode));
    }
}
