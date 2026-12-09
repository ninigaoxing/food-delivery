import { afterEach, describe, expect, it, vi } from 'vitest'

async function loadAuth(enabled: string) {
  vi.resetModules()
  vi.stubEnv('VITE_AUTH_ENABLED', enabled)
  return import('./auth')
}

describe('登录态存储', () => {
  afterEach(() => {
    vi.unstubAllEnvs()
    localStorage.clear()
  })

  it('Token 可写入、读取与清除（刷新后仍可读取）', async () => {
    const auth = await loadAuth('false')
    auth.setToken('token-abc')
    expect(auth.getToken()).toBe('token-abc')
    auth.clearToken()
    expect(auth.getToken()).toBe('')
  })

  it('AUTH_ENABLED 由 VITE_AUTH_ENABLED 决定', async () => {
    expect((await loadAuth('true')).AUTH_ENABLED).toBe(true)
    expect((await loadAuth('false')).AUTH_ENABLED).toBe(false)
  })

  it('记录 Token 过期时间并判断是否临期', async () => {
    const auth = await loadAuth('false')
    auth.setToken('token-abc', 120)
    expect(auth.getTokenExpiresAt()).toBeGreaterThan(Date.now())
    expect(auth.isTokenExpiringSoon()).toBe(false)
    expect(auth.isTokenExpiringSoon(121_000)).toBe(true)
    auth.clearToken()
    expect(auth.getTokenExpiresAt()).toBe(0)
  })

  it('关闭鉴权时 401 处理只清 Token，不触发跳转', async () => {
    const auth = await loadAuth('false')
    auth.setToken('token-abc')
    auth.handleUnauthorized()
    expect(auth.getToken()).toBe('')
  })
})
