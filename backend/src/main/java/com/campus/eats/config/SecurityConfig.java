package com.campus.eats.config;

import com.campus.eats.security.JwtAuthenticationFilter;
import com.campus.eats.security.JwtUtils;
import com.campus.eats.security.RestAuthenticationEntryPoint;
import com.campus.eats.security.TokenBlacklist;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

/**
 * 安全配置（规范 §三.8 / 契约 §1）。
 *
 * <p>{@code security.enabled=false} 时放行 {@code /api/**}，配合 {@code bootstrap-user-id}
 * 让前端在登录接入前完成联调；生产环境必须为 true。</p>
 *
 * <p>开启时：只有 {@code /api/auth/login} 与健康检查公开，其余 {@code /api/**} 必须携带有效 JWT；
 * 未登录由 {@link RestAuthenticationEntryPoint} 返回 HTTP 401 + 20001，
 * Token 过期由 {@link JwtAuthenticationFilter} 返回 HTTP 401 + 20002。</p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final boolean securityEnabled;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;

    public SecurityConfig(@Value("${security.enabled:true}") boolean securityEnabled,
                          RestAuthenticationEntryPoint restAuthenticationEntryPoint) {
        this.securityEnabled = securityEnabled;
        this.restAuthenticationEntryPoint = restAuthenticationEntryPoint;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtUtils jwtUtils,
                                                   JsonMapper jsonMapper,
                                                   TokenBlacklist tokenBlacklist) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers.frameOptions(frame -> frame.disable()));
        if (securityEnabled) {
            http.authorizeHttpRequests(registry -> registry
                            .requestMatchers("/actuator/health", "/h2-console/**", "/api/auth/login").permitAll()
                            .requestMatchers("/api/**").authenticated()
                            .anyRequest().permitAll())
                    .exceptionHandling(exceptions ->
                            exceptions.authenticationEntryPoint(restAuthenticationEntryPoint))
                    .addFilterBefore(new JwtAuthenticationFilter(jwtUtils, jsonMapper, tokenBlacklist, securityEnabled),
                            UsernamePasswordAuthenticationFilter.class);
        } else {
            http.authorizeHttpRequests(registry -> registry.anyRequest().permitAll());
        }
        return http.build();
    }

    /** 密码编码器：登录校验与后续注册/改密统一使用 BCrypt。 */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** 开发期跨域：允许 Vite 开发服务器直连后端。 */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // 本地开发端口不固定（5173/5174/5175 等），按本机 origin 通配，避免 E2E 被 CORS 403
        configuration.setAllowedOriginPatterns(List.of("http://localhost:[*]", "http://127.0.0.1:[*]"));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
