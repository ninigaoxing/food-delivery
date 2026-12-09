package com.campus.eats.ai;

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

/** AI 助手端到端：无 API Key 时走规则助手，但工具查的是真实 H2 数据。 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "ai.api-key=")
@ActiveProfiles("test")
class AiChatIntegrationTest {

    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @LocalServerPort
    private int port;

    @Test
    void recommendationUsesRealDishData() throws Exception {
        HttpResponse<String> response = post("{\"message\":\"想喝奶茶，帮我推荐\"}");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(codeOf(response.body())).isZero();
        assertThat((String) JsonPath.read(response.body(), "$.data.reply")).contains("珍珠奶茶");
        assertThat((String) JsonPath.read(response.body(), "$.data.source")).isEqualTo("rule");
    }

    @Test
    void orderStatusUsesRealOrderData() throws Exception {
        HttpResponse<String> response = post("{\"message\":\"帮我查订单 CE202610130001 到哪了\"}");

        assertThat(codeOf(response.body())).isZero();
        assertThat((String) JsonPath.read(response.body(), "$.data.reply")).contains("配送中");
        assertThat((String) JsonPath.read(response.body(), "$.data.source")).isEqualTo("rule");
    }

    @Test
    void blankMessageReturnsParamInvalid() throws Exception {
        HttpResponse<String> response = post("{\"message\":\"  \"}");

        assertThat(codeOf(response.body())).isEqualTo(10001);
    }

    private HttpResponse<String> post(String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/ai/chat"))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private int codeOf(String body) {
        return ((Number) JsonPath.read(body, "$.code")).intValue();
    }
}
