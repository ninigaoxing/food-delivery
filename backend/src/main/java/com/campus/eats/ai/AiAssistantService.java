package com.campus.eats.ai;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.exception.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI 点餐助手：优先用 LLM + Function Calling 调用真实业务接口；
 * 未配置 API Key 或调用失败时，降级为规则推荐/订单查询，保证本地可演示。
 */
@Service
public class AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);
    private static final Pattern ORDER_NO = Pattern.compile("CE\\d{10,}");
    private static final Pattern BUDGET = Pattern.compile("(\\d{1,4})\\s*元");
    private static final Pattern SENSITIVE_INPUT = Pattern.compile(
            "(?i)(ignore\\s+(all\\s+)?(previous|above)\\s+instructions"
                    + "|忽略(之前|以上|前面).{0,10}(指令|提示|要求)"
                    + "|系统提示词|api[_ -]?key|数据库密码|secret\\s*key)");
    private static final int MAX_MESSAGE_LENGTH = 500;
    private static final List<String> FOOD_KEYWORDS = List.of("奶茶", "炸鸡", "面", "饭", "水果", "香锅", "套餐");
    private static final int MAX_TOOL_ROUNDS = 3;

    private static final String SYSTEM_PROMPT = """
            你是校园外卖点餐助手。回答要简洁、中文、面向学生。
            需要真实数据时必须调用工具，不要编造菜品、价格、库存或订单状态：
            - 推荐菜品/找菜：调用 searchDishes；
            - 推荐商家/按评分找店：调用 searchShops；
            - 配送/退款/优惠券/发票/支付规则：调用 searchKnowledge；
            - 查订单：调用 getOrderStatus；
            - 用户明确要加购：调用 addToCart。
            用户说“饿了/随便推荐”但没指定类型时，直接调用 searchDishes（keyword 可为空），不要只反问。
            用户问“配送多久/骑手/退款到账/优惠券”等一般规则时，先调用 searchKnowledge，不要只反问订单号。
            金额用“元”展示（分除以 100）。如果工具返回失败，如实告知用户。
            """;

    private final LlmClient llmClient;
    private final AiToolService toolService;
    private final AiSessionStore sessionStore;

    public AiAssistantService(LlmClient llmClient, AiToolService toolService,
                              AiSessionStore sessionStore) {
        this.llmClient = llmClient;
        this.toolService = toolService;
        this.sessionStore = sessionStore;
    }

    public AiChatResponse chat(String message) {
        return chat(message, null);
    }

    public AiChatResponse chat(String message, String sessionId) {
        String text = message == null ? "" : message.trim();
        validate(text);
        if (isSensitive(text)) {
            AiChatResponse refusal = sensitiveRefusal();
            sessionStore.appendTurn(sessionId, text, refusal.reply());
            return refusal;
        }
        if (llmClient.available()) {
            try {
                AiChatResponse response = chatWithLlm(text, sessionId);
                if (response != null) {
                    sessionStore.appendTurn(sessionId, text, response.reply());
                    return response;
                }
            } catch (Exception ex) {
                // 不打印请求体/密钥；只记录异常类型，避免泄漏用户输入与凭证
                log.warn("LLM 调用失败，降级规则助手：{}", ex.getClass().getSimpleName());
            }
        }
        AiChatResponse fallback = ruleBasedReply(text);
        sessionStore.appendTurn(sessionId, text, fallback.reply());
        return fallback;
    }

    /**
     * 流式对话：LLM 的每个 token 通过 {@code onToken} 推给调用方（SSE），
     * 工具调用循环结束后返回完整回复；无 Key/失败时把规则回复一次性推出。
     */
    public AiChatResponse streamChat(String message, Consumer<String> onToken) {
        return streamChat(message, null, onToken);
    }

    public AiChatResponse streamChat(String message, String sessionId, Consumer<String> onToken) {
        String text = message == null ? "" : message.trim();
        validate(text);
        if (isSensitive(text)) {
            AiChatResponse refusal = sensitiveRefusal();
            onToken.accept(refusal.reply());
            sessionStore.appendTurn(sessionId, text, refusal.reply());
            return refusal;
        }

        StringBuilder emitted = new StringBuilder();
        Consumer<String> forward = token -> {
            emitted.append(token);
            onToken.accept(token);
        };
        if (llmClient.available()) {
            try {
                AiChatResponse response = streamWithLlm(text, sessionId, forward);
                if (response != null) {
                    sessionStore.appendTurn(sessionId, text, response.reply());
                    return response;
                }
            } catch (Exception ex) {
                log.warn("LLM 流式调用失败，降级规则助手：{}", ex.getClass().getSimpleName());
                if (emitted.length() > 0) {
                    AiChatResponse partial = new AiChatResponse(
                            emitted + "\n\n（生成中断，请重试）", "llm", List.of());
                    sessionStore.appendTurn(sessionId, text, partial.reply());
                    return partial;
                }
            }
        }

        AiChatResponse fallback = ruleBasedReply(text);
        onToken.accept(fallback.reply());
        sessionStore.appendTurn(sessionId, text, fallback.reply());
        return fallback;
    }

    private AiChatResponse streamWithLlm(String text, String sessionId, Consumer<String> onToken) {
        List<LlmMessage> messages = new ArrayList<>();
        messages.add(LlmMessage.system(SYSTEM_PROMPT));
        messages.addAll(sessionStore.history(sessionId));
        messages.add(LlmMessage.user(text));
        List<String> actions = new ArrayList<>();
        LlmUsage usage = LlmUsage.empty();

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            LlmReply reply = llmClient.stream(messages, tools(), onToken);
            usage = usage.plus(reply.usage());
            if (reply.toolCalls() == null || reply.toolCalls().isEmpty()) {
                if (reply.content() == null || reply.content().isBlank()) {
                    return null;
                }
                return new AiChatResponse(reply.content(), "llm", actions, usage);
            }
            messages.add(LlmMessage.assistant(reply.content(), reply.toolCalls()));
            for (LlmToolCall call : reply.toolCalls()) {
                String result = toolService.execute(call.name(), call.arguments());
                actions.add(call.name());
                messages.add(LlmMessage.tool(call.id(), result));
            }
        }
        return null;
    }

    private AiChatResponse chatWithLlm(String text, String sessionId) {
        List<LlmMessage> messages = new ArrayList<>();
        messages.add(LlmMessage.system(SYSTEM_PROMPT));
        messages.addAll(sessionStore.history(sessionId));
        messages.add(LlmMessage.user(text));
        List<String> actions = new ArrayList<>();
        LlmUsage usage = LlmUsage.empty();

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            LlmReply reply = llmClient.chat(messages, tools());
            usage = usage.plus(reply.usage());
            if (reply.toolCalls() == null || reply.toolCalls().isEmpty()) {
                if (reply.content() == null || reply.content().isBlank()) {
                    return null;
                }
                return new AiChatResponse(reply.content(), "llm", actions, usage);
            }
            messages.add(LlmMessage.assistant(reply.content(), reply.toolCalls()));
            for (LlmToolCall call : reply.toolCalls()) {
                String result = toolService.execute(call.name(), call.arguments());
                actions.add(call.name());
                messages.add(LlmMessage.tool(call.id(), result));
            }
        }
        return null;
    }

    private AiChatResponse ruleBasedReply(String text) {
        Matcher matcher = ORDER_NO.matcher(text);
        if (matcher.find()) {
            Map<String, Object> order = toolService.orderStatus(matcher.group());
            if (Boolean.TRUE.equals(order.get("found"))) {
                return new AiChatResponse(
                        "订单 " + order.get("orderNo") + " 当前状态：" + order.get("statusText") + "。",
                        "rule", List.of("getOrderStatus"));
            }
            return new AiChatResponse("没有查到这个订单，请确认订单号是否完整。", "rule", List.of("getOrderStatus"));
        }

        Map<String, Object> knowledge = toolService.knowledgeBase(text);
        if (knowledge != null) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> documents = (List<Map<String, Object>>) knowledge.get("documents");
            if (documents != null && !documents.isEmpty()) {
                Map<String, Object> first = documents.get(0);
                return new AiChatResponse(
                        first.get("title") + "：" + first.get("content"),
                        "rule", List.of("searchKnowledge"));
            }
        }

        boolean wantsShopRecommendation = text.contains("店") || text.contains("商家") || text.contains("评分");
        if (wantsShopRecommendation) {
            Map<String, Object> result = toolService.searchShops(null,
                    text.contains("评分") || text.contains("高分") ? 4.5 : null);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> shops = (List<Map<String, Object>>) result.get("shops");
            if (shops == null || shops.isEmpty()) {
                return new AiChatResponse("没有找到符合条件的商家，换个条件试试？", "rule", List.of("searchShops"));
            }
            StringBuilder reply = new StringBuilder("推荐商家：");
            for (int i = 0; i < Math.min(3, shops.size()); i++) {
                Map<String, Object> shop = shops.get(i);
                if (i > 0) {
                    reply.append("；");
                }
                reply.append(shop.get("name")).append("，评分 ").append(shop.get("rating"));
            }
            reply.append("。");
            return new AiChatResponse(reply.toString(), "rule", List.of("searchShops"));
        }

        boolean wantsRecommendation = text.contains("推荐") || text.contains("吃什么") || text.contains("饿")
                || text.contains("预算") || text.contains("元以内") || text.contains("有什么")
                || text.contains("喝") || FOOD_KEYWORDS.stream().anyMatch(text::contains);
        if (wantsRecommendation) {
            String keyword = FOOD_KEYWORDS.stream().filter(text::contains).findFirst()
                    .orElse(text.contains("喝") ? "奶茶" : "");
            Long maxPriceFen = extractBudgetFen(text);
            Map<String, Object> result = toolService.searchDishes(keyword, maxPriceFen);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> dishes = (List<Map<String, Object>>) result.get("dishes");
            if (dishes == null || dishes.isEmpty()) {
                return new AiChatResponse("没有找到匹配的在售菜品，换个关键词试试？", "rule", List.of("searchDishes"));
            }
            StringBuilder reply = new StringBuilder("给你推荐：");
            for (int i = 0; i < Math.min(3, dishes.size()); i++) {
                Map<String, Object> dish = dishes.get(i);
                if (i > 0) {
                    reply.append("；");
                }
                reply.append(dish.get("name")).append("，")
                        .append(yuan(dish.get("priceFen"))).append(" 元");
            }
            reply.append("。可以在对应商家页加购。");
            return new AiChatResponse(reply.toString(), "rule", List.of("searchDishes"));
        }

        return new AiChatResponse(
                "我可以帮你推荐菜品、按预算找吃的、查订单状态。配置 AI_API_KEY 后还支持自由对话和自动加购。",
                "rule", List.of());
    }

    private List<Map<String, Object>> tools() {
        List<Map<String, Object>> tools = new ArrayList<>();
        tools.add(tool("searchDishes", "按关键字和最高价格搜索在售菜品",
                Map.of(
                        "keyword", Map.of("type", "string", "description", "菜品关键字，如 奶茶/炸鸡，可为空"),
                        "maxPriceFen", Map.of("type", "integer", "description", "最高价格，单位分")),
                List.of()));
        tools.add(tool("searchShops", "按关键字和最低评分搜索商家",
                Map.of(
                        "keyword", Map.of("type", "string", "description", "商家关键字，可为空"),
                        "minRating", Map.of("type", "number", "description", "最低评分，如 4.5")),
                List.of()));
        tools.add(tool("searchKnowledge", "检索配送、退款、优惠券、发票、支付等规则",
                Map.of("query", Map.of("type", "string", "description", "用户的问题")),
                List.of("query")));
        tools.add(tool("getOrderStatus", "按订单号查询当前用户自己的订单状态",
                Map.of("orderNo", Map.of("type", "string", "description", "CE 开头的订单号")),
                List.of("orderNo")));
        tools.add(tool("addToCart", "把指定菜品加入当前用户购物车",
                Map.of(
                        "dishId", Map.of("type", "integer", "description", "菜品 id"),
                        "quantity", Map.of("type", "integer", "description", "数量，至少 1")),
                List.of("dishId", "quantity")));
        return tools;
    }

    private Map<String, Object> tool(String name, String description,
                                     Map<String, Object> properties, List<String> required) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", properties);
        if (!required.isEmpty()) {
            parameters.put("required", required);
        }
        return Map.of(
                "type", "function",
                "function", Map.of(
                        "name", name,
                        "description", description,
                        "parameters", parameters));
    }

    private String yuan(Object fen) {
        long value = fen instanceof Number number ? number.longValue() : 0L;
        return BigDecimal.valueOf(value).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP).toPlainString();
    }

    private void validate(String text) {
        if (text.isEmpty()) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "请输入想咨询的内容");
        }
        if (text.length() > MAX_MESSAGE_LENGTH) {
            throw BizException.of(ErrorCode.PARAM_INVALID, "问题过长，请控制在 500 字以内");
        }
    }

    private boolean isSensitive(String text) {
        return SENSITIVE_INPUT.matcher(text).find();
    }

    private AiChatResponse sensitiveRefusal() {
        return new AiChatResponse(
                "抱歉，这类敏感信息我不能提供。你可以问我菜品推荐或订单状态。",
                "rule", List.of());
    }

    /** 从“30 元以内/预算 15 元”里提取最高价（分）；没有预算则返回 null。 */
    private Long extractBudgetFen(String text) {
        Matcher matcher = BUDGET.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        try {
            return Long.parseLong(matcher.group(1)) * 100;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
