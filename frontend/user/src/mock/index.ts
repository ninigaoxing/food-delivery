import type { AxiosAdapter, AxiosResponse, InternalAxiosRequestConfig } from 'axios'
import type { Address, Cart, Order, OrderStatus, Result } from '@/types'
import { ErrorCode } from '@/types'
import { calcPayAmount, sumFen } from '@/utils/money'
import { buildTimeline, ORDER_STATUS_TEXT, statusActions, tabIncludes } from '@/utils/order'
import * as db from './data'

type Ctx = {
  params: Record<string, string | number | boolean | undefined>
  body: Record<string, unknown>
  match: RegExpMatchArray
}

type Handler = (ctx: Ctx) => Result<unknown> | unknown

interface Route {
  method: string
  pattern: RegExp
  handler: Handler
}

function ok<T>(data: T): Result<T> {
  return { code: ErrorCode.SUCCESS, message: 'ok', data }
}

function fail(code: number, message: string): Result<null> {
  return { code, message, data: null }
}

function paginate<T>(list: T[], params: Ctx['params']) {
  const pageNum = Number(params.pageNum ?? 1)
  const pageSize = Number(params.pageSize ?? 10)
  const start = (pageNum - 1) * pageSize
  return { list: list.slice(start, start + pageSize), total: list.length, pageNum, pageSize }
}

function buildCart(): Cart {
  const shop = db.shops.find((item) => item.id === db.cartState.shopId)
  const items = db.cartState.items.map((entry) => {
    const dish = db.dishes.find((item) => item.id === entry.dishId)
    return {
      dishId: entry.dishId,
      dishName: dish?.name ?? '已下架菜品',
      imageUrl: dish?.imageUrl ?? '',
      priceFen: dish?.priceFen ?? 0,
      quantity: entry.quantity,
      specText: dish?.description ?? '',
      available: Boolean(dish) && !dish?.soldOut,
    }
  })
  return {
    shopId: shop?.id ?? 0,
    shopName: shop?.name ?? '',
    minOrderAmountFen: shop?.minOrderAmountFen ?? 0,
    deliveryFeeFen: shop?.deliveryFeeFen ?? 0,
    items,
    goodsAmountFen: sumFen(items),
    totalQuantity: items.reduce((total, item) => total + item.quantity, 0),
  }
}

function findDish(dishId: number) {
  return db.dishes.find((item) => item.id === Number(dishId))
}

function nextId(list: { id: number }[]): number {
  return list.reduce((max, item) => Math.max(max, item.id), 0) + 1
}

function createOrderNo(): string {
  const date = new Date()
  const pad = (value: number) => String(value).padStart(2, '0')
  return `CE${date.getFullYear()}${pad(date.getMonth() + 1)}${pad(date.getDate())}${pad(date.getHours())}${pad(date.getMinutes())}${String(db.orders.length + 1).padStart(4, '0')}`
}

function couponDiscount(couponId: number | null, goodsAmountFen: number): number {
  if (!couponId) return 0
  const coupon = db.coupons.find((item) => item.id === Number(couponId))
  if (!coupon || goodsAmountFen < coupon.thresholdFen) return 0
  return coupon.discountFen
}

