package com.campus.eats.ai;

import java.util.List;

/** 文本向量化接口：默认用本机 Ollama bge-m3；失败时知识库回退关键词检索。 */
public interface EmbeddingClient {

    /** 返回向量；不可用/失败返回 null。 */
    float[] embed(String text);

    /**
     * 批量向量化；默认逐条调用。Ollama 实现会走一次 /api/embed 批量请求。
     * 任一条失败时返回 null，由调用方回退关键词检索。
     */
    default float[][] embedBatch(List<String> texts) {
        float[][] vectors = new float[texts.size()][];
        for (int i = 0; i < texts.size(); i++) {
            vectors[i] = embed(texts.get(i));
            if (vectors[i] == null) {
                return null;
            }
        }
        return vectors;
    }
}
