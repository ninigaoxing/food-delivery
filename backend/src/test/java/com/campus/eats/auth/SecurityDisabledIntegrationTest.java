package com.campus.eats.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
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
 * 验收项：{@code security.enabled=false} 时不带 Token 也能联调，业务侧使用 bootstrap-user-id。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SecurityDisabledIntegrationTest {

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @LocalServerPort
    private int port;

    @Test
    void anonymousOrderListUsesBootstrapUser() throws Exception {
        HttpResponse<String> response = get("/api/orders");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();
        assertThat(((Number) JsonPath.read(response.body(), "$.data.total")).intValue()).isEqualTo(3);
    }

    @Test
    void anonymousProfileReturnsBootstrapUserWithoutPasswordHash() throws Exception {
        HttpResponse<String> response = get("/api/users/me");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();
        assertThat((String) JsonPath.read(response.body(), "$.data.nickname")).isEqualTo("李同学");
        assertThat(response.body()).doesNotContain("passwordHash");
    }

    @Test
    void anonymousLogoutReturnsSuccess() throws Exception {
        HttpResponse<String> response = post("/api/auth/logout");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();
        assertThat((Boolean) JsonPath.read(response.body(), "$.data.success")).isTrue();
    }

    private HttpResponse<String> post(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private int codeOf(String body) {
        return ((Number) JsonPath.read(body, "$.code")).intValue();
    }
}
