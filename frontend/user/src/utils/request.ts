import axios from 'axios'
import type { AxiosRequestConfig, InternalAxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import type { Result } from '@/types'
import { ErrorCode, isAuthErrorCode } from '@/types'
import { createMockAdapter } from '@/mock'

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

export const TOKEN_KEY = 'campus-eats-token'

export function getToken(): string {
  return localStorage.getItem(TOKEN_KEY) ?? ''
}

export function clearToken(): void {
  localStorage.removeItem(TOKEN_KEY)
}

const useMock = import.meta.env.VITE_USE_MOCK === 'true'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api',
  timeout: 10000,
})

if (useMock) {
  request.defaults.adapter = createMockAdapter()
}

/** 重复请求取消：同一 method + url + 参数 的未完成请求会被取消 */
const pending = new Map<string, AbortController>()

function requestKey(config: InternalAxiosRequestConfig): string {
  return [config.method, config.url, JSON.stringify(config.params ?? {}), JSON.stringify(config.data ?? {})].join('|')
}

request.interceptors.request.use((config) => {
  const key = requestKey(config)
  pending.get(key)?.abort()
  const controller = new AbortController()
  config.signal = controller.signal
  pending.set(key, controller)

  const token = getToken()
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
        clearToken()
      } else {
        ElMessage.error(error.message)
      }
      return Promise.reject(error)
    }
    return response.data as never
  },
  (error) => {
    if (!axios.isCancel(error)) {
      ElMessage.error(error?.message?.includes('timeout') ? '请求超时，请稍后重试' : '网络异常，请稍后重试')
    }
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
