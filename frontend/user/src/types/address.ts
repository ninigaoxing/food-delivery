export interface Address {
  id: number
  receiver: string
  phone: string
  campus: string
  building: string
  detail: string
  tag: string
  isDefault: boolean
}

export type AddressPayload = Omit<Address, 'id' | 'isDefault'> & { isDefault?: boolean }
