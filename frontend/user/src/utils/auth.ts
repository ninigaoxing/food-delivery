/**
 * 登录态基础能力：Token 持久化与 401 统一处理。
 *
 * <p>独立于 Axios 与 Router，避免 request -> router -> store -> request 的循环依赖。
 * `VITE_AUTH_ENABLED` 控制前端是否执行登录守卫与 401 跳转；关闭时保持原有免登录联调体验。</p>
 */
export const AUTH_ENABLED = import.meta.env.VITE_AUTH_ENABLED === 'true'

export const TOKEN_KEY = 'campus-eats-token'
export const TOKEN_EXPIRES_AT_KEY = 'campus-eats-token-expires-at'

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) ?? ''
}

/** Token 的绝对过期时间（毫秒时间戳）；未记录时返回 0。 */
export function getTokenExpiresAt(): number {
  const raw = localStorage.getItem(TOKEN_EXPIRES_AT_KEY)
  const value = raw ? Number(raw) : 0
  return Number.isFinite(value) ? value : 0
}

export function setToken(token: string, expiresInSeconds?: number): void {
  localStorage.setItem(TOKEN_KEY, token)
  if (expiresInSeconds && expiresInSeconds > 0) {
    localStorage.setItem(TOKEN_EXPIRES_AT_KEY, String(Date.now() + expiresInSeconds * 1000))
  } else {
    localStorage.removeItem(TOKEN_EXPIRES_AT_KEY)
  }
}

/** 是否临近过期（默认提前 60 秒），用于请求前静默续期。 */
export function isTokenExpiringSoon(thresholdMs = 60_000): boolean {
  const expiresAt = getTokenExpiresAt()
  return expiresAt > 0 && Date.now() >= expiresAt - thresholdMs
}

export function clearToken(): void {
  localStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_EXPIRES_AT_KEY)
}

/**
 * 登录失效：清除本地 Token；开启鉴权时跳到登录页并带上回跳地址。
 *
 * <p>用动态 import 拿 Router，避免静态循环依赖；已经在登录页时不重复跳转。</p>
 */
export function handleUnauthorized(): void {
  clearToken()
  if (!AUTH_ENABLED) return
  if (window.location.pathname === '/login') return

  const redirect = `${window.location.pathname}${window.location.search}`
  void import('@/router').then(({ default: router }) => {
    if (router.currentRoute.value.name === 'login') return
    return router.replace({ name: 'login', query: { redirect } })
  })
}
