import { describe, expect, it } from 'vitest'
import { login, logout } from './auth'
import { chatWithAssistant } from './ai'
import { getCart } from './cart'
import { getOrders } from './order'
import { getAvailableCoupons } from './promotion'
import { getAddresses } from './address'

/**
 * 契约一致性校验：Mock 数据与 docs/api-contract.md 的字段名、
 * 金额单位（Fen）、分页结构（list / total）保持一致。
 */
describe('接口契约一致性（Mock 数据源）', () => {
  it('金额字段统一以 Fen 结尾且为整数', async () => {
    const result = await getOrders({ pageNum: 1, pageSize: 5 })
    const order = result.list[0]
    expect(typeof order.payAmountFen).toBe('number')
    expect(Number.isInteger(order.payAmountFen)).toBe(true)
    expect(order.items[0].priceFen).toBeGreaterThan(0)
  })

  it('分页返回 list 与 total', async () => {
    const result = await getOrders({ pageNum: 1, pageSize: 5 })
    expect(Array.isArray(result.list)).toBe(true)
    expect(typeof result.total).toBe('number')
    expect(result.pageNum).toBe(1)
    expect(result.pageSize).toBe(5)
  })

  it('购物车按商家维度返回，含起送价与配送费', async () => {
    const cart = await getCart()
    expect(typeof cart.shopId).toBe('number')
    expect(typeof cart.minOrderAmountFen).toBe('number')
    expect(typeof cart.deliveryFeeFen).toBe('number')
    expect(Array.isArray(cart.items)).toBe(true)
  })

  it('优惠券返回门槛、面额与差额', async () => {
    const coupons = await getAvailableCoupons({ amountFen: 1000 })
    expect(coupons.length).toBeGreaterThan(0)
    coupons.forEach((coupon) => {
      expect(typeof coupon.thresholdFen).toBe('number')
      expect(typeof coupon.gapFen).toBe('number')
    })
  })

  it('地址字段与契约一致', async () => {
    const addresses = await getAddresses()
    expect(addresses.length).toBeGreaterThan(0)
    expect(Object.keys(addresses[0]).sort()).toEqual(
      ['building', 'campus', 'detail', 'id', 'isDefault', 'phone', 'receiver', 'tag'].sort(),
    )
  })

  it('登录返回 accessToken 与用户信息', async () => {
    const result = await login({ username: '13800138000', password: '123456' })
    expect(result.accessToken).toBeTruthy()
    expect(result.tokenType).toBe('Bearer')
    expect(result.expiresIn).toBeGreaterThan(0)
    expect(result.user.loggedIn).toBe(true)
    expect(result.user.nickname).toBe('李同学')
  })

  it('密码错误返回认证错误码 20001', async () => {
    await expect(login({ username: '13800138000', password: 'wrong' })).rejects.toMatchObject({
      code: 20001,
    })
  })

  it('登出返回 success', async () => {
    const result = await logout()
    expect(result.success).toBe(true)
  })

  it('AI 助手返回 reply / source / actions', async () => {
    const result = await chatWithAssistant('想喝奶茶，帮我推荐')
    expect(result.source).toBe('mock')
    expect(result.reply).toContain('珍珠奶茶')
    expect(result.actions).toContain('searchDishes')
  })
})
