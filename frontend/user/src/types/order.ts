import type { Address } from './address'

export type OrderStatus =
  | 'PENDING_PAY'
  | 'PENDING_ACCEPT'
  | 'ACCEPTED'
  | 'DELIVERING'
  | 'COMPLETED'
  | 'CANCELED'

/** 列表与详情共用的状态分栏口径 */
export type OrderTabKey = 'ALL' | 'ONGOING' | 'COMPLETED' | 'CANCELED'

export interface OrderItem {
  dishId: number
  dishName: string
  imageUrl: string
  priceFen: number
  quantity: number
  specText: string
}

export interface Rider {
  name: string
  phone: string
  avatarUrl: string
}

export interface TimelineNode {
  status: string
  title: string
  time: string | null
  current: boolean
}

export interface Order {
  orderNo: string
  shopId: number
  shopName: string
  logoUrl: string
  status: OrderStatus
  statusText: string
  items: OrderItem[]
  goodsAmountFen: number
  deliveryFeeFen: number
  discountFen: number
  payAmountFen: number
  payMethod: string
  createTime: string
  expectDeliveryTime: string
  address: Address
  rider: Rider | null
  remark: string
  actions: string[]
  timeline: TimelineNode[]
}

export interface OrderPreview {
  goodsAmountFen: number
  deliveryFeeFen: number
  discountFen: number
  payAmountFen: number
  expectDeliveryTime: string
  deliverable: boolean
  belowMinAmountFen: number
}

export interface OrderSubmitPayload {
  shopId: number
  addressId: number
  couponId: number | null
  payMethod: string
  remark: string
  expectDeliveryTime: string
  items: { dishId: number; quantity: number }[]
}

export type PayResultStatus = 'SUCCESS' | 'FAILED' | 'PROCESSING'

export interface PayResult {
  status: PayResultStatus
  message: string
}
