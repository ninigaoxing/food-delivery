package com.campus.eats.ai;

/** AI 助手入参；sessionId 用于多轮会话记忆，为空则按单轮处理。 */
public record AiChatRequest(String message, String sessionId) {
}
