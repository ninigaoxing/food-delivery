package com.campus.eats.api.dto;

import java.util.List;

/** 提交订单入参（契约 §2.7 POST /api/orders）。 */
public record OrderSubmitRequest(
        Long shopId,
        Long addressId,
        Long couponId,
        String payMethod,
        String remark,
        String expectDeliveryTime,
        List<OrderLineRequest> items) {

    public OrderSubmitRequest {
        items = items == null ? List.of() : items;
    }
}
