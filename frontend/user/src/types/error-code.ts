/**
 * 与 docs/api-contract.md 中错误码表一一对应的前端枚举。
 * 区间：1xxxx 参数校验 / 2xxxx 认证授权 / 3xxxx 商品店铺 / 4xxxx 订单支付 / 5xxxx 系统
 */
export enum ErrorCode {
  SUCCESS = 0,

  PARAM_INVALID = 10001,
  PHONE_INVALID = 10002,

  UNAUTHORIZED = 20001,
  TOKEN_EXPIRED = 20002,

  DISH_SOLD_OUT = 30001,
  SHOP_CLOSED = 30002,
  CART_CROSS_SHOP = 30003,
  OUT_OF_DELIVERY_RANGE = 30004,
  BELOW_MIN_ORDER = 30005,
  STOCK_NOT_ENOUGH = 30006,

  ORDER_NOT_FOUND = 40001,
  ORDER_STATUS_INVALID = 40002,
  PAY_FAILED = 40003,
  PAY_PROCESSING = 40004,

  SYSTEM_ERROR = 50000,
}

/** 需要清除登录态并引导登录的错误码 */
export const AUTH_ERROR_CODES: number[] = [ErrorCode.UNAUTHORIZED, ErrorCode.TOKEN_EXPIRED]

export function isAuthErrorCode(code: number): boolean {
  return AUTH_ERROR_CODES.includes(code)
}
