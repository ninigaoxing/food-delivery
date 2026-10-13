export interface Promotion {
  id: number
  title: string
  subtitle: string
  tagText: string
  buttonText: string
  claimed: boolean
  endTime: string
}

export interface FlashSale {
  id: number
  shopId: number
  shopName: string
  dishName: string
  imageUrl: string
  priceFen: number
  originalPriceFen: number
  endTime: string
}
