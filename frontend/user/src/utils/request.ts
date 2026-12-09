import axios from 'axios'
import type { AxiosRequestConfig, InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import type { Result } from '@/types'
import { ErrorCode, isAuthErrorCode } from '@/types'
import { createMockAdapter } from '@/mock'
import {
  AUTH_ENABLED,
  getToken,
  handleUnauthorized,
  isTokenExpiringSoon,
  setToken,
} from '@/utils/auth'

/** 业务错误：拦截器解包 Result 后抛出，业务层只处理数据 */
export class BusinessError extends Error {
  constructor(
    readonly code: number,
    message: string,
  ) {
    super(message)
    this.name = 'BusinessError'
  }
}

const useMock = import.meta.env.VITE_USE_MOCK === 'true'
const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api'

const request = axios.create({ baseURL, timeout: 10000 })

if (useMock) {
  request.defaults.adapter = createMockAdapter()
}

/** 刷新 Token 用独立实例，避免 401 拦截器递归调用 */
const refreshClient = axios.create({ baseURL, timeout: 10000 })

if (useMock) {
  refreshClient.defaults.adapter = createMockAdapter()
}

/** 重复请求取消：同一 method + url + 参数 的未完成请求会被取消 */
const pending = new Map<string, AbortController>()

function requestKey(config: InternalAxiosRequestConfig): string {
  return [config.method, config.url, JSON.stringify(config.params ?? {}), JSON.stringify(config.data ?? {})].join('|')
}

function isAuthRequest(url?: string): boolean {
  return Boolean(url?.includes('/auth/'))
}

let refreshPromise: Promise<string> | null = null

/** 用当前 Token 调 /auth/refresh，成功后写入新 Token 与新的过期时间。 */
async function refreshAccessToken(): Promise<string> {
  const current = getToken()
  if (!current) {
    throw new BusinessError(ErrorCode.UNAUTHORIZED, '未登录')
  }
  const response = await refreshClient.post<Result<{ accessToken: string; expiresIn: number }>>(
    '/auth/refresh',
    null,
    { headers: { Authorization: `Bearer ${current}` } },
  )
  const body = response.data
  if (!body || body.code !== ErrorCode.SUCCESS || !body.data?.accessToken) {
    throw new BusinessError(body?.code ?? ErrorCode.SYSTEM_ERROR, body?.message ?? '登录续期失败')
  }
  setToken(body.data.accessToken, body.data.expiresIn)
  return body.data.accessToken
}

/** 并发请求共享同一次刷新，避免同时发起多个 /auth/refresh。 */
function ensureFreshToken(): Promise<string> {
  if (!refreshPromise) {
    refreshPromise = refreshAccessToken().finally(() => {
      refreshPromise = null
    })
  }
  return refreshPromise
}

request.interceptors.request.use(async (config) => {
  const key = requestKey(config)
  pending.get(key)?.abort()
  const controller = new AbortController()
  config.signal = controller.signal
  pending.set(key, controller)

  let token = getToken()
  // 临期（默认 60 秒内）先静默续期，避免请求打到已过期 Token
  if (AUTH_ENABLED && token && !isAuthRequest(config.url) && isTokenExpiringSoon()) {
    try {
      token = await ensureFreshToken()
    } catch {
      // 续期失败交给 401 分支统一清登录态
    }
  }
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const key = requestKey(response.config as InternalAxiosRequestConfig)
    pending.delete(key)

    const body = response.data as Result<unknown>
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === ErrorCode.SUCCESS) {
        return body.data as never
      }
      const error = new BusinessError(body.code, body.message || '请求失败，请稍后重试')
      if (isAuthErrorCode(body.code)) {
        handleUnauthorized()
      } else {
        ElMessage.error(error.message)
      }
      return Promise.reject(error)
    }
    return response.data as never
  },
  async (error) => {
    if (axios.isCancel(error)) return Promise.reject(error)

    const config = error?.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined

    // HTTP 401：先用当前 Token 静默刷新并重试一次，失败再回登录页
    if (error?.response?.status === 401) {
      if (AUTH_ENABLED && config && !config._retry && getToken() && !isAuthRequest(config.url)) {
        config._retry = true
        try {
          const token = await ensureFreshToken()
          config.headers = config.headers ?? ({} as InternalAxiosRequestConfig['headers'])
          config.headers.Authorization = `Bearer ${token}`
          return request.request(config)
        } catch {
          handleUnauthorized()
          ElMessage.warning('登录已失效，请重新登录')
          return Promise.reject(error)
        }
      }
      handleUnauthorized()
      ElMessage.warning('登录已失效，请重新登录')
      return Promise.reject(error)
    }

    ElMessage.error(error?.message?.includes('timeout') ? '请求超时，请稍后重试' : '网络异常，请稍后重试')
    return Promise.reject(error)
  },
)

/**
 * 统一请求入口：响应拦截器已把 Result<T> 解包为 data，
 * axios 的类型签名无法表达这一点，故在此做一次显式断言。
 */
export function http<T>(config: AxiosRequestConfig): Promise<T> {
  return request.request(config) as unknown as Promise<T>
}

export default request
