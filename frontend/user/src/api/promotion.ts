import { http } from '@/utils/request'
import type { Coupon, FlashSale, Promotion } from '@/types'

export function getBanners(): Promise<Promotion[]> {
  return http<Promotion[]>({ method: 'GET', url: '/promotions/banners' })
}

export function getFlashSales(): Promise<FlashSale[]> {
  return http<FlashSale[]>({ method: 'GET', url: '/promotions/flash-sales' })
}

export function claimPromotion(promotionId: number): Promise<{ claimed: boolean }> {
  return http<{ claimed: boolean }>({ method: 'POST', url: `/promotions/${promotionId}/claim` })
}

export function getAvailableCoupons(params: {
  shopId?: number
  amountFen?: number
}): Promise<Coupon[]> {
  return http<Coupon[]>({ method: 'GET', url: '/coupons/available', params })
}

export function claimCoupon(couponId: number): Promise<{ claimed: boolean }> {
  return http<{ claimed: boolean }>({ method: 'POST', url: `/coupons/${couponId}/claim` })
}
