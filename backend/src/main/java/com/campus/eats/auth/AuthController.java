package com.campus.eats.auth;

import com.campus.eats.auth.dto.LoginRequest;
import com.campus.eats.auth.dto.LoginResponse;
import com.campus.eats.auth.dto.TokenResponse;
import com.campus.eats.common.Result;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 认证接口（契约 §2.0）。 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** 登录：成功返回 JWT 与用户信息；失败返回统一 Result 错误码。 */
    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    /**
     * 登出：使当前 Token 失效。
     *
     * <p>开启鉴权时 Security 已要求 Bearer Token；关闭时允许匿名调用并直接返回成功。</p>
     */
    @PostMapping("/logout")
    public Result<Map<String, Boolean>> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.logout(bearerToken(authorization));
        return Result.ok(Map.of("success", true));
    }

    /** 刷新：用当前 Access Token 换新 Token，不需要重新输入密码。 */
    @PostMapping("/refresh")
    public Result<TokenResponse> refresh(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return Result.ok(authService.refresh(bearerToken(authorization)));
    }

    private String bearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        return token.isEmpty() ? null : token;
    }
}
