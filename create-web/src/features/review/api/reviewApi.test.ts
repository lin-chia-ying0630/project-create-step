import { afterEach, describe, expect, it, vi } from 'vitest'
import { reviewApi } from './reviewApi'

describe('reviewApi pagination compatibility', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('既有 page 呼叫維持原本參數與 AbortSignal', async () => {
    const fetchMock = successfulPageFetch()
    const controller = new AbortController()
    vi.stubGlobal('fetch', fetchMock)

    await reviewApi.findPending(
      2,
      20,
      'businessKey,desc',
      'APP-001',
      'CUSTOMER_CREATE',
      controller.signal,
    )

    expect(String(fetchMock.mock.calls[0]?.[0])).toContain(
      '/api/v1/reviews?status=P&page=2&pageSize=20&sort=businessKey%2Cdesc&assignmentScope=assigned&query=APP-001&operationType=CUSTOMER_CREATE',
    )
    expect(fetchMock.mock.calls[0]?.[1]).toEqual(
      expect.objectContaining({ signal: controller.signal, credentials: 'same-origin' }),
    )
  })

  it('cursor 查詢固定使用 reviewId 並保留覆核篩選條件', async () => {
    const fetchMock = successfulPageFetch()
    vi.stubGlobal('fetch', fetchMock)

    await reviewApi.findPendingCursor({
      cursor: 'next-token',
      pageSize: 50,
      sortDirection: 'asc',
      query: 'APP-001',
      operationType: 'CUSTOMER_CREATE',
    })

    expect(String(fetchMock.mock.calls[0]?.[0])).toContain(
      'status=P&cursor=next-token&pageSize=50&sort=reviewId%2Casc&assignmentScope=assigned&query=APP-001&operationType=CUSTOMER_CREATE',
    )
  })

  it('ADMIN 轉派使用案件資源並送出新覆核人員 ID', async () => {
    const fetchMock = successfulPageFetch()
    vi.stubGlobal('fetch', fetchMock)

    await reviewApi.reassign('review-001', 'reviewer-002')

    expect(String(fetchMock.mock.calls[0]?.[0])).toContain('/api/v1/reviews/review-001/reassign')
    const options = fetchMock.mock.calls[0]?.[1] as RequestInit
    expect(options.method).toBe('POST')
    expect(JSON.parse(String(options.body))).toEqual({ assignedReviewerId: 'reviewer-002' })
  })
})

/** 建立符合 ResponseBodyDto 的空分頁回應。 */
function successfulPageFetch() {
  return vi.fn().mockImplementation(() =>
    Promise.resolve(
      Response.json({
        success: true,
        data: {
          items: [],
          totalItems: 0,
          page: 1,
          pageSize: 10,
          totalPages: 0,
          nextCursor: null,
          hasNext: false,
        },
      }),
    ),
  )
}
