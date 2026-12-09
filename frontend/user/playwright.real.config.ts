import { defineConfig } from '@playwright/test'

const FRONTEND_PORT = 5175
const BASE_URL = `http://127.0.0.1:${FRONTEND_PORT}`

/**
 * 真实后端 E2E：前端不再使用 Mock，而是代理到本机 MySQL 后端（默认 8082）。
 * 运行前需先用 scripts/e2e-real.ps1 启动后端，避免 Playwright 直接管理 Maven 进程。
 */
export default defineConfig({
  testDir: './e2e',
  testMatch: /real-backend\.spec\.ts/,
  fullyParallel: false,
  workers: 1,
  timeout: 60_000,
  expect: { timeout: 10_000 },
  reporter: [['list']],
  use: {
    baseURL: BASE_URL,
    channel: process.env.PLAYWRIGHT_CHANNEL ?? 'msedge',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  webServer: {
    command: `pnpm dev --port ${FRONTEND_PORT} --strictPort`,
    url: BASE_URL,
    reuseExistingServer: !process.env.CI,
    timeout: 120_000,
    env: {
      VITE_USE_MOCK: 'false',
      VITE_AUTH_ENABLED: 'true',
      VITE_PROXY_TARGET: 'http://127.0.0.1:8082',
    },
  },
})
