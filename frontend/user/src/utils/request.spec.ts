import { afterEach, describe, expect, it, vi } from 'vitest'

async function loadWithMockFlag(useMock: string) {
  vi.resetModules()
  vi.stubEnv('VITE_USE_MOCK', useMock)
  const [requestModule, mockModule] = await Promise.all([import('./request'), import('@/mock')])
  return { request: requestModule.default, mockAdapter: mockModule.mockAdapter }
}

describe('数据源开关', () => {
  afterEach(() => {
    vi.unstubAllEnvs()
  })

  it('VITE_USE_MOCK=true 时使用 Mock 适配器', async () => {
    const { request, mockAdapter } = await loadWithMockFlag('true')
    expect(request.defaults.adapter).toBe(mockAdapter)
  })

  it('VITE_USE_MOCK=false 时切换到真实后端适配器，业务代码无需改动', async () => {
    const { request, mockAdapter } = await loadWithMockFlag('false')
    expect(request.defaults.adapter).not.toBe(mockAdapter)
  })
})
