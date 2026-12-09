package com.campus.eats.auth.dto;

/**
 * 登录成功返回（契约 §2.0）。
 *
 * @param accessToken JWT，前端放入 {@code Authorization: Bearer <token>}
 * @param tokenType   固定 Bearer
 * @param expiresIn   有效期（秒）
 * @param user        当前用户信息，字段与 {@code /api/users/me} 的 UserProfile 一致
 */
public record LoginResponse(String accessToken, String tokenType, long expiresIn, UserInfo user) {

    public record UserInfo(Long id, String username, String nickname, String avatarUrl, String phone,
                           boolean loggedIn) {
    }
}
