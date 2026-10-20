package com.campus.eats.constant;

/**
 * 统一错误码（契约 §1.2 与 {@code frontend/user/src/types/error-code.ts} 一一对应）。
 *
 * <p>区间约定：1xxxx 参数/校验；2xxxx 认证授权；3xxxx 商品/店铺/购物车；4xxxx 订单/支付；
 * 5xxxx 系统异常。新增错误码必须同批更新契约文档与前端枚举。</p>
 */
public enum ErrorCode {

    SUCCESS(0, "ok"),

    /** 参数/校验失败区间 */
    PARAM_INVALID(10001, "参数不合法"),
    PHONE_INVALID(10002, "手机号格式不正确"),

    /** 认证授权区间 */
    UNAUTHORIZED(20001, "未登录或登录已失效"),
    TOKEN_EXPIRED(20002, "登录令牌已失效"),

    /** 商品/店铺/购物车区间 */
    DISH_SOLD_OUT(30001, "菜品已售罄"),
    SHOP_CLOSED(30002, "商家已打烊"),
    CART_CROSS_SHOP(30003, "购物车中已有其他商家的商品"),
    OUT_OF_DELIVERY_RANGE(30004, "超出配送范围"),
    BELOW_MIN_ORDER(30005, "未达到起送价"),
    STOCK_NOT_ENOUGH(30006, "库存不足"),

    /** 订单/支付区间 */
    ORDER_NOT_FOUND(40001, "订单不存在"),
    ORDER_STATUS_INVALID(40002, "订单状态不允许该操作"),
    PAY_FAILED(40003, "支付失败"),
    PAY_PROCESSING(40004, "支付处理中"),

    /** 系统异常区间 */
    SYSTEM_ERROR(50000, "系统繁忙，请稍后重试");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    /**
     * 按码值反查枚举，未登记返回 {@link #SYSTEM_ERROR}（前端同样按未知错误兜底）。
     */
    public static ErrorCode fromCode(int code) {
        for (ErrorCode value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        return SYSTEM_ERROR;
    }
}
