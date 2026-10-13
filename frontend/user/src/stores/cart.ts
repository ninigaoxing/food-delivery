import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import * as cartApi from '@/api/cart'
import type { Cart } from '@/types'
import { ErrorCode } from '@/types'
import { gapToThreshold, meetsThreshold } from '@/utils/money'
import { BusinessError } from '@/utils/request'

export const emptyCart: Cart = {
  shopId: 0,
  shopName: '',
  minOrderAmountFen: 0,
  deliveryFeeFen: 0,
  items: [],
  goodsAmountFen: 0,
  totalQuantity: 0,
}

export interface CartActionResult {
  ok: boolean
  code?: number
  message?: string
}

export const useCartStore = defineStore(
  'cart',
  () => {
    const cart = ref<Cart>({ ...emptyCart })
    const loading = ref(false)

    async function refresh(): Promise<void> {
      loading.value = true
      try {
        cart.value = await cartApi.getCart()
      } finally {
        loading.value = false
      }
    }

    function toResult(error: unknown): CartActionResult {
      if (error instanceof BusinessError) {
        return { ok: false, code: error.code, message: error.message }
      }
      throw error
    }

    /** 加购：跨商家冲突（30003）交由调用方弹窗确认，不在此处吞掉 */
    async function add(dishId: number, quantity = 1): Promise<CartActionResult> {
      try {
        cart.value = await cartApi.addCartItem(dishId, quantity)
        return { ok: true }
      } catch (error) {
        return toResult(error)
      }
    }

    async function setQuantity(dishId: number, quantity: number): Promise<CartActionResult> {
      try {
        cart.value = await cartApi.updateCartItem(dishId, quantity)
        return { ok: true }
      } catch (error) {
        return toResult(error)
      }
    }

    async function remove(dishId: number): Promise<CartActionResult> {
      try {
        cart.value = await cartApi.removeCartItem(dishId)
        return { ok: true }
      } catch (error) {
        return toResult(error)
      }
    }

    async function clear(): Promise<CartActionResult> {
      try {
        cart.value = await cartApi.clearCart()
        return { ok: true }
      } catch (error) {
        return toResult(error)
      }
    }

    const items = computed(() => cart.value.items)
    const totalQuantity = computed(() => cart.value.totalQuantity)
    const goodsAmountFen = computed(() => cart.value.goodsAmountFen)
    const meetsMinOrder = computed(() =>
      meetsThreshold(cart.value.goodsAmountFen, cart.value.minOrderAmountFen),
    )
    const gapToMinOrderFen = computed(() =>
      gapToThreshold(cart.value.goodsAmountFen, cart.value.minOrderAmountFen),
    )
    const unavailableItems = computed(() => cart.value.items.filter((item) => !item.available))
    const isEmpty = computed(() => cart.value.items.length === 0)

    /** 跨商家加购后清空并重新加购 */
    async function replaceWith(dishId: number, quantity = 1): Promise<CartActionResult> {
      await clear()
      return add(dishId, quantity)
    }

    function isCrossShopError(result: CartActionResult): boolean {
      return !result.ok && result.code === ErrorCode.CART_CROSS_SHOP
    }

    return {
      cart,
      loading,
      items,
      totalQuantity,
      goodsAmountFen,
      meetsMinOrder,
      gapToMinOrderFen,
      unavailableItems,
      isEmpty,
      refresh,
      add,
      setQuantity,
      remove,
      clear,
      replaceWith,
      isCrossShopError,
    }
  },
  {
    persist: true,
  },
)
