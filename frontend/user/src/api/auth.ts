import { http } from '@/utils/request'
import type { LoginPayload, LoginResponse } from '@/types'

/** 账号密码登录（契约 §2.0）。 */
export function login(payload: LoginPayload): Promise<LoginResponse> {
  return http<LoginResponse>({ method: 'POST', url: '/auth/login', data: payload })
}

/** 登出：让服务端当前 Token 失效（契约 §2.0）。 */
export function logout(): Promise<{ success: boolean }> {
  return http<{ success: boolean }>({ method: 'POST', url: '/auth/logout' })
}
