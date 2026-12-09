import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login as loginApi, logout as logoutApi } from '@/api/auth'
import { getOverview, getProfile } from '@/api/user'
import { AUTH_ENABLED, clearToken, getToken, setToken } from '@/utils/auth'
import type { UserOverview, UserProfile } from '@/types'

const anonymousProfile: UserProfile = {
  id: 0,
  username: '',
  nickname: '未登录',
  avatarUrl: '',
  phone: '',
  loggedIn: false,
}

const emptyOverview: UserOverview = { orderCount: 0, totalAmountFen: 0, couponCount: 0 }

export const useUserStore = defineStore('user', () => {
  const profile = ref<UserProfile>({ ...anonymousProfile })
  const overview = ref<UserOverview>({ ...emptyOverview })
  const loaded = ref(false)
  let loadPromise: Promise<void> | null = null

  function reset(): void {
    profile.value = { ...anonymousProfile }
    overview.value = { ...emptyOverview }
  }

  async function loadInternal(): Promise<void> {
    try {
      // 开启鉴权但本地没有 Token：不发请求，直接匿名，避免登录页刷新时触发 401
      if (AUTH_ENABLED && !getToken()) {
        reset()
        return
      }
      profile.value = await getProfile()
      overview.value = await getOverview().catch(() => ({ ...emptyOverview }))
    } catch {
      // Token 失效时拦截器会清 Token 并跳登录，这里只负责回落为匿名状态
      reset()
    } finally {
      loaded.value = true
    }
  }

  /**
   * 并发去重：SiteHeader 与路由守卫可能同时触发 load，
   * 若各自发请求会被 Axios 的重复请求取消机制 abort，导致已登录被误判为匿名。
   */
  async function load(): Promise<void> {
    if (!loadPromise) {
      loadPromise = loadInternal().finally(() => {
        loadPromise = null
      })
    }
    return loadPromise
  }

  /** 登录成功：持久化 Token，并同步用户信息与概览。 */
  async function login(username: string, password: string): Promise<void> {
    const result = await loginApi({ username, password })
    setToken(result.accessToken, result.expiresIn)
    profile.value = { ...result.user, loggedIn: true }
    overview.value = await getOverview().catch(() => ({ ...emptyOverview }))
    loaded.value = true
  }

  async function logout(): Promise<void> {
    try {
      await logoutApi()
    } catch {
      // Token 已失效或网络异常也要清本地登录态，避免卡在“看似已登录”
    }
    clearToken()
    reset()
    loaded.value = false
  }

  const loggedIn = computed(() => profile.value.loggedIn)

  return { profile, overview, loaded, loggedIn, load, login, logout }
})
