package com.campus.eats.auth.dto;

/**
 * 刷新 Token 返回（契约 §2.0 POST /api/auth/refresh）。
 *
 * @param accessToken 新的 JWT
 * @param tokenType   固定 Bearer
 * @param expiresIn   新 Token 有效期（秒）
 */
public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
