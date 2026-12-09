package com.campus.eats.ai;

import java.util.List;
import java.util.Map;

/** LLM 客户端抽象：便于用 Mock 测试工具调用循环，也便于以后换供应商。 */
public interface LlmClient {

    /** 是否配置了可用的 API Key。 */
    boolean available();

    LlmReply chat(List<LlmMessage> messages, List<Map<String, Object>> tools);
}