const routes: Route[] = [
  { method: 'get', pattern: /^\/categories$/, handler: () => ok(db.categories) },
  { method: 'get', pattern: /^\/search\/hot$/, handler: () => ok(db.hotKeywords) },

  {
    method: 'get',
    pattern: /^\/shops$/,
    handler: ({ params }) => {
      const keyword = String(params.keyword ?? '').trim()
      const categoryId = params.categoryId ? Number(params.categoryId) : 0
      const sort = String(params.sort ?? 'recommend')
      let list = [...db.shops]

      if (keyword) {
        list = list.filter((shop) => {
          const dishHit = db.dishes.some(
            (dish) => dish.shopId === shop.id && dish.name.includes(keyword),
          )
          return shop.name.includes(keyword) || dishHit
        })
      }
      if (categoryId && categoryId !== 10) {
        list = list.filter((shop) => shop.categoryId === categoryId)
      }
      if (params.minRating) {
        list = list.filter((shop) => shop.rating >= Number(params.minRating))
      }
      if (params.maxDeliveryFeeFen !== undefined) {
        list = list.filter((shop) => shop.deliveryFeeFen <= Number(params.maxDeliveryFeeFen))
      }
      if (params.hasPromotion) {
        list = list.filter((shop) => shop.promotions.length > 0)
      }
      if (sort === 'sales') list.sort((a, b) => b.monthlySales - a.monthlySales)
      if (sort === 'rating') list.sort((a, b) => b.rating - a.rating)
      if (sort === 'distance') list.sort((a, b) => a.distanceMeter - b.distanceMeter)

      return ok(paginate(list, params))
    },
  },
  {
    method: 'get',
    pattern: /^\/shops\/(\d+)$/,
    handler: ({ match }) => {
      const shop = db.shops.find((item) => item.id === Number(match[1]))
      return shop ? ok(shop) : fail(ErrorCode.SYSTEM_ERROR, '商家不存在')
    },
  },
  {
    method: 'get',
    pattern: /^\/shops\/(\d+)\/dishes$/,
    handler: ({ match }) =>
      ok(db.dishes.filter((dish) => dish.shopId === Number(match[1]))),
  },

  { method: 'get', pattern: /^\/promotions\/banners$/, handler: () => ok(db.promotions) },
  { method: 'get', pattern: /^\/promotions\/flash-sales$/, handler: () => ok(db.flashSales) },
  {
    method: 'post',
    pattern: /^\/promotions\/(\d+)\/claim$/,
    handler: ({ match }) => {
      const promotion = db.promotions.find((item) => item.id === Number(match[1]))
      if (!promotion) return fail(ErrorCode.PARAM_INVALID, '活动不存在')
      if (promotion.claimed) return fail(ErrorCode.PARAM_INVALID, '该活动已领取')
      promotion.claimed = true
      return ok({ claimed: true })
    },
  },

  { method: 'get', pattern: /^\/cart$/, handler: () => ok(buildCart()) },
  {
    method: 'post',
    pattern: /^\/cart\/items$/,
    handler: ({ body }) => {
      const dish = findDish(Number(body.dishId))
      const quantity = Number(body.quantity ?? 1)
      if (!dish) return fail(ErrorCode.PARAM_INVALID, '菜品不存在')
      if (dish.soldOut) return fail(ErrorCode.DISH_SOLD_OUT, '该菜品已售罄')
      if (db.cartState.shopId && db.cartState.shopId !== dish.shopId) {
        return fail(ErrorCode.CART_CROSS_SHOP, '购物车中有其他商家的商品')
      }
      const exist = db.cartState.items.find((item) => item.dishId === dish.id)
      const nextQuantity = (exist?.quantity ?? 0) + quantity
      if (nextQuantity > dish.stock) return fail(ErrorCode.STOCK_NOT_ENOUGH, '库存不足')
      if (exist) exist.quantity = nextQuantity
      else db.cartState.items.push({ dishId: dish.id, quantity })
      db.cartState.shopId = dish.shopId
      db.persistCartState()
      return ok(buildCart())
    },
  },
  {
    method: 'put',
    pattern: /^\/cart\/items\/(\d+)$/,
    handler: ({ body, match }) => {
      const dishId = Number(match[1])
      const quantity = Number(body.quantity ?? 0)
      const index = db.cartState.items.findIndex((item) => item.dishId === dishId)
      if (index < 0) return ok(buildCart())
      if (quantity <= 0) {
        db.cartState.items.splice(index, 1)
      } else {
        const dish = findDish(dishId)
        if (dish && quantity > dish.stock) return fail(ErrorCode.STOCK_NOT_ENOUGH, '库存不足')
        db.cartState.items[index].quantity = quantity
      }
      if (db.cartState.items.length === 0) db.cartState.shopId = 0
      db.persistCartState()
      return ok(buildCart())
    },
  },
  {
    method: 'delete',
    pattern: /^\/cart\/items\/(\d+)$/,
    handler: ({ match }) => {
      const dishId = Number(match[1])
      db.cartState.items = db.cartState.items.filter((item) => item.dishId !== dishId)
      if (db.cartState.items.length === 0) db.cartState.shopId = 0
      db.persistCartState()
      return ok(buildCart())
    },
  },
  {
    method: 'delete',
    pattern: /^\/cart$/,
    handler: () => {
      db.cartState.items = []
      db.cartState.shopId = 0
      db.persistCartState()
      return ok(buildCart())
    },
  },

  {
    method: 'get',
    pattern: /^\/coupons\/available$/,
    handler: ({ params }) => {
      const amountFen = Number(params.amountFen ?? 0)
      return ok(
        db.coupons.map((coupon) => ({
          ...coupon,
          available: amountFen >= coupon.thresholdFen,
          gapFen: Math.max(0, coupon.thresholdFen - amountFen),
        })),
      )
    },
  },
  {
    method: 'post',
    pattern: /^\/coupons\/(\d+)\/claim$/,
    handler: () => ok({ claimed: true }),
  },

  { method: 'get', pattern: /^\/addresses$/, handler: () => ok(db.addresses) },
  {
    method: 'post',
    pattern: /^\/addresses$/,
    handler: ({ body }) => {
      const address: Address = {
        id: nextId(db.addresses),
        receiver: String(body.receiver ?? ''),
        phone: String(body.phone ?? ''),
        campus: String(body.campus ?? ''),
        building: String(body.building ?? ''),
        detail: String(body.detail ?? ''),
        tag: String(body.tag ?? '其他'),
        isDefault: Boolean(body.isDefault),
      }
      if (!/^1\d{10}$/.test(address.phone)) {
        return fail(ErrorCode.PHONE_INVALID, '请输入正确的手机号')
      }
      if (!address.receiver || !address.building || !address.detail) {
        return fail(ErrorCode.PARAM_INVALID, '请填写完整的收货信息')
      }
      if (address.isDefault) db.addresses.forEach((item) => (item.isDefault = false))
      db.addresses.push(address)
      return ok(address)
    },
  },
  {
    method: 'put',
    pattern: /^\/addresses\/(\d+)$/,
    handler: ({ body, match }) => {
      const address = db.addresses.find((item) => item.id === Number(match[1]))
      if (!address) return fail(ErrorCode.PARAM_INVALID, '地址不存在')
      const phone = String(body.phone ?? address.phone)
      if (!/^1\d{10}$/.test(phone)) return fail(ErrorCode.PHONE_INVALID, '请输入正确的手机号')
      Object.assign(address, {
        receiver: String(body.receiver ?? address.receiver),
        phone,
        campus: String(body.campus ?? address.campus),
        building: String(body.building ?? address.building),
        detail: String(body.detail ?? address.detail),
        tag: String(body.tag ?? address.tag),
      })
      if (body.isDefault) {
        db.addresses.forEach((item) => (item.isDefault = item.id === address.id))
      }
      return ok(address)
    },
  },
  {
    method: 'delete',
    pattern: /^\/addresses\/(\d+)$/,
    handler: ({ match }) => {
      const index = db.addresses.findIndex((item) => item.id === Number(match[1]))
      if (index < 0) return fail(ErrorCode.PARAM_INVALID, '地址不存在')
      const [removed] = db.addresses.splice(index, 1)
      // 保证「有地址但无默认」不会出现
      if (removed.isDefault && db.addresses.length > 0) db.addresses[0].isDefault = true
      return ok({ success: true })
    },
  },
  {
    method: 'put',
    pattern: /^\/addresses\/(\d+)\/default$/,
    handler: ({ match }) => {
      const target = db.addresses.find((item) => item.id === Number(match[1]))
      if (!target) return fail(ErrorCode.PARAM_INVALID, '地址不存在')
      db.addresses.forEach((item) => (item.isDefault = item.id === target.id))
      return ok(target)
    },
  },

  {
    method: 'post',
    pattern: /^\/orders\/preview$/,
    handler: ({ body }) => {
      const shop = db.shops.find((item) => item.id === Number(body.shopId))
      const address = db.addresses.find((item) => item.id === Number(body.addressId))
      const items = (body.items as { dishId: number; quantity: number }[] | undefined) ?? []
      const goodsAmountFen = items.reduce((total, item) => {
        const dish = findDish(item.dishId)
        return total + (dish?.priceFen ?? 0) * item.quantity
      }, 0)
      const deliveryFeeFen = shop?.deliveryFeeFen ?? 0
      const discountFen = couponDiscount(Number(body.couponId ?? 0) || null, goodsAmountFen)
      const belowMinAmountFen = Math.max(0, (shop?.minOrderAmountFen ?? 0) - goodsAmountFen)
      return ok({
        goodsAmountFen,
        deliveryFeeFen,
        discountFen,
        payAmountFen: calcPayAmount(goodsAmountFen, deliveryFeeFen, discountFen),
        expectDeliveryTime: db.timeText(shop?.deliveryMinutes ?? 30),
        deliverable: Boolean(address),
        belowMinAmountFen,
      })
    },
  },
  {
    method: 'post',
    pattern: /^\/orders$/,
    handler: ({ body }) => {
      const shopId = Number(body.shopId)
      const shop = db.shops.find((item) => item.id === shopId)
      const address =
        db.addresses.find((item) => item.id === Number(body.addressId)) ?? db.addresses[0]
      if (!shop) return fail(ErrorCode.PARAM_INVALID, '商家不存在')
      if (!address) return fail(ErrorCode.PARAM_INVALID, '请先添加收货地址')

      const items = ((body.items as { dishId: number; quantity: number }[] | undefined) ?? []).map(
        (item) => {
          const dish = findDish(item.dishId)
          return {
            dishId: item.dishId,
            dishName: dish?.name ?? '',
            imageUrl: dish?.imageUrl ?? '',
            priceFen: dish?.priceFen ?? 0,
            quantity: item.quantity,
            specText: dish?.description ?? '',
          }
        },
      )
      const goodsAmountFen = sumFen(items)
      if (goodsAmountFen < shop.minOrderAmountFen) {
        return fail(ErrorCode.BELOW_MIN_ORDER, `未达到起送价 ¥${shop.minOrderAmountFen / 100}`)
      }
      const discountFen = couponDiscount(Number(body.couponId ?? 0) || null, goodsAmountFen)
      const createTime = db.timeText(0)
      const status: OrderStatus = 'PENDING_PAY'
      const order: Order = {
        orderNo: createOrderNo(),
        shopId: shop.id,
        shopName: shop.name,
        logoUrl: shop.logoUrl,
        status,
        statusText: ORDER_STATUS_TEXT[status],
        items,
        goodsAmountFen,
        deliveryFeeFen: shop.deliveryFeeFen,
        discountFen,
        payAmountFen: calcPayAmount(goodsAmountFen, shop.deliveryFeeFen, discountFen),
        payMethod: String(body.payMethod ?? '微信支付'),
        createTime,
        expectDeliveryTime: String(body.expectDeliveryTime ?? db.timeText(shop.deliveryMinutes)),
        address,
        rider: null,
        remark: String(body.remark ?? ''),
        actions: statusActions(status),
        timeline: buildTimeline(status, createTime),
      }
      db.orders.unshift(order)
      db.cartState.items = []
      db.cartState.shopId = 0
      db.persistCartState()
      return ok({ orderNo: order.orderNo, payAmountFen: order.payAmountFen })
    },
  },
  {
    method: 'post',
    pattern: /^\/orders\/([^/]+)\/pay$/,
    handler: ({ body, match }) => {
      const order = db.orders.find((item) => item.orderNo === match[1])
      if (!order) return fail(ErrorCode.ORDER_NOT_FOUND, '订单不存在')
      const mock = String(body?.mock ?? '')
      if (mock === 'failed') return ok({ status: 'FAILED', message: '支付失败，未产生扣款' })
      if (mock === 'processing') return ok({ status: 'PROCESSING', message: '支付处理中' })
      order.status = 'PENDING_ACCEPT'
      order.statusText = ORDER_STATUS_TEXT[order.status]
      order.actions = statusActions(order.status)
      order.timeline = buildTimeline(order.status, order.createTime, {
        CREATED: order.createTime,
      })
      return ok({ status: 'SUCCESS', message: '支付成功' })
    },
  },
  {
    method: 'get',
    pattern: /^\/orders$/,
    handler: ({ params }) => {
      const tab = String(params.status ?? 'ALL').toUpperCase()
      const list = db.orders.filter((order) =>
        tabIncludes(tab as never, order.status),
      )
      return ok(paginate(list, params))
    },
  },
  {
    method: 'get',
    pattern: /^\/orders\/([^/]+)$/,
    handler: ({ match }) => {
      const order = db.orders.find((item) => item.orderNo === match[1])
      return order ? ok(order) : fail(ErrorCode.ORDER_NOT_FOUND, '订单不存在')
    },
  },
  {
    method: 'post',
    pattern: /^\/orders\/([^/]+)\/cancel$/,
    handler: ({ match }) => {
      const order = db.orders.find((item) => item.orderNo === match[1])
      if (!order) return fail(ErrorCode.ORDER_NOT_FOUND, '订单不存在')
      if (!['PENDING_PAY', 'PENDING_ACCEPT'].includes(order.status)) {
        return fail(ErrorCode.ORDER_STATUS_INVALID, '商家已接单，请联系商家或客服处理')
      }
      order.status = 'CANCELED'
      order.statusText = ORDER_STATUS_TEXT[order.status]
      order.actions = statusActions(order.status)
      order.timeline = buildTimeline(order.status, order.createTime, {
        CANCELED: db.timeText(0),
      })
      return ok(order)
    },
  },
  {
    method: 'post',
    pattern: /^\/orders\/([^/]+)\/confirm$/,
    handler: ({ match }) => {
      const order = db.orders.find((item) => item.orderNo === match[1])
      if (!order) return fail(ErrorCode.ORDER_NOT_FOUND, '订单不存在')
      if (order.status !== 'DELIVERING') {
        return fail(ErrorCode.ORDER_STATUS_INVALID, '当前状态不可确认收货')
      }
      order.status = 'COMPLETED'
      order.statusText = ORDER_STATUS_TEXT[order.status]
      order.actions = statusActions(order.status)
      order.timeline = buildTimeline(order.status, order.createTime, {
        DELIVERED: db.timeText(0),
      })
      return ok(order)
    },
  },

  {
    method: 'delete',
    pattern: /^\/orders\/([^/]+)$/,
    handler: ({ match }) => {
      const index = db.orders.findIndex((item) => item.orderNo === match[1])
      if (index < 0) return fail(ErrorCode.ORDER_NOT_FOUND, '订单不存在')
      db.orders.splice(index, 1)
      return ok({ success: true })
    },
  },

  {
    method: 'post',
    pattern: /^\/auth\/login$/,
    handler: ({ body }) => {
      const username = String(body.username ?? '').trim()
      const password = String(body.password ?? '')
      if (username === '13800138000' && password === '123456') {
        return ok({
          accessToken: 'mock-access-token',
          tokenType: 'Bearer',
          expiresIn: 7200,
          user: db.userProfile,
        })
      }
      return fail(ErrorCode.UNAUTHORIZED, '账号或密码错误')
    },
  },
  { method: 'post', pattern: /^\/auth\/logout$/, handler: () => ok({ success: true }) },
  {
    method: 'post',
    pattern: /^\/auth\/refresh$/,
    handler: () =>
      ok({ accessToken: 'mock-access-token-refreshed', tokenType: 'Bearer', expiresIn: 7200 }),
  },

  {
    method: 'post',
    pattern: /^\/ai\/chat$/,
    handler: ({ body }) => {
      const message = String(body.message ?? '').trim()
      if (!message) return fail(ErrorCode.PARAM_INVALID, '请输入想咨询的内容')

      const orderNo = message.match(/CE\d{10,}/)?.[0]
      if (orderNo) {
        const order = db.orders.find((item) => item.orderNo === orderNo)
        return ok({
          reply: order
            ? `订单 ${order.orderNo} 当前状态：${order.statusText}。`
            : '没有查到这个订单，请确认订单号是否完整。',
          source: 'mock',
          actions: ['getOrderStatus'],
        })
      }

      if (/推荐|吃什么|奶茶|炸鸡|面|饭/.test(message)) {
        const keyword = ['奶茶', '炸鸡', '面', '饭'].find((item) => message.includes(item)) ?? ''
        const dishes = db.dishes
          .filter((dish) => !dish.soldOut && (!keyword || dish.name.includes(keyword)))
          .slice(0, 3)
        if (dishes.length > 0) {
          return ok({
            reply: `给你推荐：${dishes
              .map((dish) => `${dish.name}，${(dish.priceFen / 100).toFixed(2)} 元`)
              .join('；')}。可以在对应商家页加购。`,
            source: 'mock',
            actions: ['searchDishes'],
          })
        }
      }

      return ok({
        reply: '我可以帮你推荐菜品、查订单状态；配置 AI_API_KEY 后支持自由对话和自动加购。',
        source: 'mock',
        actions: [],
      })
    },
  },

  { method: 'get', pattern: /^\/users\/me$/, handler: () => ok(db.userProfile) },
  { method: 'get', pattern: /^\/users\/me\/overview$/, handler: () => ok(db.userOverview) },
]

