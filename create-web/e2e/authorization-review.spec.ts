import { expect, test, type Page, type Route } from '@playwright/test'

interface ReviewFixtureState {
  approved: boolean
}

/** 以完整 ResponseBodyDto 契約回傳測試資料。 */
async function fulfillSuccess(route: Route, data: unknown, successCode = 'TEST-2001') {
  await route.fulfill({
    status: 200,
    contentType: 'application/json',
    body: JSON.stringify({
      success: true,
      successCode,
      message: '測試成功',
      errorCode: null,
      errorMessage: null,
      data,
    }),
  })
}

/** 建立登入、授權、覆核清單及排除本人清單的可重現 API fixture。 */
async function mockApis(page: Page, state: ReviewFixtureState) {
  await page.route('**/api/**', async (route) => {
    const request = route.request()
    const path = new URL(request.url()).pathname
    if (!path.startsWith('/api/')) {
      await route.continue()
      return
    }
    if (path === '/api/auth/me') {
      await fulfillSuccess(route, { userId: 'reviewer-02', audiences: ['NEW_CONTRACT'] }, 'SSO-2001')
      return
    }
    if (path === '/api/v1/authorization/me') {
      await fulfillSuccess(
        route,
        {
          userId: 'reviewer-02',
          userName: '測試覆核員',
          roleCodes: ['REVIEWER'],
          roleNamesZhTw: ['覆核人員'],
          screenCodes: ['REVIEW_WORK_QUEUE', 'REVIEWER_DIRECTORY'],
          routeNames: ['review-work-queue', 'reviewer-directory'],
        },
        'AUTH-2001',
      )
      return
    }
    if (path === '/api/v1/authorization/reviewers') {
      await fulfillSuccess(route, [{ userId: 'checker-03', userName: '其他覆核員' }], 'AUTH-2006')
      return
    }
    if (path === '/api/v1/reviews/operation-types') {
      await fulfillSuccess(route, [
        { value: '', label: '全部覆核' },
        { value: 'CUSTOMER_CREATE', label: '客戶建立' },
      ])
      return
    }
    if (path === '/api/v1/metadata/sql-fields') {
      await fulfillSuccess(route, [])
      return
    }
    if (path === '/api/v1/reviews/TEST-REVIEW-001/approve') {
      state.approved = true
      await fulfillSuccess(route, reviewDetail('A'), 'REV-2004')
      return
    }
    if (path === '/api/v1/reviews/TEST-REVIEW-001') {
      await fulfillSuccess(route, reviewDetail('P'), 'REV-2003')
      return
    }
    if (path === '/api/v1/reviews') {
      await fulfillSuccess(route, {
        items: state.approved ? [] : [reviewSummary()],
        totalItems: state.approved ? 0 : 1,
        page: 1,
        pageSize: 10,
        totalPages: state.approved ? 0 : 1,
      })
      return
    }
    await route.fulfill({ status: 404, body: 'Unexpected test API' })
  })
}

/** 建立由 maker-01 送審的固定覆核清單資料。 */
function reviewSummary() {
  return {
    reviewId: 'TEST-REVIEW-001',
    operationType: 'CUSTOMER_CREATE',
    operationDescription: '客戶建立',
    businessKey: 'TEST-CUSTOMER-001',
    reviewStatus: 'P',
    submittedAt: '2026-08-23T12:00:00',
    makerId: 'maker-01',
    reviewerId: null,
    reviewedAt: null,
  }
}

/** 建立覆核明細，核准前後只改變狀態。 */
function reviewDetail(reviewStatus: 'P' | 'A') {
  return {
    ...reviewSummary(),
    reviewStatus,
    reviewComment: null,
    payload: { customerName: '測試客戶' },
    fieldLabels: { customerName: '客戶姓名' },
    result: null,
  }
}

test.beforeEach(async ({ page }) => {
  await mockApis(page, { approved: false })
})

test('登入者可看見帳號與繁中角色，且頁面沒有整體水平溢出', async ({ page }) => {
  await page.goto('/reviews')

  await expect(page.getByText('使用者帳號')).toBeVisible()
  await expect(page.getByText('reviewer-02')).toBeVisible()
  await expect(page.getByText('覆核人員', { exact: true })).toBeVisible()
  const dimensions = await page.evaluate(() => ({
    viewport: window.innerWidth,
    document: document.documentElement.scrollWidth,
  }))
  expect(dimensions.document).toBeLessThanOrEqual(dimensions.viewport)
})

test('覆核人員清單排除本人，其他覆核員可處理 maker 建立的案件', async ({ page }) => {
  await page.goto('/reviewers')
  await expect(page.getByRole('cell', { name: 'checker-03' })).toBeVisible()
  await expect(page.getByRole('cell', { name: 'reviewer-02' })).toHaveCount(0)

  await page.getByRole('link', { name: '覆核工作台' }).click()
  await page.getByRole('button', { name: '覆核', exact: true }).click()
  await expect(page.getByText('測試客戶')).toBeVisible()
  await page.getByRole('button', { name: '核准並套用' }).click()
  await expect(page.getByRole('status')).toContainText('TEST-REVIEW-001 已核准並套用')
  await expect(page.getByText('目前沒有待覆核案件。')).toBeVisible()
})
