package com.campus.eats.api.dto;

/** 下单商品行入参。 */
public record OrderLineRequest(long dishId, int quantity) {
}
