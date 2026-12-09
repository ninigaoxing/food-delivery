package com.campus.eats.ai;

/** 文本向量化接口：默认用本机 Ollama bge-m3；失败时知识库回退关键词检索。 */
@FunctionalInterface
public interface EmbeddingClient {

    /** 返回向量；不可用/失败返回 null。 */
    float[] embed(String text);
}
