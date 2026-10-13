import { http } from '@/utils/request'
import type {
  Order,
  OrderPreview,
  OrderSubmitPayload,
  OrderTabKey,
  PageResult,
  PayResult,
} from '@/types'

export function previewOrder(payload: {
  shopId: number
  addressId: number
  couponId: number | null
  items: { dishId: number; quantity: number }[]
}): Promise<OrderPreview> {
  return http<OrderPreview>({ method: 'POST', url: '/orders/preview', data: payload })
}

export function submitOrder(
  payload: OrderSubmitPayload,
): Promise<{ orderNo: string; payAmountFen: number }> {
  return http<{ orderNo: string; payAmountFen: number }>({ method: 'POST', url: '/orders', data: payload })
}

export function payOrder(orderNo: string, mock?: string): Promise<PayResult> {
  return http<PayResult>({ method: 'POST', url: `/orders/${orderNo}/pay`, data: { mock } })
}

export function getOrders(params: {
  status?: OrderTabKey
  pageNum?: number
  pageSize?: number
}): Promise<PageResult<Order>> {
  return http<PageResult<Order>>({ method: 'GET', url: '/orders', params })
}

export function getOrder(orderNo: string): Promise<Order> {
  return http<Order>({ method: 'GET', url: `/orders/${orderNo}` })
}

export function cancelOrder(orderNo: string): Promise<Order> {
  return http<Order>({ method: 'POST', url: `/orders/${orderNo}/cancel` })
}

export function confirmOrder(orderNo: string): Promise<Order> {
  return http<Order>({ method: 'POST', url: `/orders/${orderNo}/confirm` })
}

export function deleteOrder(orderNo: string): Promise<{ success: boolean }> {
  return http<{ success: boolean }>({ method: 'DELETE', url: `/orders/${orderNo}` })
}
