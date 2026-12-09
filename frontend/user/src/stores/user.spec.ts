import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('@/api/auth', () => ({ login: vi.fn(), logout: vi.fn() }))
vi.mock('@/api/user', () => ({ getProfile: vi.fn(), getOverview: vi.fn() }))

const profile = {
  id: 1,
  username: '13800138000',
  nickname: '李同学',
  avatarUrl: '',
  phone: '13800138000',
  loggedIn: true,
}

const overview = { orderCount: 3, totalAmountFen: 12800, couponCount: 2 }

/** 先 stub 环境变量再动态加载模块，保证 AUTH_ENABLED 取到测试值 */
async function setup(authEnabled: string) {
  vi.resetModules()
  vi.stubEnv('VITE_AUTH_ENABLED', authEnabled)
  const pinia = await import('pinia')
  pinia.setActivePinia(pinia.createPinia())
  const authApi = await import('@/api/auth')
  const userApi = await import('@/api/user')
  const auth = await import('@/utils/auth')
  const { useUserStore } = await import('./user')
  return { store: useUserStore(), authApi, userApi, auth }
}

describe('user store', () => {
  beforeEach(() => {
    localStorage.clear()
    vi.clearAllMocks()
  })

  afterEach(() => {
    vi.unstubAllEnvs()
  })

  it('登录成功后持久化 Token 并写入用户信息', async () => {
    const { store, authApi, userApi, auth } = await setup('true')
    vi.mocked(authApi.login).mockResolvedValue({
      accessToken: 'token-123',
      tokenType: 'Bearer',
      expiresIn: 7200,
      user: profile,
    })
    vi.mocked(userApi.getOverview).mockResolvedValue(overview)

    await store.login('13800138000', '123456')

    expect(auth.getToken()).toBe('token-123')
    expect(store.profile.nickname).toBe('李同学')
    expect(store.overview.orderCount).toBe(3)
    expect(store.loggedIn).toBe(true)
  })

  it('退出登录调用后端并清除 Token 与用户态', async () => {
    const { store, authApi, userApi, auth } = await setup('true')
    vi.mocked(authApi.login).mockResolvedValue({
      accessToken: 'token-123',
      tokenType: 'Bearer',
      expiresIn: 7200,
      user: profile,
    })
    vi.mocked(userApi.getOverview).mockResolvedValue(overview)
    await store.login('13800138000', '123456')
    vi.mocked(authApi.logout).mockResolvedValue({ success: true })

    await store.logout()

    expect(authApi.logout).toHaveBeenCalledTimes(1)
    expect(auth.getToken()).toBe('')
    expect(store.loggedIn).toBe(false)
    expect(store.profile.nickname).toBe('未登录')
  })

  it('开启鉴权但本地无 Token 时 load 不发请求', async () => {
    const { store, userApi } = await setup('true')

    await store.load()

    expect(userApi.getProfile).not.toHaveBeenCalled()
    expect(store.loggedIn).toBe(false)
  })

  it('关闭鉴权时 load 直接拉取用户信息（保持免登录联调）', async () => {
    const { store, userApi } = await setup('false')
    vi.mocked(userApi.getProfile).mockResolvedValue(profile)
    vi.mocked(userApi.getOverview).mockResolvedValue(overview)

    await store.load()

    expect(userApi.getProfile).toHaveBeenCalledTimes(1)
    expect(store.loggedIn).toBe(true)
  })
})
