/**
 * 金额工具：全站金额以「分」为单位的整数参与计算与传输，仅在渲染时格式化为元。
 * 禁止用浮点 number 做金额累加与比较，否则满减门槛、起送价校验会被边界值击穿。
 */

/** 分转元的展示字符串（整数运算，无浮点误差）：1500 -> "15"，355 -> "3.55" */
export function fenToYuan(fen: number): string {
  const safeFen = Number.isFinite(fen) ? Math.trunc(fen) : 0
  const negative = safeFen < 0
  const abs = Math.abs(safeFen)
  const yuan = Math.trunc(abs / 100)
  const cents = abs % 100
  const text = cents === 0 ? `${yuan}` : `${yuan}.${String(cents).padStart(2, '0').replace(/0$/, '')}`
  return negative ? `-${text}` : text
}

/** 带货币符号的展示：1500 -> "¥15" */
export function formatYuan(fen: number, withSymbol = true): string {
  const text = fenToYuan(fen)
  return withSymbol ? `¥${text}` : text
}

/** 商品小计：数量 × 单价，全部为整数分 */
export function sumFen(items: { priceFen: number; quantity: number }[]): number {
  return items.reduce((total, item) => total + Math.trunc(item.priceFen) * Math.trunc(item.quantity), 0)
}

/** 是否达到门槛（起送价 / 满减）：整数比较 */
export function meetsThreshold(amountFen: number, thresholdFen: number): boolean {
  return Math.trunc(amountFen) >= Math.trunc(thresholdFen)
}

/** 距门槛还差多少分；已达门槛返回 0 */
export function gapToThreshold(amountFen: number, thresholdFen: number): number {
  return Math.max(0, Math.trunc(thresholdFen) - Math.trunc(amountFen))
}

/** 实付 = 商品小计 + 配送费 − 优惠，且不为负数 */
export function calcPayAmount(goodsAmountFen: number, deliveryFeeFen: number, discountFen: number): number {
  return Math.max(0, Math.trunc(goodsAmountFen) + Math.trunc(deliveryFeeFen) - Math.trunc(discountFen))
}

/** 表单输入的元转为分（仅用于用户输入边界，计算结果仍为整数分） */
export function yuanToFen(yuan: string | number): number {
  const text = String(yuan).trim()
  if (!/^\d+(\.\d{1,2})?$/.test(text)) return 0
  const [intPart, decimalPart = ''] = text.split('.')
  return Number(intPart) * 100 + Number(decimalPart.padEnd(2, '0'))
}
