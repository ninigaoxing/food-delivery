import { http } from '@/utils/request'
import type { Address, AddressPayload } from '@/types'

export function getAddresses(): Promise<Address[]> {
  return http<Address[]>({ method: 'GET', url: '/addresses' })
}

export function createAddress(payload: AddressPayload): Promise<Address> {
  return http<Address>({ method: 'POST', url: '/addresses', data: payload })
}

export function updateAddress(addressId: number, payload: AddressPayload): Promise<Address> {
  return http<Address>({ method: 'PUT', url: `/addresses/${addressId}`, data: payload })
}

export function deleteAddress(addressId: number): Promise<{ success: boolean }> {
  return http<{ success: boolean }>({ method: 'DELETE', url: `/addresses/${addressId}` })
}

export function setDefaultAddress(addressId: number): Promise<Address> {
  return http<Address>({ method: 'PUT', url: `/addresses/${addressId}/default` })
}
