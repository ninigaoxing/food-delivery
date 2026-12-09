package com.campus.eats.security;

import com.campus.eats.constant.ErrorCode;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * 解析 {@code Authorization: Bearer <token>} 并写入 SecurityContext（规范 §三.8）。
 *
 * <p>过期与非法分开返回：过期 → {@code 20002 TOKEN_EXPIRED}，签名/格式错误 → {@code 20001 UNAUTHORIZED}。
 * 两者都直接结束请求，不进入 Controller，避免业务层拿到空身份。</p>
 *
 * <p>{@code security.enabled=false} 或登录接口本身不做解析，保证旧 Token 不会挡住重新登录与本地联调。</p>
 *
 * <p>不在类上加 {@code @Component}：Spring Boot 会把 Filter Bean 再注册到 Servlet 容器，
 * 导致过滤器在安全链之外重复执行；这里由 {@code SecurityConfig} 手动构造，只挂在安全链上。</p>
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final JsonMapper jsonMapper;
    private final TokenBlacklist tokenBlacklist;
    private final boolean securityEnabled;

    public JwtAuthenticationFilter(JwtUtils jwtUtils, JsonMapper jsonMapper,
                                   TokenBlacklist tokenBlacklist, boolean securityEnabled) {
        this.jwtUtils = jwtUtils;
        this.jsonMapper = jsonMapper;
        this.tokenBlacklist = tokenBlacklist;
        this.securityEnabled = securityEnabled;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !securityEnabled || "/api/auth/login".equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            JwtUtils.UserClaims claims = jwtUtils.parse(token);
            if (tokenBlacklist.isRevoked(token)) {
                SecurityContextHolder.clearContext();
                SecurityErrorWriter.unauthorized(response, jsonMapper, ErrorCode.UNAUTHORIZED);
                return;
            }
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    claims.userId(), null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + claims.role().toUpperCase(Locale.ROOT))));
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (ExpiredJwtException ex) {
            SecurityContextHolder.clearContext();
            SecurityErrorWriter.unauthorized(response, jsonMapper, ErrorCode.TOKEN_EXPIRED);
            return;
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            SecurityErrorWriter.unauthorized(response, jsonMapper, ErrorCode.UNAUTHORIZED);
            return;
        }
        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return null;
        }
        String token = header.substring("Bearer ".length()).trim();
        return token.isEmpty() ? null : token;
    }
}
