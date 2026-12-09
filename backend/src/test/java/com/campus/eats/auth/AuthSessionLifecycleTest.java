package com.campus.eats.auth;

import com.campus.eats.security.JwtUtils;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 登出 / 刷新 Token 的端到端测试（security.enabled=true）。
 *
 * <p>登出后旧 Token 必须被拒绝；刷新签发的新 Token 与旧 Token 在原有效期内可共存。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "security.enabled=true")
@ActiveProfiles("test")
class AuthSessionLifecycleTest {

    private static final String LOGIN_BODY =
            "{\"username\":\"13800138000\",\"password\":\"123456\"}";

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @LocalServerPort
    private int port;

    @Autowired
    private JwtUtils jwtUtils;

    @Test
    void logoutRevokesToken() throws Exception {
        String token = loginToken();
        assertThat(get("/api/orders", token).statusCode()).isEqualTo(200);

        HttpResponse<String> logout = post("/api/auth/logout", null, token);
        assertThat(logout.statusCode()).isEqualTo(200);
        assertThat(codeOf(logout.body())).isZero();
        assertThat((Boolean) JsonPath.read(logout.body(), "$.data.success")).isTrue();

        HttpResponse<String> afterLogout = get("/api/orders", token);
        assertThat(afterLogout.statusCode()).isEqualTo(401);
        assertThat(codeOf(afterLogout.body())).isEqualTo(20001);
    }

    @Test
    void logoutWithoutTokenReturns401() throws Exception {
        HttpResponse<String> response = post("/api/auth/logout", null, null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(codeOf(response.body())).isEqualTo(20001);
    }

    @Test
    void refreshReturnsNewTokenAndKeepsOldTokenValid() throws Exception {
        String oldToken = loginToken();

        HttpResponse<String> refresh = post("/api/auth/refresh", null, oldToken);
        assertThat(refresh.statusCode()).isEqualTo(200);
        assertThat(codeOf(refresh.body())).isZero();
        String newToken = JsonPath.read(refresh.body(), "$.data.accessToken");
        assertThat(newToken).isNotBlank().isNotEqualTo(oldToken);
        assertThat(((Number) JsonPath.read(refresh.body(), "$.data.expiresIn")).longValue()).isPositive();

        // 契约要求：旧 Token 在自然过期前仍可用，新旧可共存
        assertThat(get("/api/orders", oldToken).statusCode()).isEqualTo(200);
        assertThat(get("/api/orders", newToken).statusCode()).isEqualTo(200);
    }

    @Test
    void revokedTokenCannotRefresh() throws Exception {
        String token = loginToken();
        assertThat(codeOf(post("/api/auth/logout", null, token).body())).isZero();

        HttpResponse<String> refresh = post("/api/auth/refresh", null, token);
        assertThat(refresh.statusCode()).isEqualTo(401);
        assertThat(codeOf(refresh.body())).isEqualTo(20001);
    }

    @Test
    void refreshWithoutTokenReturns401() throws Exception {
        HttpResponse<String> response = post("/api/auth/refresh", null, null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(codeOf(response.body())).isEqualTo(20001);
    }

    @Test
    void refreshWithMalformedTokenReturns401() throws Exception {
        HttpResponse<String> response = post("/api/auth/refresh", null, "not-a-jwt");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(codeOf(response.body())).isEqualTo(20001);
    }

    @Test
    void refreshWithExpiredTokenReturns401AndTokenExpired() throws Exception {
        String expired = jwtUtils.issue(1L, "user", -60);

        HttpResponse<String> response = post("/api/auth/refresh", null, expired);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(codeOf(response.body())).isEqualTo(20002);
    }

    private String loginToken() throws Exception {
        HttpResponse<String> response = post("/api/auth/login", LOGIN_BODY, null);
        assertThat(codeOf(response.body())).isZero();
        return JsonPath.read(response.body(), "$.data.accessToken");
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + token)
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> post(String path, String body, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json");
        if (body == null) {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        }
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private int codeOf(String body) {
        return ((Number) JsonPath.read(body, "$.code")).intValue();
    }
}
