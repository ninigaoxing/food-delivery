import { expect, test } from '@playwright/test'

/**
 * 真实后端 E2E：MySQL profile + security.enabled=true。
 * 只读验证登录与订单列表，避免在演示库里创建测试订单。
 */
test('真实后端：登录后可读取 MySQL 订单', async ({ page }) => {
  await page.goto('/orders')
  await expect(page).toHaveURL(/\/login/)

  await page.locator('input[autocomplete="username"]').fill('13800138000')
  await page.locator('input[type="password"]').fill('123456')
  await page.getByRole('button', { name: '登录', exact: true }).click()

  await expect.poll(() => new URL(page.url()).pathname).toBe('/orders')
  await expect(page.getByText('紫荆奶茶').first()).toBeVisible()
  await expect(page.getByText('一食堂麻辣香锅（紫荆店）').first()).toBeVisible()
})
