package com.campus.eats.api.dto;

/** 预结算结果（契约 §2.7 /orders/preview）。 */
public record OrderPreviewView(
        long goodsAmountFen,
        long deliveryFeeFen,
        long discountFen,
        long payAmountFen,
        String expectDeliveryTime,
        boolean deliverable,
        long belowMinAmountFen) {
}
