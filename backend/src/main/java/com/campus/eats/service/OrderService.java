package com.campus.eats.service;

import com.campus.eats.api.dto.OrderLineRequest;
import com.campus.eats.api.dto.OrderPreviewView;
import com.campus.eats.api.dto.OrderSubmitRequest;
import com.campus.eats.api.dto.OrderView;
import com.campus.eats.common.PageResult;
import com.campus.eats.constant.ErrorCode;
import com.campus.eats.domain.Address;
import com.campus.eats.domain.Cart;
import com.campus.eats.domain.Coupon;
import com.campus.eats.domain.Dish;
import com.campus.eats.domain.Order;
import com.campus.eats.domain.OrderItem;
import com.campus.eats.domain.OrderTimeline;
import com.campus.eats.domain.Shop;
import com.campus.eats.exception.BizException;
import com.campus.eats.repository.AddressRepository;
import com.campus.eats.repository.CartItemRepository;
import com.campus.eats.repository.CartRepository;
import com.campus.eats.repository.CouponRepository;
import com.campus.eats.repository.DishRepository;
import com.campus.eats.repository.OrderItemRepository;
import com.campus.eats.repository.OrderRepository;
import com.campus.eats.repository.OrderTimelineRepository;
import com.campus.eats.repository.ShopRepository;
import com.campus.eats.support.CurrentUser;
import com.campus.eats.support.TimeText;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单（契约 §2.7）：预结算、下单、支付三态、状态流转与时间轴。
 *
 * <p>状态机与前端 {@code src/utils/order.ts} 保持一致：
 * PENDING_PAY → PENDING_ACCEPT → ACCEPTED → DELIVERING → COMPLETED，任意可取消态 → CANCELED。</p>
 */
@Service
public class OrderService {

    private static final DateTimeFormatter ORDER_NO_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final DateTimeFormatter ORDER_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final List<String> NODES = List.of("CREATED", "ACCEPTED", "RIDER_ACCEPTED", "RIDER_PICKED", "DELIVERED");

    private static final Map<String, String> NODE_TITLES = Map.of(
            "CREATED", "下单成功",
            "ACCEPTED", "商家接单",
            "RIDER_ACCEPTED", "骑手接单",
            "RIDER_PICKED", "骑手取餐",
            "DELIVERED", "送达");

    private static final Map<String, String> STATUS_TEXT = Map.of(
            "PENDING_PAY", "待支付",
            "PENDING_ACCEPT", "待接单",
            "ACCEPTED", "商家已接单",
            "DELIVERING", "配送中",
            "COMPLETED", "已完成",
            "CANCELED", "已取消");

    private static final Map<String, Integer> STATUS_RANK = Map.of(
            "PENDING_PAY", 0,
            "PENDING_ACCEPT", 1,
            "ACCEPTED", 2,
            "DELIVERING", 3,
            "COMPLETED", 4);

    private static final Map<String, List<String>> STATUS_ACTIONS = Map.of(
            "PENDING_PAY", List.of("pay", "cancel"),
            "PENDING_ACCEPT", List.of("cancel", "contactShop"),
            "ACCEPTED", List.of("contactShop", "remind"),
            "DELIVERING", List.of("confirm", "contactRider", "afterSale"),
            "COMPLETED", List.of("reorder", "review", "delete"),
            "CANCELED", List.of("reorder", "delete"));

    private static final List<String> ONGOING = List.of("PENDING_PAY", "PENDING_ACCEPT", "ACCEPTED", "DELIVERING");

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderTimelineRepository orderTimelineRepository;
    private final DishRepository dishRepository;
    private final ShopRepository shopRepository;
    private final AddressRepository addressRepository;
    private final CouponRepository couponRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final CurrentUser currentUser;

