export interface UserProfile {
  id: number
  nickname: string
  avatarUrl: string
  phone: string
  loggedIn: boolean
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
