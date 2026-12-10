package com.campus.eats.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AiKnowledgeBaseTest {

    private final AiKnowledgeBase knowledgeBase = new AiKnowledgeBase(text -> null);

    @Test
    void refundQuestionFindsRefundDocument() {
        List<Map<String, Object>> documents = knowledgeBase.search("可以退款吗", 3);

        assertThat(documents).isNotEmpty();
        assertThat(documents.get(0).get("id")).isEqualTo("refund");
    }

    @Test
    void vectorSearchFindsSemanticParaphrase() {
        AiKnowledgeBase vectorBase = new AiKnowledgeBase(text -> {
            if (text.contains("退款") || text.contains("退钱") || text.contains("退回来")) {
                return new float[]{1, 0};
            }
            if (text.contains("配送") || text.contains("送达")) {
                return new float[]{0, 1};
            }
            return new float[]{0.5f, 0.5f};
        });

        List<Map<String, Object>> documents = vectorBase.search("钱什么时候退回来", 3);

        assertThat(documents).isNotEmpty();
        assertThat(documents.get(0).get("id")).isEqualTo("refund");
    }

    @Test
    void deliveryQuestionFindsDeliveryDocument() {
        List<Map<String, Object>> documents = knowledgeBase.search("配送要多久", 3);

        assertThat(documents).isNotEmpty();
        assertThat(documents.get(0).get("id")).isEqualTo("delivery-time");
    }

    @Test
    void keywordBoostRanksExactMatchFirst() {
        AiKnowledgeBase hybrid = new AiKnowledgeBase(text -> new float[]{1, 0});

        List<Map<String, Object>> documents = hybrid.search("配送费多少", 3);

        assertThat(documents).isNotEmpty();
        assertThat(documents.get(0).get("id")).isEqualTo("delivery-fee");
    }

    @Test
    void unrelatedQuestionReturnsEmpty() {
        assertThat(knowledgeBase.search("今天天气怎么样", 3)).isEmpty();
    }

    @Test
    void blankQueryReturnsEmpty() {
        assertThat(knowledgeBase.search("  ", 3)).isEmpty();
    }
}
