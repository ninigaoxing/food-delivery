package com.campus.eats.ai;

import java.util.List;

/**
 * 发给 LLM 的一条消息。
 *
 * @param role       system / user / assistant / tool
 * @param content    文本内容
 * @param toolCalls  assistant 消息里请求执行的工具
 * @param toolCallId tool 消息对应哪次工具调用
 */
public record LlmMessage(String role, String content, List<LlmToolCall> toolCalls, String toolCallId) {

    public static LlmMessage system(String content) {
        return new LlmMessage("system", content, List.of(), null);
    }

    public static LlmMessage user(String content) {
        return new LlmMessage("user", content, List.of(), null);
    }

    public static LlmMessage assistant(String content, List<LlmToolCall> toolCalls) {
        return new LlmMessage("assistant", content, toolCalls, null);
    }

    public static LlmMessage tool(String toolCallId, String content) {
        return new LlmMessage("tool", content, List.of(), toolCallId);
    }
}
