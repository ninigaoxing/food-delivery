package com.campus.eats.ai;

import java.util.List;

/**
 * AI 助手回复。
 *
 * @param reply   展示给用户的文本
 * @param source  llm / rule / mock
 * @param actions 本次调用过的工具名，便于前端展示“已查菜单/已加购”等提示
 * @param usage   provider 返回的 token 用量；规则兜底为 0
 */
public record AiChatResponse(String reply, String source, List<String> actions, LlmUsage usage) {

    public AiChatResponse(String reply, String source, List<String> actions) {
        this(reply, source, actions, LlmUsage.empty());
    }
}
