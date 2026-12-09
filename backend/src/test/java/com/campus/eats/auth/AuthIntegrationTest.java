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
 * 鉴权端到端测试：真实启动 Tomcat + H2，测 security.enabled=true 下的登录与 401 语义。
 *
 * <p>用 JDK HttpClient 而非 MockMvc：Spring Boot 4.1 把 MockMvc 自动配置拆到独立模块，
 * 本项目未引入该测试模块，走真实 HTTP 更贴近前端联调。</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "security.enabled=true")
@ActiveProfiles("test")
class AuthIntegrationTest {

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
    void loginReturnsTokenAndUserInfo() throws Exception {
        HttpResponse<String> response = post("/api/auth/login", LOGIN_BODY, null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();
        assertThat((String) JsonPath.read(response.body(), "$.data.accessToken")).isNotBlank();
        assertThat((String) JsonPath.read(response.body(), "$.data.tokenType")).isEqualTo("Bearer");
        assertThat(((Number) JsonPath.read(response.body(), "$.data.expiresIn")).longValue()).isPositive();
        assertThat(((Number) JsonPath.read(response.body(), "$.data.user.id")).longValue()).isEqualTo(1L);
        assertThat((String) JsonPath.read(response.body(), "$.data.user.nickname")).isEqualTo("李同学");
    }

    @Test
    void wrongPasswordReturnsUnauthorizedCodeWithGenericMessage() throws Exception {
        HttpResponse<String> response = post("/api/auth/login",
                "{\"username\":\"13800138000\",\"password\":\"wrong-password\"}", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isEqualTo(20001);
        assertThat((String) JsonPath.read(response.body(), "$.message")).isEqualTo("账号或密码错误");
    }

    @Test
    void missingPasswordReturnsParamInvalid() throws Exception {
        HttpResponse<String> response = post("/api/auth/login",
                "{\"username\":\"13800138000\"}", null);

        assertThat(codeOf(response.body())).isEqualTo(10001);
    }

    @Test
    void requestWithoutTokenReturns401AndUnauthorized() throws Exception {
        HttpResponse<String> response = get("/api/orders", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(codeOf(response.body())).isEqualTo(20001);
    }

    @Test
    void requestWithValidTokenReturns200AndNoPasswordHash() throws Exception {
        String token = loginToken();

        HttpResponse<String> response = get("/api/orders", token);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();

        HttpResponse<String> profile = get("/api/users/me", token);
        assertThat(profile.statusCode()).isEqualTo(200);
        assertThat(codeOf(profile.body())).isZero();
        assertThat((String) JsonPath.read(profile.body(), "$.data.nickname")).isEqualTo("李同学");
        // BCrypt 摘要绝不能出现在任何响应里
        assertThat(profile.body()).doesNotContain("passwordHash");
    }

    @Test
    void expiredTokenReturns401AndTokenExpired() throws Exception {
        String expired = jwtUtils.issue(1L, "user", -60);

        HttpResponse<String> response = get("/api/orders", expired);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(codeOf(response.body())).isEqualTo(20002);
    }

    @Test
    void malformedTokenReturns401AndUnauthorized() throws Exception {
        HttpResponse<String> response = get("/api/orders", "not-a-jwt");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(codeOf(response.body())).isEqualTo(20001);
    }

    @Test
    void tokenIdentityDrivesCurrentUser() throws Exception {
        // 用户 999 不存在，但订单列表按 token 中的 userId 查询，结果应为空而不是 bootstrap 用户的 3 条
        String token = jwtUtils.issue(999L, "user");

        HttpResponse<String> response = get("/api/orders", token);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(((Number) JsonPath.read(response.body(), "$.data.total")).intValue()).isZero();
    }

    private String loginToken() throws Exception {
        HttpResponse<String> response = post("/api/auth/login", LOGIN_BODY, null);
        assertThat(codeOf(response.body())).isZero();
        return JsonPath.read(response.body(), "$.data.accessToken");
    }

    private HttpResponse<String> get(String path, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .GET();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> post(String path, String body, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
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
