import { http } from '@/utils/request'
import type { Cart } from '@/types'

export function getCart(): Promise<Cart> {
  return http<Cart>({ method: 'GET', url: '/cart' })
}

export function addCartItem(dishId: number, quantity = 1): Promise<Cart> {
  return http<Cart>({ method: 'POST', url: '/cart/items', data: { dishId, quantity } })
}

export function updateCartItem(dishId: number, quantity: number): Promise<Cart> {
  return http<Cart>({ method: 'PUT', url: `/cart/items/${dishId}`, data: { quantity } })
}

export function removeCartItem(dishId: number): Promise<Cart> {
  return http<Cart>({ method: 'DELETE', url: `/cart/items/${dishId}` })
}

export function clearCart(): Promise<Cart> {
  return http<Cart>({ method: 'DELETE', url: '/cart' })
}
