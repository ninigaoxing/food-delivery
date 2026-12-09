package com.campus.eats.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容的 Chat Completions 客户端（DeepSeek / OpenAI 等）。
 *
 * <p>密钥只从环境变量 {@code AI_API_KEY} 读取，禁止写进代码或日志；未配置时
 * {@link #available()} 返回 false，业务侧走规则兜底，不影响本地演示。</p>
 */
@Component
public class OpenAiLlmClient implements LlmClient {

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final JsonMapper jsonMapper;

    public OpenAiLlmClient(@Value("${ai.api-key:}") String apiKey,
                           @Value("${ai.base-url:https://api.deepseek.com}") String baseUrl,
                           @Value("${ai.model:deepseek-chat}") String model,
                           JsonMapper jsonMapper) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.baseUrl = baseUrl == null ? "https://api.deepseek.com" : baseUrl.replaceAll("/+$", "");
        this.model = model;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public boolean available() {
        return !apiKey.isEmpty();
    }

    @Override
    @SuppressWarnings("unchecked")
    public LlmReply chat(List<LlmMessage> messages, List<Map<String, Object>> tools) {
        if (!available()) {
            throw new IllegalStateException("AI_API_KEY 未配置");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.2);
        body.put("messages", messages.stream().map(this::toMessageMap).toList());
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }

        String response = RestClient.create()
                .post()
                .uri(baseUrl + "/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonMapper.writeValueAsString(body))
                .retrieve()
                .body(String.class);
        if (response == null || response.isBlank()) {
            throw new IllegalStateException("LLM 返回为空");
        }

        Map<String, Object> root = jsonMapper.readValue(response, Map.class);
        List<Map<String, Object>> choices = (List<Map<String, Object>>) root.get("choices");
        if (choices == null || choices.isEmpty()) {
            throw new IllegalStateException("LLM 返回缺少 choices");
        }
        Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
        String content = message == null ? null : (String) message.get("content");
        List<LlmToolCall> toolCalls = parseToolCalls(message);
        return new LlmReply(content == null ? "" : content, toolCalls);
    }

    private Map<String, Object> toMessageMap(LlmMessage message) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("role", message.role());
        if (message.content() != null && !message.content().isEmpty()) {
            map.put("content", message.content());
        }
        if (message.toolCallId() != null) {
            map.put("tool_call_id", message.toolCallId());
        }
        if (message.toolCalls() != null && !message.toolCalls().isEmpty()) {
            List<Map<String, Object>> calls = new ArrayList<>();
            for (LlmToolCall call : message.toolCalls()) {
                calls.add(Map.of(
                        "id", call.id(),
                        "type", "function",
                        "function", Map.of("name", call.name(), "arguments", call.arguments())));
            }
            map.put("tool_calls", calls);
        }
        return map;
    }

    @SuppressWarnings("unchecked")
    private List<LlmToolCall> parseToolCalls(Map<String, Object> message) {
        if (message == null) {
            return List.of();
        }
        List<Map<String, Object>> raw = (List<Map<String, Object>>) message.get("tool_calls");
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        List<LlmToolCall> calls = new ArrayList<>();
        for (Map<String, Object> item : raw) {
            Map<String, Object> function = (Map<String, Object>) item.get("function");
            if (function == null) {
                continue;
            }
            calls.add(new LlmToolCall(
                    String.valueOf(item.get("id")),
                    String.valueOf(function.get("name")),
                    String.valueOf(function.get("arguments"))));
        }
        return calls;
    }
}
