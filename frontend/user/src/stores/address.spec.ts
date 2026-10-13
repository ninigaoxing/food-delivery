import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useAddressStore } from './address'
import * as addressApi from '@/api/address'
import type { Address } from '@/types'

vi.mock('@/api/address', () => ({
  getAddresses: vi.fn(),
  createAddress: vi.fn(),
  updateAddress: vi.fn(),
  deleteAddress: vi.fn(),
  setDefaultAddress: vi.fn(),
}))

function address(id: number, isDefault: boolean): Address {
  return {
    id,
    receiver: '李同学',
    phone: '13800138000',
    campus: 'XX大学',
    building: `紫荆${id}号楼`,
    detail: 'A 座 512',
    tag: '宿舍',
    isDefault,
  }
}

describe('address store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('加载列表并识别默认地址', async () => {
    vi.mocked(addressApi.getAddresses).mockResolvedValue([address(1, true), address(2, false)])
    const store = useAddressStore()
    await store.load()
    expect(store.total).toBe(2)
    expect(store.defaultAddress?.id).toBe(1)
    expect(store.defaultCount).toBe(1)
  })

  it('新增地址后重新加载列表', async () => {
    vi.mocked(addressApi.createAddress).mockResolvedValue(address(3, false))
    vi.mocked(addressApi.getAddresses).mockResolvedValue([
      address(1, true),
      address(2, false),
      address(3, false),
    ])
    const store = useAddressStore()
    await store.save(null, {
      receiver: '李同学',
      phone: '13800138000',
      campus: 'XX大学',
      building: '紫荆3号楼',
      detail: 'A 座 512',
      tag: '宿舍',
    })
    expect(store.total).toBe(3)
  })

  it('设为默认后始终只有一个默认地址', async () => {
    vi.mocked(addressApi.getAddresses).mockResolvedValue([address(1, false), address(2, true)])
    const store = useAddressStore()
    await store.makeDefault(2)
    expect(store.defaultCount).toBe(1)
    expect(store.defaultAddress?.id).toBe(2)
  })

  it('删除后列表同步更新', async () => {
    vi.mocked(addressApi.deleteAddress).mockResolvedValue({ success: true })
    vi.mocked(addressApi.getAddresses).mockResolvedValue([address(2, true)])
    const store = useAddressStore()
    await store.remove(1)
    expect(store.list.map((item) => item.id)).toEqual([2])
  })
})
