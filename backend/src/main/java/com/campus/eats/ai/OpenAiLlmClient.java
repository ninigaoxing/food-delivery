package com.campus.eats.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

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
        LlmUsage usage = parseUsage(root.get("usage"));
        return new LlmReply(content == null ? "" : content, toolCalls, usage);
    }

    @Override
    @SuppressWarnings("unchecked")
    public LlmReply stream(List<LlmMessage> messages, List<Map<String, Object>> tools,
                           Consumer<String> onToken) {
        if (!available()) {
            throw new IllegalStateException("AI_API_KEY 未配置");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("temperature", 0.2);
        body.put("stream", true);
        body.put("stream_options", Map.of("include_usage", true));
        body.put("messages", messages.stream().map(this::toMessageMap).toList());
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
            body.put("tool_choice", "auto");
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/chat/completions"))
                .timeout(Duration.ofSeconds(120))
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .header(HttpHeaders.ACCEPT, MediaType.TEXT_EVENT_STREAM_VALUE)
                .POST(HttpRequest.BodyPublishers.ofString(
                        jsonMapper.writeValueAsString(body), StandardCharsets.UTF_8))
                .build();
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        HttpResponse<Stream<String>> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofLines());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("LLM 流式请求被中断", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("LLM 流式请求失败", ex);
        }
        if (response.statusCode() != 200) {
            String error = String.join("\n", response.body().toList());
            throw new IllegalStateException("LLM 流式响应状态 " + response.statusCode() + ": " + error);
        }

        StringBuilder content = new StringBuilder();
        LlmUsage usage = LlmUsage.empty();
        Map<Integer, ToolCallBuilder> builders = new TreeMap<>();
        try (Stream<String> lines = response.body()) {
            Iterator<String> iterator = lines.iterator();
            while (iterator.hasNext()) {
                String line = iterator.next().trim();
                if (!line.startsWith("data:")) {
                    continue;
                }
                String data = line.substring("data:".length()).trim();
                if (data.isEmpty()) {
                    continue;
                }
                if ("[DONE]".equals(data)) {
                    break;
                }
                Map<String, Object> chunk;
                try {
                    chunk = jsonMapper.readValue(data, Map.class);
                } catch (Exception ex) {
                    continue;
                }
                List<Map<String, Object>> choices = (List<Map<String, Object>>) chunk.get("choices");
                usage = usage.plus(parseUsage(chunk.get("usage")));
                if (choices == null || choices.isEmpty()) {
                    continue;
                }
                Map<String, Object> delta = (Map<String, Object>) choices.get(0).get("delta");
                if (delta == null) {
                    continue;
                }
                Object contentDelta = delta.get("content");
                if (contentDelta instanceof String text && !text.isEmpty()) {
                    content.append(text);
                    onToken.accept(text);
                }
                Object rawCalls = delta.get("tool_calls");
                if (rawCalls instanceof List<?> callList) {
                    for (Object raw : callList) {
                        if (!(raw instanceof Map<?, ?> call)) {
                            continue;
                        }
                        int index = call.get("index") instanceof Number number ? number.intValue() : 0;
                        ToolCallBuilder builder = builders.computeIfAbsent(index, i -> {
                            ToolCallBuilder created = new ToolCallBuilder();
                            created.index = i;
                            return created;
                        });
                        if (call.get("id") != null) {
                            builder.id = String.valueOf(call.get("id"));
                        }
                        if (call.get("function") instanceof Map<?, ?> function) {
                            if (function.get("name") != null) {
                                builder.name = String.valueOf(function.get("name"));
                            }
                            if (function.get("arguments") != null) {
                                builder.arguments.append(function.get("arguments"));
                            }
                        }
                    }
                }
            }
        }

        List<LlmToolCall> toolCalls = builders.values().stream()
                .filter(builder -> builder.name != null && !builder.name.isBlank())
                .map(builder -> new LlmToolCall(
                        builder.id == null || builder.id.isBlank() ? "call_" + builder.index : builder.id,
                        builder.name,
                        builder.arguments.toString()))
                .toList();
        return new LlmReply(content.toString(), toolCalls, usage);
    }

    private LlmUsage parseUsage(Object raw) {
        if (!(raw instanceof Map<?, ?> usage)) {
            return LlmUsage.empty();
        }
        long prompt = number(usage.get("prompt_tokens"));
        long completion = number(usage.get("completion_tokens"));
        long total = number(usage.get("total_tokens"));
        return new LlmUsage(prompt, completion, total > 0 ? total : prompt + completion);
    }

    private long number(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private Map<String, Object> toMessageMap(LlmMessage message) {        Map<String, Object> map = new LinkedHashMap<>();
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

    /** 流式 tool_calls 分片累加器。 */
    private static final class ToolCallBuilder {
        private int index;
        private String id;
        private String name;
        private final StringBuilder arguments = new StringBuilder();
    }
}
