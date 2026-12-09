package com.campus.eats.ai;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AiKnowledgeBaseTest {

    private final AiKnowledgeBase knowledgeBase = new AiKnowledgeBase();

    @Test
    void refundQuestionFindsRefundDocument() {
        List<Map<String, Object>> documents = knowledgeBase.search("可以退款吗", 3);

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
    void unrelatedQuestionReturnsEmpty() {
        assertThat(knowledgeBase.search("今天天气怎么样", 3)).isEmpty();
    }

    @Test
    void blankQueryReturnsEmpty() {
        assertThat(knowledgeBase.search("  ", 3)).isEmpty();
    }
}
