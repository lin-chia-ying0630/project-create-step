import { afterEach, describe, expect, it, vi } from 'vitest'
import { customerApi } from './customerApi'

describe('customerApi pagination compatibility', () => {
  afterEach(() => vi.unstubAllGlobals())

  it('既有 page 呼叫維持 page 與 sort 查詢參數', async () => {
    const fetchMock = successfulPageFetch()
    vi.stubGlobal('fetch', fetchMock)

    await customerApi.findPage('customer-001', 2, 20, 'customerName,desc')

    expect(String(fetchMock.mock.calls[0]?.[0])).toContain(
      '/api/v1/customers?query=customer-001&page=2&pageSize=20&sort=customerName%2Cdesc',
    )
  })

  it('cursor 第一頁與下一頁都使用 customerId 穩定排序', async () => {
    const fetchMock = successfulPageFetch()
    vi.stubGlobal('fetch', fetchMock)

    await customerApi.findCursor({ query: '測試客戶', pageSize: 20, sortDirection: 'desc' })
    await customerApi.findCursor({ cursor: 'next-token', pageSize: 20, sortDirection: 'desc' })

    expect(String(fetchMock.mock.calls[0]?.[0])).toContain(
      'cursor=&pageSize=20&sort=customerId%2Cdesc',
    )
    expect(String(fetchMock.mock.calls[1]?.[0])).toContain(
      'cursor=next-token&pageSize=20&sort=customerId%2Cdesc',
    )
  })

  it('完整查詢與刪除使用相同客戶資源路徑', async () => {
    const fetchMock = successfulPageFetch()
    vi.stubGlobal('fetch', fetchMock)

    await customerApi.findDetail('customer-001')
    await customerApi.delete('customer-001', { recordVersion: 3 }, 'reviewer-001')

    expect(String(fetchMock.mock.calls[0]?.[0])).toContain('/api/v1/customers/customer-001')
    const deleteOptions = fetchMock.mock.calls[1]?.[1] as RequestInit
    expect(deleteOptions).toEqual(expect.objectContaining({ method: 'DELETE' }))
    expect((deleteOptions.headers as Record<string, string>)['X-Assigned-Reviewer-ID']).toBe(
      'reviewer-001',
    )
    expect(JSON.parse(String(deleteOptions.body))).toEqual({ recordVersion: 3 })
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
