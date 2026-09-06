import { expect, test } from '@playwright/test'

/** 使用虛構登入資料隔離外部服務，驗證登錄字號的瀏覽器輸入契約。 */
test('招攬人員登錄字號保留前導零並拒絕錯誤格式', async ({ page }) => {
  await page.route('**/api/**', async (route) => {
    const path = new URL(route.request().url()).pathname
    if (!path.startsWith('/api/')) {
      await route.continue()
      return
    }
    let data: unknown = []
    if (path === '/api/auth/me') {
      data = { userId: 'test-maker', audiences: ['NEW_CONTRACT'] }
    } else if (path === '/api/v1/authorization/me') {
      data = {
        userId: 'test-maker',
        userName: '測試登打員',
        roleCodes: ['MAKER'],
        roleNamesZhTw: ['登打人員'],
        screenCodes: ['APPLICATION_ENTRY'],
        routeNames: ['application-entry'],
      }
    } else if (path === '/api/v1/new-contract/code-definitions/new-contract/channel_code') {
      data = [
        { code: 'AGENT', description: '業務員' },
        { code: 'BANK', description: '銀行保險' },
        { code: 'WEB', description: '網路投保' },
      ]
    }
    await route.fulfill({
      json: {
        success: true,
        successCode: 'TEST-2001',
        message: '測試成功',
        errorCode: null,
        errorMessage: null,
        data,
      },
    })
  })
  await page.goto('/new-contract/applications/new')
  const channel = page.getByLabel('通路')
  await expect(channel).toHaveValue('AGENT')
  await expect(channel.locator('option')).toHaveText([
    'AGENT｜業務員',
    'BANK｜銀行保險',
    'WEB｜網路投保',
  ])
  const input = page.getByLabel('招攬人員登錄字號')
  await expect(input).toBeVisible()
  for (const value of ['', '0000000001']) {
    await input.fill(value)
    expect(await input.evaluate((element: HTMLInputElement) => element.checkValidity())).toBe(true)
    await expect(input).toHaveValue(value)
  }
  for (const value of ['123456789', 'A234567890', '１２３４５６７８９０']) {
    await input.fill(value)
    expect(await input.evaluate((element: HTMLInputElement) => element.checkValidity())).toBe(false)
  }
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(
    true,
  )
})
