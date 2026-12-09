package com.campus.eats.auth.dto;

/** 登录入参（契约 §2.0 POST /api/auth/login）。 */
public record LoginRequest(String username, String password) {
}
