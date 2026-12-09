package com.campus.eats.ai;

import java.util.List;

/** LLM 的一轮回复：要么是最终文本，要么是待执行的工具调用。 */
public record LlmReply(String content, List<LlmToolCall> toolCalls, LlmUsage usage) {

    public LlmReply(String content, List<LlmToolCall> toolCalls) {
        this(content, toolCalls, LlmUsage.empty());
    }
}
