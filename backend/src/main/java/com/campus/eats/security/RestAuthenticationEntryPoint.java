package com.campus.eats.security;

import com.campus.eats.constant.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

/**
 * 未携带 Token（或 Token 未写入上下文）访问受保护接口时：HTTP 401 + {@code 20001}。
 *
 * <p>默认的 {@code Http403ForbiddenEntryPoint} 会返回 403，前端无法区分「未登录」与「无权限」，
 * 因此这里显式改成契约约定的认证错误码。</p>
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final JsonMapper jsonMapper;

    public RestAuthenticationEntryPoint(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        SecurityErrorWriter.unauthorized(response, jsonMapper, ErrorCode.UNAUTHORIZED);
    }
}
