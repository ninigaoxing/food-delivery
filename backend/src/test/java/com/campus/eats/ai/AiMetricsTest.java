package com.campus.eats.ai;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AiMetricsTest {

    @Test
    void snapshotComputesSuccessRateAndP95() {
        AiMetrics metrics = new AiMetrics();
        for (int i = 1; i <= 20; i++) {
            metrics.record(i * 10L, i != 20);
        }

        Map<String, Object> snapshot = metrics.snapshot();

        assertThat(snapshot.get("requests")).isEqualTo(20L);
        assertThat(snapshot.get("failures")).isEqualTo(1L);
        assertThat(snapshot.get("successRate")).isEqualTo(95.0);
        assertThat(snapshot.get("avgLatencyMs")).isEqualTo(105L);
        assertThat(snapshot.get("p95LatencyMs")).isEqualTo(190L);
    }

    @Test
    void tokenUsageIsAggregated() {
        AiMetrics metrics = new AiMetrics();
        metrics.record(10, true, new LlmUsage(100, 20, 120));
        metrics.record(20, false, new LlmUsage(50, 10, 60));

        Map<String, Object> snapshot = metrics.snapshot();

        assertThat(snapshot.get("promptTokens")).isEqualTo(150L);
        assertThat(snapshot.get("completionTokens")).isEqualTo(30L);
        assertThat(snapshot.get("totalTokens")).isEqualTo(180L);
    }

    @Test
    void emptySnapshotDoesNotDivideByZero() {
        Map<String, Object> snapshot = new AiMetrics().snapshot();

        assertThat(snapshot.get("requests")).isEqualTo(0L);
        assertThat(snapshot.get("avgLatencyMs")).isEqualTo(0L);
        assertThat(snapshot.get("p95LatencyMs")).isEqualTo(0L);
    }
}
