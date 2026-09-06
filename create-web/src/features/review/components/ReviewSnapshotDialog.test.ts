// @vitest-environment jsdom
import { createApp, nextTick } from 'vue'
import { afterEach, describe, expect, it } from 'vitest'
import ReviewSnapshotDialog from './ReviewSnapshotDialog.vue'
import type { ReviewDetail } from '../types/review'

afterEach(() => {
  document.body.innerHTML = ''
})

/** 建立共用覆核快照 modal 的最小測試資料。 */
function detail(payload: Record<string, unknown>): ReviewDetail {
  return {
    reviewId: 'REV-001',
    operationType: 'ANY_OPERATION',
    operationDescription: '任意資料異動',
    businessKey: 'KEY-001',
    reviewStatus: 'P',
    submittedAt: '2026-08-29T10:00:00',
    makerId: 'maker',
    assignedReviewerId: 'reviewer-001',
    assignedAt: '2026-08-29T10:00:00',
    reviewerId: null,
    reviewedAt: null,
    reviewComment: null,
    payload,
    fieldLabels: { customerId: '客戶識別碼', identityTypeCode: '身分文件類型代碼' },
    fieldValueLabels: { identityTypeCode: { NATIONAL_ID: '國民身分證' } },
    result: null,
  }
}

/** 掛載快照視窗並等待 computed 與 modal 狀態完成。 */
async function mountDialog(reviewDetail: ReviewDetail) {
  const host = document.createElement('div')
  document.body.appendChild(host)
  const app = createApp(ReviewSnapshotDialog, { detail: reviewDetail, comment: '', loading: false })
  app.mount(host)
  await nextTick()
  return { app, host }
}

describe('ReviewSnapshotDialog', () => {
  it('九種操作類型都使用相同前後快照表格與資料庫中文欄名', async () => {
    const operationTypes = [
      'CUSTOMER_CREATE',
      'CUSTOMER_UPDATE',
      'CUSTOMER_DELETE',
      'APPLICATION_CREATE',
      'POLICY_NUMBER_RESERVE',
      'POLICY_REVERSAL',
      'UNDERWRITING_BATCH_ENQUEUE',
      'UNDERWRITING_DECISION',
      'INITIAL_PREMIUM_MATCH',
    ]

    for (const operationType of operationTypes) {
      const reviewDetail = detail({
        before: { customerId: 'CUS-001', identityTypeCode: 'NATIONAL_ID' },
        after: { customerId: 'CUS-001', identityTypeCode: 'NATIONAL_ID' },
      })
      reviewDetail.operationType = operationType
      const { app, host } = await mountDialog(reviewDetail)

      expect(host.textContent).toContain('客戶識別碼')
      expect(host.textContent).toContain('身分文件類型代碼')
      expect(host.textContent).toContain('NATIONAL_ID｜國民身分證')
      expect(host.querySelectorAll('tbody tr')).toHaveLength(2)
      app.unmount()
      host.remove()
    }
  })

  it('舊平面payload視為異動後快照且異動前顯示空值', async () => {
    const { app, host } = await mountDialog(detail({ customerId: 'CUS-002' }))

    const cells = Array.from(host.querySelectorAll('tbody td')).map((cell) => cell.textContent)
    expect(cells).toContain('—')
    expect(cells).toContain('CUS-002')
    app.unmount()
  })

  it('只加深實質差異且將空字串與null視為相同空值', async () => {
    const { app, host } = await mountDialog(
      detail({
        before: { customerId: 'CUS-001', identityTypeCode: null },
        after: { customerId: 'CUS-002', identityTypeCode: '' },
      }),
    )

    const rows = Array.from(host.querySelectorAll('tbody tr'))
    expect(rows[0]?.querySelectorAll('.review-value-changed')).toHaveLength(2)
    expect(rows[1]?.querySelectorAll('.review-value-changed')).toHaveLength(0)
    app.unmount()
  })
})
