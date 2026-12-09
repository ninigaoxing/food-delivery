package com.campus.eats.ai;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 多轮会话短期记忆：按 sessionId 保存最近若干轮 user/assistant 消息。
 *
 * <p>单机内存 + 30 分钟 TTL，够课程项目/单实例；多实例或长期会话应换 Redis。
 * 只保存最终文本，不保存工具调用的中间过程，避免上下文无限膨胀。</p>
 */
@Component
public class AiSessionStore {

    private static final int MAX_MESSAGES = 12;
    private static final long TTL_MS = 30 * 60 * 1000L;
    private static final int MAX_SESSION_ID_LENGTH = 64;

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    /** 取历史消息（system 之外），没有则返回空列表。 */
    public List<LlmMessage> history(String sessionId) {
        if (!valid(sessionId)) {
            return List.of();
        }
        Session session = sessions.get(sessionId);
        if (session == null) {
            return List.of();
        }
        if (expired(session)) {
            sessions.remove(sessionId, session);
            return List.of();
        }
        synchronized (session.messages) {
            return new ArrayList<>(session.messages);
        }
    }

    /** 追加一轮对话；超过上限时丢弃最早的消息。 */
    public void appendTurn(String sessionId, String userMessage, String assistantMessage) {
        if (!valid(sessionId)) {
            return;
        }
        purgeExpired();
        Session session = sessions.computeIfAbsent(sessionId, id -> new Session());
        synchronized (session.messages) {
            if (userMessage != null && !userMessage.isBlank()) {
                session.messages.addLast(LlmMessage.user(userMessage));
            }
            if (assistantMessage != null && !assistantMessage.isBlank()) {
                session.messages.addLast(LlmMessage.assistant(assistantMessage, List.of()));
            }
            while (session.messages.size() > MAX_MESSAGES) {
                session.messages.removeFirst();
            }
            session.updatedAt = System.currentTimeMillis();
        }
    }

    private boolean valid(String sessionId) {
        return sessionId != null && !sessionId.isBlank()
                && sessionId.length() <= MAX_SESSION_ID_LENGTH;
    }

    private boolean expired(Session session) {
        return System.currentTimeMillis() - session.updatedAt > TTL_MS;
    }

    private void purgeExpired() {
        sessions.entrySet().removeIf(entry -> expired(entry.getValue()));
    }

    private static final class Session {
        private final Deque<LlmMessage> messages = new ArrayDeque<>();
        private volatile long updatedAt = System.currentTimeMillis();
    }
}
