package com.campus.eats.ai;

/** LLM 单次/累计 token 用量。 */
public record LlmUsage(long promptTokens, long completionTokens, long totalTokens) {

    public static LlmUsage empty() {
        return new LlmUsage(0, 0, 0);
    }

    public LlmUsage plus(LlmUsage other) {
        if (other == null) {
            return this;
        }
        return new LlmUsage(
                promptTokens + other.promptTokens,
                completionTokens + other.completionTokens,
                totalTokens + other.totalTokens);
    }
}
