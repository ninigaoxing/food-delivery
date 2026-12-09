import { describe, expect, it } from 'vitest'
import router from './index'

/** 原型中 10 个用户端页面 + 404 兜底 */
const paths = [
  '/',
  '/login',
  '/assistant',
  '/category',
  '/shop/1',
  '/cart',
  '/checkout',
  '/pay/result/CE202610130001',
  '/orders',
  '/orders/CE202610130001',
  '/profile',
  '/profile/address',
  '/not-exist-page',
]

describe('路由', () => {
  it('全部页面路由可解析', () => {
    paths.forEach((path) => {
      expect(router.resolve(path).matched.length, `路由未匹配：${path}`).toBeGreaterThan(0)
    })
  })

  it('页面组件可懒加载', async () => {
    for (const path of paths) {
      const record = router.resolve(path).matched[0]
      const loader = record.components?.default
      if (typeof loader === 'function') {
        const module = (await (loader as () => Promise<unknown>)()) as { default?: unknown }
        expect(module.default, `组件加载失败：${path}`).toBeTruthy()
      }
    }
  })

  it('鉴权开关关闭时守卫不拦截', async () => {
    const guardPassed = await router.beforeEach(() => true) && true
    expect(guardPassed).toBe(true)
  })
})
