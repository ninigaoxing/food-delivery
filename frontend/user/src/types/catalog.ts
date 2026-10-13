export interface Category {
  id: number
  name: string
  icon: string
}

export type ShopStatus = 'OPEN' | 'CLOSED'

export interface Shop {
  id: number
  name: string
  logoUrl: string
  categoryId: number
  categoryName: string
  rating: number
  monthlySales: number
  minOrderAmountFen: number
  deliveryFeeFen: number
  deliveryMinutes: number
  distanceMeter: number
  announcement: string
  tags: string[]
  services: string[]
  status: ShopStatus
  promotions: string[]
}

export interface Dish {
  id: number
  shopId: number
  groupName: string
  name: string
  description: string
  imageUrl: string
  priceFen: number
  originalPriceFen: number
  monthlySales: number
  praiseRate: number
  soldOut: boolean
  stock: number
}

export type ShopSort = 'recommend' | 'sales' | 'rating' | 'distance'

export interface ShopQuery extends Partial<{ keyword: string; categoryId: number }> {
  sort?: ShopSort
  minRating?: number
  maxDeliveryFeeFen?: number
  hasPromotion?: boolean
  pageNum?: number
  pageSize?: number
}
