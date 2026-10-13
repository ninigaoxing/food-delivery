import { describe, expect, it } from 'vitest'
import {
  calcPayAmount,
  fenToYuan,
  formatYuan,
  gapToThreshold,
  meetsThreshold,
  sumFen,
  yuanToFen,
} from './money'

describe('fenToYuan', () => {
  it('整元不带小数', () => {
    expect(fenToYuan(1500)).toBe('15')
  })

  it('非整元保留两位以内小数', () => {
    expect(fenToYuan(355)).toBe('3.55')
    expect(fenToYuan(350)).toBe('3.5')
  })

  it('零与负数', () => {
    expect(fenToYuan(0)).toBe('0')
    expect(fenToYuan(-500)).toBe('-5')
  })
})

describe('formatYuan', () => {
  it('默认带货币符号', () => {
    expect(formatYuan(1500)).toBe('¥15')
    expect(formatYuan(1500, false)).toBe('15')
  })
})

describe('sumFen', () => {
  it('按数量累加单价，结果为整数分', () => {
    expect(sumFen([{ priceFen: 1999, quantity: 3 }, { priceFen: 1, quantity: 1 }])).toBe(5998)
  })

  it('浮点边界不被击穿', () => {
    expect(sumFen([{ priceFen: 1, quantity: 3 }])).toBe(3)
  })
})

describe('起送价与满减门槛', () => {
  it('整数比较判定是否达到门槛', () => {
    expect(meetsThreshold(2000, 2000)).toBe(true)
    expect(meetsThreshold(1999, 2000)).toBe(false)
  })

  it('计算差额且不低于零', () => {
    expect(gapToThreshold(1200, 2000)).toBe(800)
    expect(gapToThreshold(2500, 2000)).toBe(0)
  })
})

describe('calcPayAmount', () => {
  it('实付 = 小计 + 配送费 − 优惠', () => {
    expect(calcPayAmount(3200, 300, 500)).toBe(3000)
  })

  it('优惠超额时实付为 0，不出现负数', () => {
    expect(calcPayAmount(1000, 0, 5000)).toBe(0)
  })
})

describe('yuanToFen', () => {
  it('合法输入转整数分', () => {
    expect(yuanToFen('15')).toBe(1500)
    expect(yuanToFen('15.5')).toBe(1550)
  })

  it('非法输入返回 0', () => {
    expect(yuanToFen('abc')).toBe(0)
    expect(yuanToFen('15.005')).toBe(0)
  })
})
