package com.campus.eats.ai;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * RAG 知识库：配送/退款/优惠券/发票等规则。
 *
 * <p>优先用 Ollama bge-m3 生成向量、内存余弦检索；Ollama 不可用时自动回退关键词打分。
 * 当前是 8 条文档的小型向量库，生产可替换为 pgvector/Milvus。</p>
 */
@Component
public class AiKnowledgeBase {

    public record Document(String id, String title, String content, List<String> keywords) {
    }

    private static final List<Document> DOCUMENTS = List.of(
            new Document("delivery-time", "配送时间",
                    "校园内外卖通常 30–40 分钟送达；高峰期或恶劣天气可能延迟，订单详情可查看配送进度。",
                    List.of("配送时间", "多久", "送达", "配送", "延迟")),
            new Document("delivery-fee", "配送费与起送价",
                    "配送费由商家设置，通常 2–4 元；起送价以商家页面为准，商品小计达到起送价才能结算。",
                    List.of("配送费", "起送价", "运费", "配送")),
            new Document("cancel", "取消订单",
                    "待支付、待接单状态可直接取消；商家接单后需联系商家或客服处理，不能直接取消。",
                    List.of("取消", "退单", "取消订单")),
            new Document("refund", "退款规则",
                    "未接单时取消会自动退款；商家已接单后需联系客服协商，退款到账时间以支付渠道为准。",
                    List.of("退款", "退钱", "售后")),
            new Document("coupon", "优惠券使用",
                    "优惠券需满足使用门槛，领取后在有效期内可用；每单通常只能用一张，具体以券面说明为准。",
                    List.of("优惠券", "满减", "券", "门槛")),
            new Document("payment", "支付方式",
                    "支持微信支付与支付宝；当前演示环境为 Mock 支付，不会产生真实扣款。",
                    List.of("支付", "微信", "支付宝", "付款")),
            new Document("invoice", "发票",
                    "当前演示版本暂不支持在线开票，如需发票请联系商家或客服。",
                    List.of("发票", "开票")),
            new Document("rider", "骑手与配送",
                    "订单进入配送后可在订单详情查看骑手姓名、电话与配送时间轴。",
                    List.of("骑手", "配送员", "配送进度", "配送")));

    // bge-m3 对无关短句也可能有 0.45~0.5 的相似度；0.60 可过滤“想喝点东西”这类误召回
    private static final double VECTOR_THRESHOLD = 0.60;

    private final EmbeddingClient embeddingClient;
    private volatile List<VectorDoc> vectorIndex;

    public AiKnowledgeBase(EmbeddingClient embeddingClient) {
        this.embeddingClient = embeddingClient;
    }

    /** 优先向量检索；没有命中或 embedding 不可用时回退关键词。 */
    public List<Map<String, Object>> search(String query, int limit) {
        String text = query == null ? "" : query.trim();
        if (text.isEmpty()) {
            return List.of();
        }
        List<Scored> vectorHits = vectorSearch(text, limit);
        List<Scored> hits = vectorHits.isEmpty() ? keywordSearch(text) : vectorHits;
        return hits.stream()
                .limit(Math.max(1, limit))
                .map(item -> Map.<String, Object>of(
                        "id", item.document().id(),
                        "title", item.document().title(),
                        "content", item.document().content()))
                .toList();
    }

    private List<Scored> vectorSearch(String text, int limit) {
        List<VectorDoc> index = ensureIndex();
        if (index.isEmpty()) {
            return List.of();
        }
        float[] query = embeddingClient.embed(text);
        if (query == null || query.length == 0) {
            return List.of();
        }
        List<Scored> scored = new ArrayList<>();
        for (VectorDoc doc : index) {
            double score = cosine(query, doc.vector());
            int keywordScore = keywordScore(doc.document(), text);
            // 混合检索：向量过阈值，或关键词精确命中；关键词命中额外加权
            if (score < VECTOR_THRESHOLD && keywordScore == 0) {
                continue;
            }
            int combined = (int) Math.round(score * 100) + keywordScore * 2;
            scored.add(new Scored(doc.document(), combined));
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed());
        return scored.stream().limit(Math.max(1, limit)).toList();
    }

    private List<VectorDoc> ensureIndex() {
        if (vectorIndex != null) {
            return vectorIndex;
        }
        synchronized (this) {
            if (vectorIndex != null) {
                return vectorIndex;
            }
            List<String> texts = DOCUMENTS.stream()
                    .map(document -> document.title() + " " + document.content() + " "
                            + String.join(" ", document.keywords()))
                    .toList();
            // 一次批量请求建索引，避免首次检索发 8 次 HTTP
            float[][] vectors = embeddingClient.embedBatch(texts);
            if (vectors == null || vectors.length != DOCUMENTS.size()) {
                vectorIndex = List.of();
                return vectorIndex;
            }
            List<VectorDoc> built = new ArrayList<>();
            for (int i = 0; i < DOCUMENTS.size(); i++) {
                if (vectors[i] == null || vectors[i].length == 0) {
                    vectorIndex = List.of();
                    return vectorIndex;
                }
                built.add(new VectorDoc(DOCUMENTS.get(i), vectors[i]));
            }
            vectorIndex = List.copyOf(built);
            return vectorIndex;
        }
    }

    private List<Scored> keywordSearch(String text) {
        List<Scored> scored = new ArrayList<>();
        for (Document document : DOCUMENTS) {
            int score = keywordScore(document, text);
            if (score > 0) {
                scored.add(new Scored(document, score));
            }
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed());
        return scored;
    }

    private int keywordScore(Document document, String text) {
        int score = 0;
        for (String keyword : document.keywords()) {
            if (text.contains(keyword)) {
                score += keyword.length() * 2;
            }
        }
        return score;
    }

    private double cosine(float[] a, float[] b) {
        if (a.length != b.length || a.length == 0) {
            return 0;
        }
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private record VectorDoc(Document document, float[] vector) {
    }

    private record Scored(Document document, int score) {
    }
}
