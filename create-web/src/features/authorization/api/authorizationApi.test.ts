import { afterEach, describe, expect, it, vi } from 'vitest'
import { authorizationApi } from './authorizationApi'

describe('authorizationApi reviewer contract', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('查詢條件經過編碼並送至覆核人員 API', async () => {
    const fetchMock = successfulFetch([])
    vi.stubGlobal('fetch', fetchMock)

    await authorizationApi.reviewers(' 王 覆核 ')

    expect(String(fetchMock.mock.calls[0]?.[0])).toContain(
      '/api/v1/authorization/reviewers?query=%E7%8E%8B%20%E8%A6%86%E6%A0%B8',
    )
  })

  it('新增修改刪除共用覆核人員資源路徑', async () => {
    const fetchMock = successfulFetch(true)
    vi.stubGlobal('fetch', fetchMock)

    await authorizationApi.createReviewer({ userId: 'reviewer-02' })
    await authorizationApi.updateReviewer('reviewer-02', { userName: '王大明' })
    await authorizationApi.deleteReviewer('reviewer-02')

    expect(fetchMock.mock.calls.map((call) => (call[1] as RequestInit).method)).toEqual([
      'POST',
      'PUT',
      'DELETE',
    ])
    expect(String(fetchMock.mock.calls[1]?.[0])).toContain('/authorization/reviewers/reviewer-02')
    expect(String(fetchMock.mock.calls[2]?.[0])).toContain('/authorization/reviewers/reviewer-02')
  })
})

/** 建立符合 ResponseBodyDto 的成功回應。 */
function successfulFetch(data: unknown) {
  return vi.fn().mockImplementation(() => Promise.resolve(Response.json({ success: true, data })))
}
