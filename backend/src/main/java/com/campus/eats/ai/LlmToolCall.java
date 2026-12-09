package com.campus.eats.ai;

/** LLM 请求的工具调用（OpenAI tool_calls 的简化模型）。 */
public record LlmToolCall(String id, String name, String arguments) {
}
