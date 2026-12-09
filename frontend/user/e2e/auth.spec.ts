import { expect, type Page, test } from '@playwright/test'

/** 登录并等待离开登录页；默认回首页。 */
async function login(page: Page, redirect = '/'): Promise<void> {
  await page.goto(`/login?redirect=${encodeURIComponent(redirect)}`)
  await page.locator('input[autocomplete="username"]').fill('13800138000')
  await page.locator('input[type="password"]').fill('123456')
  await page.getByRole('button', { name: '登录', exact: true }).click()
  await expect(page).not.toHaveURL(/\/login/)
}

test('未登录访问订单页会跳转登录并记录回跳地址', async ({ page }) => {
  await page.goto('/orders')

  await expect(page).toHaveURL(/\/login/)
  expect(new URL(page.url()).searchParams.get('redirect')).toBe('/orders')
  await expect(page.getByRole('heading', { name: '登录校园外卖' })).toBeVisible()
})

test('登录成功后 Token 持久化，刷新仍在订单页', async ({ page }) => {
  await login(page, '/orders')

  await expect(page).toHaveURL(/\/orders$/)
  const session = await page.evaluate(() => ({
    token: localStorage.getItem('campus-eats-token'),
    expiresAt: localStorage.getItem('campus-eats-token-expires-at'),
  }))
  expect(session.token).toBeTruthy()
  expect(Number(session.expiresAt)).toBeGreaterThan(Date.now())

  await page.reload()
  await expect(page).toHaveURL(/\/orders$/)
})

test('密码错误时登录页内联提示，不跳转', async ({ page }) => {
  await page.goto('/login')
  await page.locator('input[autocomplete="username"]').fill('13800138000')
  await page.locator('input[type="password"]').fill('wrong-password')
  await page.getByRole('button', { name: '登录', exact: true }).click()

  await expect(page.getByText('账号或密码错误')).toBeVisible()
  expect(page.url()).toContain('/login')
})

test('登录后可完成点餐 → 下单 → 支付主链路', async ({ page }) => {  await login(page)
  await page.goto('/shop/1')

  await expect(page.getByText('一食堂麻辣香锅（紫荆店）').first()).toBeVisible()
  await page.getByRole('button', { name: '+' }).first().click()
  const checkout = page.getByRole('button', { name: '去结算' })
  await expect(checkout).toBeEnabled()
  await checkout.click()

  await expect(page).toHaveURL(/\/checkout$/)
  const submit = page.getByRole('button', { name: '提交订单' })
  await expect(submit).toBeEnabled()
  await submit.click()

  await expect(page).toHaveURL(/\/pay\/result\//)
  await expect(page.getByText('支付成功', { exact: true })).toBeVisible()
})

test('AI 助手可基于 Mock 菜品数据回复推荐', async ({ page }) => {
  await login(page)
  await page.goto('/assistant')
  await page.getByRole('button', { name: '推荐一杯奶茶' }).click()

  await expect(page.getByText(/珍珠奶茶/).last()).toBeVisible()
})

test('退出登录清除 Token 并回到登录页', async ({ page }) => {
  await login(page)
  await page.goto('/profile')
  await page.getByText('退出登录', { exact: true }).click()

  await expect(page).toHaveURL(/\/login/)
  const token = await page.evaluate(() => localStorage.getItem('campus-eats-token'))
  expect(token).toBeFalsy()
})
