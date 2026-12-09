package com.campus.eats.ai;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.exception.BizException;
import com.campus.eats.support.CurrentUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AI 接口简单限流：每个用户 60 秒内最多 N 次（默认 20）。
 *
 * <p>单机内存实现，够课程项目/单实例使用；多实例需换 Redis 原子计数。</p>
 */
@Component
public class AiRateLimiter {

    private static final long WINDOW_MS = 60_000L;

    private final int limitPerMinute;
    private final CurrentUser currentUser;
    private final Map<Long, Deque<Long>> windows = new ConcurrentHashMap<>();

    public AiRateLimiter(@Value("${ai.rate-limit-per-minute:20}") int limitPerMinute,
                         CurrentUser currentUser) {
        this.limitPerMinute = limitPerMinute;
        this.currentUser = currentUser;
    }

    /** 超过限制抛业务异常；limit <= 0 表示关闭限流（测试可关）。 */
    public void check() {
        if (limitPerMinute <= 0) {
            return;
        }
        long userId = currentUser.id();
        long now = System.currentTimeMillis();
        Deque<Long> window = windows.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (window) {
            while (!window.isEmpty() && now - window.peekFirst() >= WINDOW_MS) {
                window.pollFirst();
            }
            if (window.size() >= limitPerMinute) {
                throw BizException.of(ErrorCode.SYSTEM_ERROR, "AI 请求过于频繁，请稍后再试");
            }
            window.addLast(now);
        }
    }
}
