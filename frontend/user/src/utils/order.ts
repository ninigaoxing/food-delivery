import type { OrderStatus, OrderTabKey, TimelineNode } from '@/types'

export const ORDER_STATUS_TEXT: Record<OrderStatus, string> = {
  PENDING_PAY: '待支付',
  PENDING_ACCEPT: '待接单',
  ACCEPTED: '商家已接单',
  DELIVERING: '配送中',
  COMPLETED: '已完成',
  CANCELED: '已取消',
}

/** 每个状态允许的操作，前端据此渲染按钮，后端据此校验 */
export function statusActions(status: OrderStatus): string[] {
  switch (status) {
    case 'PENDING_PAY':
      return ['pay', 'cancel']
    case 'PENDING_ACCEPT':
      return ['cancel', 'contactShop']
    case 'ACCEPTED':
      return ['contactShop', 'remind']
    case 'DELIVERING':
      return ['confirm', 'contactRider', 'afterSale']
    case 'COMPLETED':
      return ['reorder', 'review', 'delete']
    case 'CANCELED':
      return ['reorder', 'delete']
    default:
      return []
  }
}

/** 状态 Tab 与订单状态的归属关系 */
export function tabIncludes(tab: OrderTabKey, status: OrderStatus): boolean {
  switch (tab) {
    case 'ONGOING':
      return ['PENDING_PAY', 'PENDING_ACCEPT', 'ACCEPTED', 'DELIVERING'].includes(status)
    case 'COMPLETED':
      return status === 'COMPLETED'
    case 'CANCELED':
      return status === 'CANCELED'
    case 'ALL':
    default:
      return true
  }
}

/** 结算前置条件：有地址、达起送价、有商品、无失效商品且未在提交中（防重复提交） */
export function canSubmitOrder(state: {
  addressId: number
  meetsMinOrder: boolean
  itemCount: number
  unavailableCount: number
  submitting: boolean
}): boolean {
  return (
    state.addressId > 0 &&
    state.meetsMinOrder &&
    state.itemCount > 0 &&
    state.unavailableCount === 0 &&
    !state.submitting
  )
}

/** 备注长度校验：超长时不得截断后静默提交 */
export function validateRemark(remark: string, maxLength = 50): boolean {
  return remark.trim().length <= maxLength
}

/** 配送进度时间轴：下单成功 → 商家接单 → 骑手接单 → 骑手取餐 → 送达 */
export function buildTimeline(
  status: OrderStatus,
  createTime: string,
  times: Partial<Record<string, string>> = {},
): TimelineNode[] {
  const nodes = [
    { status: 'CREATED', title: '下单成功' },
    { status: 'ACCEPTED', title: '商家接单' },
    { status: 'RIDER_ACCEPTED', title: '骑手接单' },
    { status: 'RIDER_PICKED', title: '骑手取餐' },
    { status: 'DELIVERED', title: '送达' },
  ]

  if (status === 'CANCELED') {
    return [
      { status: 'CREATED', title: '下单成功', time: createTime, current: false },
      { status: 'CANCELED', title: '订单取消', time: times.CANCELED ?? null, current: true },
    ]
  }

  const reached: Record<OrderStatus, number> = {
    PENDING_PAY: 0,
    PENDING_ACCEPT: 1,
    ACCEPTED: 2,
    DELIVERING: 3,
    COMPLETED: 4,
    CANCELED: 0,
  }
  const currentIndex = reached[status]

  return nodes.map((node, index) => ({
    ...node,
    time: index === 0 ? createTime : (times[node.status] ?? null),
    current: index === currentIndex,
  }))
}
