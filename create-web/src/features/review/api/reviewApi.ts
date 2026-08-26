import { get, jsonRequest } from '../../../shared/api/apiClient'
import type { ReviewDetail, ReviewOperationOption, ReviewPageResult } from '../types/review'
import type { CursorPageOptions } from '../../../shared/types/common'

export interface ReviewCursorQuery extends CursorPageOptions {
  query?: string
  operationType?: string
}

export const reviewApi = {
  /** 取得後端唯一維護的覆核功能英文代碼與繁中名稱。 */
  findOperationOptions(): Promise<ReviewOperationOption[]> {
    return get('/api/v1/reviews/operation-types')
  },
  /** 取得覆核待辦清單。 */
  findPending(
    page = 1,
    pageSize = 10,
    sort = 'reviewId,asc',
    query = '',
    operationType = '',
    signal?: AbortSignal,
  ): Promise<ReviewPageResult> {
    const params = new URLSearchParams({
      status: 'P',
      page: String(page),
      pageSize: String(pageSize),
      sort,
    })
    if (query) params.set('query', query)
    if (operationType) params.set('operationType', operationType)
    return get(`/api/v1/reviews?${params.toString()}`, { signal })
  },
  /** 使用 reviewId keyset cursor 取得待覆核案件；既有 page 方法與參數順序維持不變。 */
  findPendingCursor(
    options: ReviewCursorQuery = {},
    signal?: AbortSignal,
  ): Promise<ReviewPageResult> {
    const params = new URLSearchParams({
      status: 'P',
      cursor: options.cursor ?? '',
      pageSize: String(options.pageSize ?? 10),
      sort: `reviewId,${options.sortDirection ?? 'asc'}`,
    })
    if (options.query) params.set('query', options.query)
    if (options.operationType) params.set('operationType', options.operationType)
    return get(`/api/v1/reviews?${params.toString()}`, { signal })
  },
  /** 取得單筆覆核案件與解密後明細。 */
  findById(reviewId: string): Promise<ReviewDetail> {
    return get(`/api/v1/reviews/${encodeURIComponent(reviewId)}`)
  },
  /** 核准案件並在後端交易中套用正式異動。 */
  approve(reviewId: string, comment: string): Promise<ReviewDetail> {
    return jsonRequest(
      `/api/v1/reviews/${encodeURIComponent(reviewId)}/approve`,
      'POST',
      { comment: comment || null },
      { 'X-Request-ID': crypto.randomUUID() },
    )
  },
  /** 退回案件且不修改正式資料。 */
  reject(reviewId: string, comment: string): Promise<ReviewDetail> {
    return jsonRequest(
      `/api/v1/reviews/${encodeURIComponent(reviewId)}/reject`,
      'POST',
      { comment: comment || null },
      { 'X-Request-ID': crypto.randomUUID() },
    )
  },
}
