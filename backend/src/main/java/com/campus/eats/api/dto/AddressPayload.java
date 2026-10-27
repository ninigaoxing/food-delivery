package com.campus.eats.api.dto;

/** 地址新增 / 编辑入参（契约 §2.6）。 */
public record AddressPayload(
        String receiver,
        String phone,
        String campus,
        String building,
        String detail,
        String tag,
        Boolean isDefault) {
}
