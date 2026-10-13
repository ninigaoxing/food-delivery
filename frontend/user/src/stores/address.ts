import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import {
  createAddress,
  deleteAddress,
  getAddresses,
  setDefaultAddress,
  updateAddress,
} from '@/api/address'
import type { Address, AddressPayload } from '@/types'

export const useAddressStore = defineStore('address', () => {
  const list = ref<Address[]>([])
  const loading = ref(false)

  async function load(): Promise<void> {
    loading.value = true
    try {
      list.value = await getAddresses()
    } finally {
      loading.value = false
    }
  }

  async function save(addressId: number | null, payload: AddressPayload): Promise<Address> {
    const saved =
      addressId === null ? await createAddress(payload) : await updateAddress(addressId, payload)
    await load()
    return saved
  }

  async function remove(addressId: number): Promise<void> {
    await deleteAddress(addressId)
    await load()
  }

  async function makeDefault(addressId: number): Promise<void> {
    await setDefaultAddress(addressId)
    await load()
  }

  const defaultAddress = computed(
    () => list.value.find((item) => item.isDefault) ?? list.value[0] ?? null,
  )
  const total = computed(() => list.value.length)
  const defaultCount = computed(() => list.value.filter((item) => item.isDefault).length)

  return { list, loading, defaultAddress, total, defaultCount, load, save, remove, makeDefault }
})
