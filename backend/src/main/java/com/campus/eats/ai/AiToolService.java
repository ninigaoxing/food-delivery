package com.campus.eats.ai;

import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.Cart;
import com.campus.eats.domain.Dish;
import com.campus.eats.domain.Order;
import com.campus.eats.domain.Shop;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.DishRepository;
import com.campus.eats.repository.OrderRepository;
import com.campus.eats.repository.ShopRepository;
import com.campus.eats.service.CartService;
import com.campus.eats.support.CurrentUser;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** AI 可调用的业务工具：查菜品、查订单、加购物车。 */
@Service
public class AiToolService {

    private final DishRepository dishRepository;
    private final OrderRepository orderRepository;
    private final ShopRepository shopRepository;
    private final CartService cartService;
    private final CurrentUser currentUser;
    private final AiKnowledgeBase knowledgeBase;
    private final JsonMapper jsonMapper;

    public AiToolService(DishRepository dishRepository, OrderRepository orderRepository,
                         ShopRepository shopRepository, CartService cartService,
                         CurrentUser currentUser, AiKnowledgeBase knowledgeBase, JsonMapper jsonMapper) {
        this.dishRepository = dishRepository;
        this.orderRepository = orderRepository;
        this.shopRepository = shopRepository;
        this.cartService = cartService;
        this.currentUser = currentUser;
        this.knowledgeBase = knowledgeBase;
        this.jsonMapper = jsonMapper;
    }

    /** 执行一次工具调用，返回给 LLM 的 JSON 字符串。 */
    public String execute(String name, String argumentsJson) {
        Map<String, Object> args = parseArgs(argumentsJson);
        Map<String, Object> result = switch (name) {
            case "searchDishes" -> searchDishes(
                    args.get("keyword") == null ? null : String.valueOf(args.get("keyword")),
                    args.get("maxPriceFen") == null ? null : Long.valueOf(String.valueOf(args.get("maxPriceFen"))));
            case "searchShops" -> searchShops(
                    args.get("keyword") == null ? null : String.valueOf(args.get("keyword")),
                    args.get("minRating") == null ? null : Double.valueOf(String.valueOf(args.get("minRating"))));
            case "searchKnowledge" -> knowledgeBase(args.get("query") == null ? "" : String.valueOf(args.get("query")));
            case "getOrderStatus" -> orderStatus(String.valueOf(args.getOrDefault("orderNo", "")));
            case "addToCart" -> addToCart(
                    Long.parseLong(String.valueOf(args.getOrDefault("dishId", "0"))),
                    Integer.parseInt(String.valueOf(args.getOrDefault("quantity", "1"))));
            default -> Map.of("error", "未知工具：" + name);
        };
        return jsonMapper.writeValueAsString(result);
    }

    public Map<String, Object> searchDishes(String keyword, Long maxPriceFen) {
        String trimmed = keyword == null ? "" : keyword.trim();
        List<Map<String, Object>> dishes = new ArrayList<>();
        for (Dish dish : dishRepository.findAll()) {
            if (Boolean.TRUE.equals(dish.getSoldOut())) {
                continue;
            }
            boolean keywordHit = trimmed.isEmpty()
                    || dish.getName().contains(trimmed)
                    || (dish.getDescription() != null && dish.getDescription().contains(trimmed));
            boolean priceHit = maxPriceFen == null || dish.getPriceFen() <= maxPriceFen;
            if (keywordHit && priceHit) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("dishId", dish.getId());
                item.put("name", dish.getName());
                item.put("priceFen", dish.getPriceFen());
                item.put("shopId", dish.getShopId());
                dishes.add(item);
                if (dishes.size() >= 5) {
                    break;
                }
            }
        }
        return Map.of("dishes", dishes);
    }

    public Map<String, Object> searchShops(String keyword, Double minRating) {
        String trimmed = keyword == null ? "" : keyword.trim();
        List<Map<String, Object>> shops = new ArrayList<>();
        for (Shop shop : shopRepository.findAll()) {
            boolean keywordHit = trimmed.isEmpty() || shop.getName().contains(trimmed);
            boolean ratingHit = minRating == null || shop.getRating() >= minRating;
            if (keywordHit && ratingHit) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("shopId", shop.getId());
                item.put("name", shop.getName());
                item.put("rating", shop.getRating());
                item.put("deliveryFeeFen", shop.getDeliveryFeeFen());
                shops.add(item);
                if (shops.size() >= 5) {
                    break;
                }
            }
        }
        return Map.of("shops", shops);
    }

    public Map<String, Object> knowledgeBase(String query) {
        return Map.of("documents", knowledgeBase.search(query, 3));
    }

    public Map<String, Object> orderStatus(String orderNo) {
        return orderRepository.findByOrderNoAndUserId(orderNo, currentUser.id())
                .map(order -> Map.<String, Object>of(
                        "found", true,
                        "orderNo", order.getOrderNo(),
                        "status", order.getStatus(),
                        "statusText", statusText(order.getStatus())))
                .orElseGet(() -> Map.of("found", false, "orderNo", orderNo));
    }

    public Map<String, Object> addToCart(long dishId, int quantity) {
        try {
            Cart cart = cartService.addItem(dishId, quantity);
            return Map.of(
                    "success", true,
                    "totalQuantity", cart.getTotalQuantity(),
                    "goodsAmountFen", cart.getGoodsAmountFen());
        } catch (BizException ex) {
            return Map.of("success", false, "code", ex.getCode(), "message", ex.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseArgs(String argumentsJson) {
        if (argumentsJson == null || argumentsJson.isBlank()) {
            return Map.of();
        }
        try {
            return jsonMapper.readValue(argumentsJson, Map.class);
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private String statusText(String status) {
        return switch (status) {
            case "PENDING_PAY" -> "待支付";
            case "PENDING_ACCEPT" -> "待接单";
            case "ACCEPTED" -> "商家已接单";
            case "DELIVERING" -> "配送中";
            case "COMPLETED" -> "已完成";
            case "CANCELED" -> "已取消";
            default -> status;
        };
    }
}
