package com.campus.eats.api.dto;

import java.util.List;

/** 订单视图（契约 §2.7 Order）。字段名与前端 {@code src/types/order.ts} 一一对应。 */
public record OrderView(
        String orderNo,
        long shopId,
        String shopName,
        String logoUrl,
        String status,
        String statusText,
        List<Item> items,
        long goodsAmountFen,
        long deliveryFeeFen,
        long discountFen,
        long payAmountFen,
        String payMethod,
        String createTime,
        String expectDeliveryTime,
        Address address,
        Rider rider,
        String remark,
        List<String> actions,
        List<TimelineNode> timeline) {

    public record Item(long dishId, String dishName, String imageUrl, long priceFen, int quantity, String specText) {
    }

    public record Rider(String name, String phone, String avatarUrl) {
    }

    public record Address(long id, String receiver, String phone, String campus, String building, String detail,
                          String tag, boolean isDefault) {
    }

    public record TimelineNode(String status, String title, String time, boolean current) {
    }
}
