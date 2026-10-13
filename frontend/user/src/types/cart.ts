export interface CartItem {
  dishId: number
  dishName: string
  imageUrl: string
  priceFen: number
  quantity: number
  specText: string
  /** false 表示菜品已下架或已调价，需提示用户后移除 */
  available: boolean
}

export interface Cart {
  shopId: number
  shopName: string
  minOrderAmountFen: number
  deliveryFeeFen: number
  items: CartItem[]
  goodsAmountFen: number
  totalQuantity: number
}
