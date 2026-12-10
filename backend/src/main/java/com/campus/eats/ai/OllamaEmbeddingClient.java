package com.campus.eats.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 本机 Ollama embedding 客户端（默认 bge-m3，1024 维）。
 *
 * <p>不需要外部 API Key；Ollama 未启动时返回 null，调用方回退关键词检索。</p>
 */
@Component
public class OllamaEmbeddingClient implements EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaEmbeddingClient.class);

    private final boolean enabled;
    private final String baseUrl;
    private final String model;
    private final int timeoutMs;
    private final JsonMapper jsonMapper;
    private final HttpClient httpClient;
    private final AtomicBoolean warned = new AtomicBoolean(false);

    public OllamaEmbeddingClient(@Value("${ai.embedding.enabled:true}") boolean enabled,
                                 @Value("${ai.embedding.base-url:http://127.0.0.1:11434}") String baseUrl,
                                 @Value("${ai.embedding.model:bge-m3}") String model,
                                 @Value("${ai.embedding.timeout-ms:5000}") int timeoutMs,
                                 JsonMapper jsonMapper) {
        this.enabled = enabled;
        this.baseUrl = baseUrl;
        this.model = model;
        this.timeoutMs = timeoutMs;
        this.jsonMapper = jsonMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.min(timeoutMs, 3000)))
                .build();
    }

    @Override
    @SuppressWarnings("unchecked")
    public float[] embed(String text) {
        if (!enabled || text == null || text.isBlank()) {
            return null;
        }
        float[][] vectors = request(List.of(text));
        return vectors == null || vectors.length == 0 ? null : vectors[0];
    }

    @Override
    public float[][] embedBatch(List<String> texts) {
        if (!enabled || texts == null || texts.isEmpty()) {
            return null;
        }
        return request(texts);
    }

    @SuppressWarnings("unchecked")
    private float[][] request(List<String> texts) {
        try {
            String body = jsonMapper.writeValueAsString(Map.of("model", model, "input", texts));
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/embed"))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                warnOnce("Ollama embedding 返回 HTTP " + response.statusCode());
                return null;
            }
            Map<String, Object> root = jsonMapper.readValue(response.body(), Map.class);
            List<List<Number>> embeddings = (List<List<Number>>) root.get("embeddings");
            if (embeddings == null || embeddings.size() != texts.size()) {
                warnOnce("Ollama embedding 返回数量不匹配");
                return null;
            }
            float[][] vectors = new float[embeddings.size()][];
            for (int i = 0; i < embeddings.size(); i++) {
                List<Number> values = embeddings.get(i);
                float[] vector = new float[values.size()];
                for (int j = 0; j < values.size(); j++) {
                    vector[j] = values.get(j).floatValue();
                }
                vectors[i] = vector;
            }
            return vectors;
        } catch (Exception ex) {
            warnOnce("Ollama embedding 不可用：" + ex.getClass().getSimpleName());
            return null;
        }
    }

    private void warnOnce(String message) {
        if (warned.compareAndSet(false, true)) {
            log.warn("{}，知识库将回退关键词检索", message);
        }
    }
}
