import { describe, expect, it } from 'vitest'
import { buildTimeline, canSubmitOrder, statusActions, tabIncludes, validateRemark } from './order'

describe('statusActions', () => {
  it('待支付订单可支付与取消', () => {
    expect(statusActions('PENDING_PAY')).toEqual(['pay', 'cancel'])
  })

  it('已完成订单不提供取消入口', () => {
    expect(statusActions('COMPLETED')).not.toContain('cancel')
    expect(statusActions('COMPLETED')).toContain('reorder')
  })

  it('配送中订单可确认收货与联系骑手', () => {
    expect(statusActions('DELIVERING')).toEqual(['confirm', 'contactRider', 'afterSale'])
  })
})

describe('tabIncludes', () => {
  it('进行中包含全部未完成状态', () => {
    expect(tabIncludes('ONGOING', 'PENDING_ACCEPT')).toBe(true)
    expect(tabIncludes('ONGOING', 'DELIVERING')).toBe(true)
    expect(tabIncludes('ONGOING', 'COMPLETED')).toBe(false)
  })

  it('全部包含任意状态', () => {
    expect(tabIncludes('ALL', 'CANCELED')).toBe(true)
  })
})

describe('canSubmitOrder', () => {
  const base = {
    addressId: 1,
    meetsMinOrder: true,
    itemCount: 2,
    unavailableCount: 0,
    submitting: false,
  }

  it('条件齐全时可提交', () => {
    expect(canSubmitOrder(base)).toBe(true)
  })

  it('提交中不可重复提交', () => {
    expect(canSubmitOrder({ ...base, submitting: true })).toBe(false)
  })

  it('无地址 / 未达起送价 / 空车 / 有失效商品时不可提交', () => {
    expect(canSubmitOrder({ ...base, addressId: 0 })).toBe(false)
    expect(canSubmitOrder({ ...base, meetsMinOrder: false })).toBe(false)
    expect(canSubmitOrder({ ...base, itemCount: 0 })).toBe(false)
    expect(canSubmitOrder({ ...base, unavailableCount: 1 })).toBe(false)
  })
})

describe('validateRemark', () => {
  it('50 字以内通过，超长不通过', () => {
    expect(validateRemark('不要香菜')).toBe(true)
    expect(validateRemark('a'.repeat(51))).toBe(false)
  })
})

describe('buildTimeline', () => {
  it('待接单订单高亮第二个节点', () => {
    const timeline = buildTimeline('PENDING_ACCEPT', '2026-10-13 11:00:00')
    expect(timeline).toHaveLength(5)
    expect(timeline[1].current).toBe(true)
    expect(timeline[1].time).toBeNull()
    expect(timeline[0].time).toBe('2026-10-13 11:00:00')
  })

  it('已取消订单只保留下单与取消两个节点', () => {
    const timeline = buildTimeline('CANCELED', '2026-10-13 11:00:00', {
      CANCELED: '2026-10-13 11:10:00',
    })
    expect(timeline).toHaveLength(2)
    expect(timeline[1].title).toBe('订单取消')
    expect(timeline[1].current).toBe(true)
  })
})
