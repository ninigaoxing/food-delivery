package com.campus.eats.auth;

import com.campus.eats.auth.dto.LoginRequest;
import com.campus.eats.auth.dto.LoginResponse;
import com.campus.eats.auth.dto.TokenResponse;
import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.UserAccount;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.UserAccountRepository;
import com.campus.eats.security.JwtUtils;
import com.campus.eats.security.TokenBlacklist;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 登录、登出与 Token 刷新（契约 §2.0）。 */
@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final TokenBlacklist tokenBlacklist;
    private final boolean securityEnabled;

    public AuthService(UserAccountRepository userAccountRepository, PasswordEncoder passwordEncoder,
                       JwtUtils jwtUtils, TokenBlacklist tokenBlacklist,
                       @Value("${security.enabled:true}") boolean securityEnabled) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.tokenBlacklist = tokenBlacklist;
        this.securityEnabled = securityEnabled;
    }

    /**
     * 账号密码登录。
     *
     * <p>失败统一返回 {@code 20001} +「账号或密码错误」，不区分账号不存在与密码错误，
     * 避免攻击者用错误文案枚举账号。参数为空则提前返回 {@code 10001}。</p>
     */
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        String username = request == null || request.username() == null ? "" : request.username().trim();
        String password = request == null || request.password() == null ? "" : request.password();
        if (username.isEmpty() || password.isEmpty()) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "用户名和密码不能为空");
        }

        UserAccount user = userAccountRepository.findByUsername(username).orElse(null);
        if (user == null || user.getPasswordHash() == null
                || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw BizException.of(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }

        String accessToken = jwtUtils.issue(user.getId(), "user");
        LoginResponse.UserInfo userInfo = new LoginResponse.UserInfo(user.getId(), user.getUsername(),
                user.getNickname(), user.getAvatarUrl(), user.getPhone(), true);
        return new LoginResponse(accessToken, "Bearer", jwtUtils.expireSeconds(), userInfo);
    }

    /**
     * 登出：把当前 Token 记入黑名单，直到它自然过期。
     *
     * <p>{@code security.enabled=false} 时允许匿名调用并直接成功（与契约一致）；
     * 开启时 Token 已由过滤器校验，这里再解析一次只为拿到过期时间。</p>
     */
    public void logout(String token) {
        if (!securityEnabled || token == null || token.isBlank()) {
            return;
        }
        JwtUtils.UserClaims claims = parse(token);
        tokenBlacklist.revoke(token, claims.expiresAt());
    }

    /**
     * 用当前 Access Token 换新 Token，不需要密码。
     *
     * <p>旧 Token 不加入黑名单：契约要求新旧 Token 在原有效期内可共存。</p>
     */
    public TokenResponse refresh(String token) {
        JwtUtils.UserClaims claims = parse(token);
        if (tokenBlacklist.isRevoked(token)) {
            throw BizException.of(ErrorCode.UNAUTHORIZED, "登录已失效，请重新登录");
        }
        String accessToken = jwtUtils.issue(claims.userId(), claims.role());
        return new TokenResponse(accessToken, "Bearer", jwtUtils.expireSeconds());
    }

    /** 统一把 JWT 异常翻译成业务错误码，避免落到 50000 兜底。 */
    private JwtUtils.UserClaims parse(String token) {
        if (token == null || token.isBlank()) {
            throw BizException.of(ErrorCode.UNAUTHORIZED, "缺少登录令牌");
        }
        try {
            return jwtUtils.parse(token);
        } catch (ExpiredJwtException ex) {
            throw BizException.of(ErrorCode.TOKEN_EXPIRED, "登录令牌已过期");
        } catch (JwtException | IllegalArgumentException ex) {
            throw BizException.of(ErrorCode.UNAUTHORIZED, "登录令牌无效");
        }
    }
}
