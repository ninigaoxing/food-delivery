import { defineConfig } from '@playwright/test'

const PORT = 5174
const BASE_URL = `http://127.0.0.1:${PORT}`

/**
 * E2E 默认跑 Mock 模式（无需后端），并强制打开登录开关：
 * VITE_USE_MOCK=true + VITE_AUTH_ENABLED=true。
 *
 * 本机使用系统 Edge（channel=msedge）避免额外下载浏览器；
 * 其他环境可通过 PLAYWRIGHT_CHANNEL 覆盖，或先执行 `pnpm exec playwright install chromium`。
 */
export default defineConfig({
  testDir: './e2e',
  testIgnore: /real-backend\.spec\.ts/,
  fullyParallel: false,
  workers: 1,
  timeout: 45_000,
  expect: { timeout: 8_000 },
  reporter: [['list']],
  use: {
    baseURL: BASE_URL,
    channel: process.env.PLAYWRIGHT_CHANNEL ?? 'msedge',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  webServer: {
    command: `pnpm dev --port ${PORT} --strictPort`,
    url: BASE_URL,
    reuseExistingServer: !process.env.CI,
    timeout: 120_000,
    env: {
      VITE_USE_MOCK: 'true',
      VITE_AUTH_ENABLED: 'true',
    },
  },
})