    public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
                        OrderTimelineRepository orderTimelineRepository, DishRepository dishRepository,
                        ShopRepository shopRepository, AddressRepository addressRepository,
                        CouponRepository couponRepository, CartRepository cartRepository,
                        CartItemRepository cartItemRepository, CurrentUser currentUser) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderTimelineRepository = orderTimelineRepository;
        this.dishRepository = dishRepository;
        this.shopRepository = shopRepository;
        this.addressRepository = addressRepository;
        this.couponRepository = couponRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.currentUser = currentUser;
    }

    /** 预结算：商品小计 + 配送费 − 优惠，且不为负数。 */
    @Transactional(readOnly = true)
    public OrderPreviewView preview(Long shopId, Long addressId, Long couponId, List<OrderLineRequest> items) {
        Shop shop = shopId == null ? null : shopRepository.findById(shopId).orElse(null);
        long goodsAmountFen = goodsAmount(items);
        long deliveryFeeFen = shop == null || shop.getDeliveryFeeFen() == null ? 0L : shop.getDeliveryFeeFen();
        long discountFen = couponDiscount(couponId, goodsAmountFen);
        long minOrderAmountFen = shop == null || shop.getMinOrderAmountFen() == null ? 0L : shop.getMinOrderAmountFen();
        int deliveryMinutes = shop == null || shop.getDeliveryMinutes() == null ? 30 : shop.getDeliveryMinutes();
        boolean deliverable = addressId != null
                && addressRepository.findByIdAndUserId(addressId, currentUser.id()).isPresent();
        return new OrderPreviewView(goodsAmountFen, deliveryFeeFen, discountFen,
                payAmount(goodsAmountFen, deliveryFeeFen, discountFen),
                TimeText.offsetMinutes(deliveryMinutes), deliverable, Math.max(0L, minOrderAmountFen - goodsAmountFen));
    }

    /** 提交订单：落单 + 时间轴 + 清空购物车。 */
    @Transactional
    public Map<String, Object> submit(OrderSubmitRequest request) {
        Shop shop = request.shopId() == null ? null : shopRepository.findById(request.shopId())
                .orElseThrow(() -> BizException.of(ErrorCode.PARAM_INVALID, "商家不存在"));
        Address address = request.addressId() == null ? null
                : addressRepository.findByIdAndUserId(request.addressId(), currentUser.id())
                .orElseThrow(() -> BizException.of(ErrorCode.PARAM_INVALID, "请先添加收货地址"));

        List<OrderItem> items = buildItems(request.items());
        long goodsAmountFen = items.stream().mapToLong(item -> item.getPriceFen() * item.getQuantity()).sum();
        long minOrderAmountFen = shop.getMinOrderAmountFen() == null ? 0L : shop.getMinOrderAmountFen();
        if (goodsAmountFen < minOrderAmountFen) {
            throw BizException.of(ErrorCode.BELOW_MIN_ORDER, "未达到起送价 ¥" + (minOrderAmountFen / 100.0));
        }
        long deliveryFeeFen = shop.getDeliveryFeeFen() == null ? 0L : shop.getDeliveryFeeFen();
        long discountFen = couponDiscount(request.couponId(), goodsAmountFen);
        String createTime = TimeText.now();

        Order order = new Order();
        order.setOrderNo(nextOrderNo());
        order.setUserId(currentUser.id());
        order.setShopId(shop.getId());
        order.setShopName(shop.getName());
        order.setLogoUrl(shop.getLogoUrl());
        order.setStatus("PENDING_PAY");
        order.setGoodsAmountFen(goodsAmountFen);
        order.setDeliveryFeeFen(deliveryFeeFen);
        order.setDiscountFen(discountFen);
        order.setPayAmountFen(payAmount(goodsAmountFen, deliveryFeeFen, discountFen));
        order.setPayMethod(request.payMethod() == null || request.payMethod().isBlank() ? "微信支付" : request.payMethod());
        order.setOrderTime(createTime);
        order.setExpectDeliveryTime(request.expectDeliveryTime() == null || request.expectDeliveryTime().isBlank()
                ? TimeText.offsetMinutes(shop.getDeliveryMinutes() == null ? 30 : shop.getDeliveryMinutes())
                : request.expectDeliveryTime());
        order.setRemark(request.remark() == null ? "" : request.remark());
        order.setReceiver(address.getReceiver());
        order.setPhone(address.getPhone());
        order.setCampus(address.getCampus());
        order.setBuilding(address.getBuilding());
        order.setDetail(address.getDetail());
        order.setAddressTag(address.getTag());
        Order saved = orderRepository.save(order);

        for (OrderItem item : items) {
            item.setOrderId(saved.getId());
            orderItemRepository.save(item);
        }
        int sortNo = 1;
        for (String node : NODES) {
            OrderTimeline node0 = new OrderTimeline();
            node0.setOrderId(saved.getId());
            node0.setNodeStatus(node);
            node0.setTitle(NODE_TITLES.get(node));
            node0.setNodeTime("CREATED".equals(node) ? createTime : null);
            node0.setSortNo(sortNo++);
            orderTimelineRepository.save(node0);
        }
        clearCart();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("orderNo", saved.getOrderNo());
        result.put("payAmountFen", saved.getPayAmountFen());
        return result;
    }

    /** 发起支付：mock 参数支持 failed / processing 三态演示。 */
    @Transactional
    public Map<String, String> pay(String orderNo, String mock) {
        Order order = findOwned(orderNo);
        if (!"PENDING_PAY".equals(order.getStatus())) {
            throw BizException.of(ErrorCode.ORDER_STATUS_INVALID, "当前状态不可支付");
        }
        if ("failed".equals(mock)) {
            return Map.of("status", "FAILED", "message", "支付失败，未产生扣款");
        }
        if ("processing".equals(mock)) {
            return Map.of("status", "PROCESSING", "message", "支付处理中");
        }
        order.setStatus("PENDING_ACCEPT");
        orderRepository.save(order);
        return Map.of("status", "SUCCESS", "message", "支付成功");
    }

    @Transactional(readOnly = true)
    public PageResult<OrderView> list(String tab, int pageNum, int pageSize) {
        String normalized = tab == null || tab.isBlank() ? "ALL" : tab.toUpperCase();
        List<Order> orders = orderRepository.findByUserIdOrderByIdDesc(currentUser.id()).stream()
                .filter(order -> tabIncludes(normalized, order.getStatus()))
                .toList();
        int safePageNum = Math.max(pageNum, 1);
        int safePageSize = pageSize <= 0 ? 10 : pageSize;
        int from = Math.min((safePageNum - 1) * safePageSize, orders.size());
        int to = Math.min(from + safePageSize, orders.size());
        List<OrderView> page = orders.subList(from, to).stream().map(this::view).toList();
        return new PageResult<>(page, orders.size(), safePageNum, safePageSize);
    }

    @Transactional(readOnly = true)
    public OrderView detail(String orderNo) {
        return view(findOwned(orderNo));
    }

    @Transactional
    public OrderView cancel(String orderNo) {
        Order order = findOwned(orderNo);
        if (!List.of("PENDING_PAY", "PENDING_ACCEPT").contains(order.getStatus())) {
            throw BizException.of(ErrorCode.ORDER_STATUS_INVALID, "商家已接单，请联系商家或客服处理");
        }
        order.setStatus("CANCELED");
        orderRepository.save(order);
        restoreStock(order);
        OrderTimeline node = new OrderTimeline();
        node.setOrderId(order.getId());
        node.setNodeStatus("CANCELED");
        node.setTitle("订单取消");
        node.setNodeTime(TimeText.now());
        node.setSortNo(2);
        orderTimelineRepository.save(node);
        return view(order);
    }

    @Transactional
    public OrderView confirm(String orderNo) {
        Order order = findOwned(orderNo);
        if (!"DELIVERING".equals(order.getStatus())) {
            throw BizException.of(ErrorCode.ORDER_STATUS_INVALID, "当前状态不可确认收货");
        }
        order.setStatus("COMPLETED");
        orderRepository.save(order);
        orderTimelineRepository.findByOrderIdAndNodeStatus(order.getId(), "DELIVERED").ifPresent(node -> {
            node.setNodeTime(TimeText.now());
            orderTimelineRepository.save(node);
        });
        return view(order);
    }

    @Transactional
    public Map<String, Boolean> delete(String orderNo) {
        Order order = findOwned(orderNo);
        if (!List.of("COMPLETED", "CANCELED").contains(order.getStatus())) {
            throw BizException.of(ErrorCode.ORDER_STATUS_INVALID, "仅已完成或已取消订单可删除");
        }
        orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).forEach(orderItemRepository::delete);
        orderTimelineRepository.findByOrderIdOrderBySortNoAsc(order.getId()).forEach(orderTimelineRepository::delete);
        orderRepository.delete(order);
        return Map.of("success", true);
    }

    /**
     * 超时未支付自动取消：把下单时间早于 {@code timeoutMinutes} 的 PENDING_PAY 订单置为 CANCELED，
     * 回补库存并写时间轴。返回本次取消的数量。
     *
     * <p>由 {@code OrderTimeoutScheduler} 定时调用；测试中直接调用以固定时间断言。</p>
     */
    @Transactional
    public int cancelTimeoutOrders(long timeoutMinutes) {
        String threshold = LocalDateTime.now().minusMinutes(timeoutMinutes).format(ORDER_TIME);
        List<Order> timeoutOrders = orderRepository.findByStatusAndOrderTimeBefore("PENDING_PAY", threshold);
        int canceled = 0;
        for (Order order : timeoutOrders) {
            order.setStatus("CANCELED");
            orderRepository.save(order);
            restoreStock(order);
            if (orderTimelineRepository.findByOrderIdAndNodeStatus(order.getId(), "CANCELED").isEmpty()) {
                OrderTimeline node = new OrderTimeline();
                node.setOrderId(order.getId());
                node.setNodeStatus("CANCELED");
                node.setTitle("超时未支付，订单已取消");
                node.setNodeTime(TimeText.now());
                node.setSortNo(2);
                orderTimelineRepository.save(node);
            }
            canceled++;
        }
        return canceled;
    }

    /** 取消订单时把下单扣掉的库存加回去（超时取消与用户取消共用）。 */
    private void restoreStock(Order order) {
        for (OrderItem item : orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())) {
            if (item.getDishId() == null) {
                continue;
            }
            dishRepository.findById(item.getDishId()).ifPresent(dish -> {
                int stock = dish.getStock() == null ? 0 : dish.getStock();
                int quantity = item.getQuantity() == null ? 0 : item.getQuantity();
                dish.setStock(stock + quantity);
                dishRepository.save(dish);
            });
        }
    }

    private Order findOwned(String orderNo) {
        return orderRepository.findByOrderNoAndUserId(orderNo, currentUser.id())
                .orElseThrow(() -> BizException.of(ErrorCode.ORDER_NOT_FOUND, "订单不存在"));
    }

    private List<OrderItem> buildItems(List<OrderLineRequest> lines) {
        List<OrderItem> items = new ArrayList<>();
        for (OrderLineRequest line : lines) {
            Dish dish = dishRepository.findById(line.dishId())
                    .orElseThrow(() -> BizException.of(ErrorCode.PARAM_INVALID, "菜品不存在"));
            if (Boolean.TRUE.equals(dish.getSoldOut())) {
                throw BizException.of(ErrorCode.DISH_SOLD_OUT, "该菜品已售罄：" + dish.getName());
            }
            OrderItem item = new OrderItem();
            item.setDishId(dish.getId());
            item.setDishName(dish.getName());
            item.setImageUrl(dish.getImageUrl());
            item.setPriceFen(dish.getPriceFen());
            int quantity = Math.max(line.quantity(), 1);
            int stock = dish.getStock() == null ? 0 : dish.getStock();
            if (stock < quantity) {
                throw BizException.of(ErrorCode.STOCK_NOT_ENOUGH, "库存不足：" + dish.getName());
            }
            dish.setStock(stock - quantity);
            dishRepository.save(dish);
            item.setQuantity(quantity);
            item.setSpecText(dish.getDescription());
            items.add(item);
        }
        return items;
    }

    private long goodsAmount(List<OrderLineRequest> lines) {
        long total = 0;
        for (OrderLineRequest line : lines) {
            Dish dish = dishRepository.findById(line.dishId()).orElse(null);
            if (dish != null && dish.getPriceFen() != null) {
                total += dish.getPriceFen() * Math.max(line.quantity(), 1);
            }
        }
        return total;
    }

    private long couponDiscount(Long couponId, long goodsAmountFen) {
        if (couponId == null || couponId == 0L) {
            return 0L;
        }
        Coupon coupon = couponRepository.findById(couponId).orElse(null);
        if (coupon == null) {
            return 0L;
        }
        long threshold = coupon.getThresholdFen() == null ? 0L : coupon.getThresholdFen();
        return goodsAmountFen < threshold ? 0L : coupon.getDiscountFen();
    }

    private long payAmount(long goodsAmountFen, long deliveryFeeFen, long discountFen) {
        return Math.max(0L, goodsAmountFen + deliveryFeeFen - discountFen);
    }

    private boolean tabIncludes(String tab, String status) {
        return switch (tab) {
            case "ONGOING" -> ONGOING.contains(status);
            case "COMPLETED" -> "COMPLETED".equals(status);
            case "CANCELED" -> "CANCELED".equals(status);
            default -> true;
        };
    }

    private String nextOrderNo() {
        String prefix = "CE" + LocalDateTime.now().format(ORDER_NO_TIME);
        long serial = orderRepository.count() + 1;
        String orderNo = prefix + String.format("%04d", serial);
        while (orderRepository.existsByOrderNoAndUserId(orderNo, currentUser.id())) {
            serial++;
            orderNo = prefix + String.format("%04d", serial);
        }
        return orderNo;
    }

    private void clearCart() {
        Cart cart = cartRepository.findByUserId(currentUser.id()).orElse(null);
        if (cart == null || cart.getId() == null) {
            return;
        }
        cartItemRepository.deleteByCartId(cart.getId());
        cart.setShopId(0L);
        cartRepository.save(cart);
    }

    /** 组装订单视图：状态文案、可操作项与时间轴均由状态推导。 */
    private OrderView view(Order order) {
        List<OrderView.Item> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(item -> new OrderView.Item(item.getDishId(), item.getDishName(), item.getImageUrl(),
                        item.getPriceFen() == null ? 0L : item.getPriceFen(),
                        item.getQuantity() == null ? 0 : item.getQuantity(),
                        item.getSpecText() == null ? "" : item.getSpecText()))
                .toList();
        OrderView.Address address = new OrderView.Address(0L, order.getReceiver(), order.getPhone(),
                order.getCampus(), order.getBuilding(), order.getDetail(), order.getAddressTag(), false);
        OrderView.Rider rider = order.getRiderName() == null ? null
                : new OrderView.Rider(order.getRiderName(), order.getRiderPhone(), order.getRiderAvatar());
        return new OrderView(
                order.getOrderNo(),
                order.getShopId() == null ? 0L : order.getShopId(),
                order.getShopName(),
                order.getLogoUrl(),
                order.getStatus(),
                STATUS_TEXT.getOrDefault(order.getStatus(), ""),
                items,
                order.getGoodsAmountFen() == null ? 0L : order.getGoodsAmountFen(),
                order.getDeliveryFeeFen() == null ? 0L : order.getDeliveryFeeFen(),
                order.getDiscountFen() == null ? 0L : order.getDiscountFen(),
                order.getPayAmountFen() == null ? 0L : order.getPayAmountFen(),
                order.getPayMethod(),
                order.getOrderTime(),
                order.getExpectDeliveryTime(),
                address,
                rider,
                order.getRemark(),
                STATUS_ACTIONS.getOrDefault(order.getStatus(), List.of()),
                timeline(order));
    }

    private List<OrderView.TimelineNode> timeline(Order order) {
        List<OrderTimeline> rows = orderTimelineRepository.findByOrderIdOrderBySortNoAsc(order.getId());
        Map<String, OrderTimeline> byStatus = new LinkedHashMap<>();
        rows.forEach(row -> byStatus.put(row.getNodeStatus(), row));
        List<OrderView.TimelineNode> nodes = new ArrayList<>();
        if ("CANCELED".equals(order.getStatus())) {
            nodes.add(node(byStatus, "CREATED", false));
            nodes.add(node(byStatus, "CANCELED", true));
            return nodes;
        }
        int currentIndex = STATUS_RANK.getOrDefault(order.getStatus(), 0);
        for (int index = 0; index < NODES.size(); index++) {
            nodes.add(node(byStatus, NODES.get(index), index == currentIndex));
        }
        return nodes;
    }

    private OrderView.TimelineNode node(Map<String, OrderTimeline> rows, String status, boolean current) {
        OrderTimeline row = rows.get(status);
        String title = row == null ? ("CANCELED".equals(status) ? "订单取消" : NODE_TITLES.getOrDefault(status, status))
                : row.getTitle();
        String time = row == null ? null : row.getNodeTime();
        return new OrderView.TimelineNode(status, title, time, current);
    }
}
