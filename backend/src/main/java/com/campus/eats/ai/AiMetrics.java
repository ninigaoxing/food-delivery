package com.campus.eats.ai;

import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.LongAdder;

/**
 * AI 请求轻量观测：请求数、失败数、平均延迟、P95（最近 500 次样本）。
 *
 * <p>单机内存实现，重启归零；生产应接 Micrometer/Prometheus。</p>
 */
@Component
public class AiMetrics {

    private static final int MAX_SAMPLES = 500;

    private final LongAdder requests = new LongAdder();
    private final LongAdder failures = new LongAdder();
    private final LongAdder totalLatencyMs = new LongAdder();
    private final LongAdder promptTokens = new LongAdder();
    private final LongAdder completionTokens = new LongAdder();
    private final LongAdder totalTokens = new LongAdder();
    private final Deque<Long> samples = new ArrayDeque<>();

    public void record(long latencyMs, boolean success) {
        record(latencyMs, success, LlmUsage.empty());
    }

    public void record(long latencyMs, boolean success, LlmUsage usage) {
        requests.increment();
        if (!success) {
            failures.increment();
        }
        totalLatencyMs.add(Math.max(0, latencyMs));
        if (usage != null) {
            promptTokens.add(usage.promptTokens());
            completionTokens.add(usage.completionTokens());
            totalTokens.add(usage.totalTokens());
        }
        synchronized (samples) {
            samples.addLast(Math.max(0, latencyMs));
            while (samples.size() > MAX_SAMPLES) {
                samples.removeFirst();
            }
        }
    }

    public Map<String, Object> snapshot() {
        long total = requests.sum();
        long failed = failures.sum();
        long latencySum = totalLatencyMs.sum();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("requests", total);
        result.put("failures", failed);
        result.put("successRate", total == 0 ? 0.0 : Math.round((total - failed) * 10000.0 / total) / 100.0);
        result.put("avgLatencyMs", total == 0 ? 0 : latencySum / total);
        result.put("p95LatencyMs", p95());
        result.put("promptTokens", promptTokens.sum());
        result.put("completionTokens", completionTokens.sum());
        result.put("totalTokens", totalTokens.sum());
        return result;
    }

    private long p95() {
        List<Long> copy;
        synchronized (samples) {
            if (samples.isEmpty()) {
                return 0;
            }
            copy = new ArrayList<>(samples);
        }
        copy.sort(Long::compareTo);
        int index = Math.min(copy.size() - 1, (int) Math.ceil(copy.size() * 0.95) - 1);
        return copy.get(Math.max(0, index));
    }
}
