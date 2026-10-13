import { http } from '@/utils/request'
import type { UserOverview, UserProfile } from '@/types'

export function getProfile(): Promise<UserProfile> {
  return http<UserProfile>({ method: 'GET', url: '/users/me' })
}

export function getOverview(): Promise<UserOverview> {
  return http<UserOverview>({ method: 'GET', url: '/users/me/overview' })
}
