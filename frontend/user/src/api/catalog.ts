import { http } from '@/utils/request'
import type { Category, Dish, PageResult, Shop, ShopQuery } from '@/types'

export function getCategories(): Promise<Category[]> {
  return http<Category[]>({ method: 'GET', url: '/categories' })
}

export function getHotKeywords(): Promise<string[]> {
  return http<string[]>({ method: 'GET', url: '/search/hot' })
}

export function getShops(query: ShopQuery = {}): Promise<PageResult<Shop>> {
  return http<PageResult<Shop>>({ method: 'GET', url: '/shops', params: query })
}

export function getShop(shopId: number): Promise<Shop> {
  return http<Shop>({ method: 'GET', url: `/shops/${shopId}` })
}

export function getShopDishes(shopId: number): Promise<Dish[]> {
  return http<Dish[]>({ method: 'GET', url: `/shops/${shopId}/dishes` })
}