function parseBody(data: unknown): Record<string, unknown> {
  if (!data) return {}
  if (typeof data === 'string') {
    try {
      return JSON.parse(data) as Record<string, unknown>
    } catch {
      return {}
    }
  }
  return data as Record<string, unknown>
}

function parseQuery(url: string): Record<string, string> {
  const query: Record<string, string> = {}
  const index = url.indexOf('?')
  if (index < 0) return query
  url
    .slice(index + 1)
    .split('&')
    .filter(Boolean)
    .forEach((pair) => {
      const [key, value = ''] = pair.split('=')
      query[decodeURIComponent(key)] = decodeURIComponent(value)
    })
  return query
}

function matchRoute(method: string, path: string): { route: Route; match: RegExpMatchArray } | null {
  for (const route of routes) {
    if (route.method !== method) continue
    const match = path.match(route.pattern)
    if (match) return { route, match }
  }
  return null
}

/** 解析出与路由表匹配的相对路径：补全 baseURL 后再剥离，保证 /api/shops -> /shops */
function resolvePath(config: InternalAxiosRequestConfig): string {
  const rawUrl = config.url ?? ''
  const base = config.baseURL ?? ''
  let url = rawUrl
  if (!/^https?:\/\//.test(url) && base && !url.startsWith(base)) {
    url = `${base}${url}`
  }
  url = url.replace(/^https?:\/\/[^/]+/, '')
  if (base && url.startsWith(base)) {
    url = url.slice(base.length)
  }
  let path = url.split('?')[0]
  if (!path.startsWith('/')) path = `/${path}`
  return path
}

export function createMockAdapter(): AxiosAdapter {
  return mockAdapter
}

export async function mockAdapter(config: InternalAxiosRequestConfig): Promise<AxiosResponse> {
  const rawUrl = config.url ?? ''
  const path = resolvePath(config)
  const method = (config.method ?? 'get').toLowerCase()
  const params = {
    ...parseQuery(rawUrl),
    ...((config.params as Record<string, unknown>) ?? {}),
  } as Ctx['params']
  const body = parseBody(config.data)

  await new Promise((resolve) => setTimeout(resolve, 120 + Math.random() * 180))

  const hit = matchRoute(method, path)
  const result: Result<unknown> = hit
    ? (hit.route.handler({ params, body, match: hit.match }) as Result<unknown>)
    : fail(ErrorCode.SYSTEM_ERROR, `Mock 未实现的接口：${method.toUpperCase()} ${path}`)

  return {
    data: result,
    status: 200,
    statusText: 'OK',
    headers: {},
    config,
  } as AxiosResponse
}
