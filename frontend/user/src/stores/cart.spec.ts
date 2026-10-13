import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useCartStore, type CartActionResult } from './cart'
import * as cartApi from '@/api/cart'
import type { Cart } from '@/types'
import { ErrorCode } from '@/types'
import { BusinessError } from '@/utils/request'

vi.mock('@/api/cart', () => ({
  getCart: vi.fn(),
  addCartItem: vi.fn(),
  updateCartItem: vi.fn(),
  removeCartItem: vi.fn(),
  clearCart: vi.fn(),
}))

function cartOf(goodsAmountFen: number, minOrderAmountFen = 2000): Cart {
  return {
    shopId: 1,
    shopName: '一食堂麻辣香锅（紫荆店）',
    minOrderAmountFen,
    deliveryFeeFen: 300,
    items: [
      {
        dishId: 101,
        dishName: '麻辣香锅',
        imageUrl: '',
        priceFen: goodsAmountFen,
        quantity: 1,
        specText: '',
        available: true,
      },
    ],
    goodsAmountFen,
    totalQuantity: 1,
  }
}

describe('cart store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('refresh 后同步购物车与金额', async () => {
    vi.mocked(cartApi.getCart).mockResolvedValue(cartOf(2800))
    const store = useCartStore()
    await store.refresh()
    expect(store.goodsAmountFen).toBe(2800)
    expect(store.meetsMinOrder).toBe(true)
  })

  it('未达起送价时给出差额', async () => {
    vi.mocked(cartApi.getCart).mockResolvedValue(cartOf(1200))
    const store = useCartStore()
    await store.refresh()
    expect(store.meetsMinOrder).toBe(false)
    expect(store.gapToMinOrderFen).toBe(800)
  })

  it('加购成功更新购物车', async () => {
    vi.mocked(cartApi.addCartItem).mockResolvedValue(cartOf(2800))
    const store = useCartStore()
    const result: CartActionResult = await store.add(101, 1)
    expect(result.ok).toBe(true)
    expect(store.totalQuantity).toBe(1)
  })

  it('跨商家加购返回 30003 并交给调用方确认', async () => {
    vi.mocked(cartApi.addCartItem).mockRejectedValue(
      new BusinessError(ErrorCode.CART_CROSS_SHOP, '购物车中有其他商家的商品'),
    )
    const store = useCartStore()
    const result = await store.add(201, 1)
    expect(result.ok).toBe(false)
    expect(store.isCrossShopError(result)).toBe(true)
  })

  it('确认后清空原购物车再加购', async () => {
    vi.mocked(cartApi.clearCart).mockResolvedValue(cartOf(0))
    vi.mocked(cartApi.addCartItem).mockResolvedValue(cartOf(1200))
    const store = useCartStore()
    const result = await store.replaceWith(201, 1)
    expect(result.ok).toBe(true)
    expect(cartApi.clearCart).toHaveBeenCalledTimes(1)
    expect(cartApi.addCartItem).toHaveBeenCalledWith(201, 1)
  })

  it('数量改为 0 视为移除', async () => {
    vi.mocked(cartApi.updateCartItem).mockResolvedValue({ ...cartOf(0), items: [], totalQuantity: 0 })
    const store = useCartStore()
    await store.setQuantity(101, 0)
    expect(cartApi.updateCartItem).toHaveBeenCalledWith(101, 0)
    expect(store.isEmpty).toBe(true)
  })

  it('失效菜品被单独识别，不允许结算', async () => {
    const cart = cartOf(2800)
    cart.items[0].available = false
    vi.mocked(cartApi.getCart).mockResolvedValue(cart)
    const store = useCartStore()
    await store.refresh()
    expect(store.unavailableItems).toHaveLength(1)
  })
})
