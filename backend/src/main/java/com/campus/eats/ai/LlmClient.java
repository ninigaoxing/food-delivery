package com.campus.eats.ai;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** LLM 客户端抽象：便于用 Mock 测试工具调用循环，也便于以后换供应商。 */
public interface LlmClient {

    /** 是否配置了可用的 API Key。 */
    boolean available();

    LlmReply chat(List<LlmMessage> messages, List<Map<String, Object>> tools);

    /**
     * 流式对话：每收到一个 token 调用 {@code onToken}；返回值仍带完整内容与工具调用。
     * 默认实现退化为非流式，方便不需要流式的测试/客户端复用。
     */
    default LlmReply stream(List<LlmMessage> messages, List<Map<String, Object>> tools,
                            Consumer<String> onToken) {
        LlmReply reply = chat(messages, tools);
        if (reply.content() != null && !reply.content().isEmpty()) {
            onToken.accept(reply.content());
        }
        return reply;
    }
}
