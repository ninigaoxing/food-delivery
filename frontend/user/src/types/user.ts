export interface UserProfile {
  id: number
  username: string
  nickname: string
  avatarUrl: string
  phone: string
  loggedIn: boolean
}

export interface LoginPayload {
  username: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  tokenType: string
  /** 有效期（秒） */
  expiresIn: number
  user: UserProfile
}

export interface UserOverview {
  orderCount: number
  totalAmountFen: number
  couponCount: number
}

export interface Coupon {
  id: number
  name: string
  thresholdFen: number
  discountFen: number
  expireTime: string
  available: boolean
  /** 距可用门槛的差额（分） */
  gapFen: number
}
