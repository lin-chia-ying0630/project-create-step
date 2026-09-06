import { get, jsonRequest } from '../../../shared/api/apiClient'
import type { ReviewSubmissionResult } from '../../review/types/review'
import type { CursorPageOptions } from '../../../shared/types/common'
import { reviewAssignmentHeaders } from '../../../shared/api/reviewerDirectoryApi'
import type {
  CreateCustomerRequest,
  CustomerEditDetail,
  CustomerPage,
  DeleteCustomerRequest,
  UpdateCustomerRequest,
} from '../types/customer'

export interface CustomerCursorQuery extends CursorPageOptions {
  query?: string
}

export const customerApi = {
  /** 取得不含敏感身分與聯絡資料的客戶摘要清單。 */
  findPage(query = '', page = 1, pageSize = 10, sort = 'customerId,asc'): Promise<CustomerPage> {
    const params = new URLSearchParams({
      query,
      page: String(page),
      pageSize: String(pageSize),
      sort,
    })
    return get(`/api/v1/customers?${params.toString()}`)
  },
  /** 使用 customerId keyset cursor 查詢；空 cursor 代表第一頁，既有 page 呼叫不受影響。 */
  findCursor(options: CustomerCursorQuery = {}): Promise<CustomerPage> {
    const params = new URLSearchParams({
      query: options.query ?? '',
      cursor: options.cursor ?? '',
      pageSize: String(options.pageSize ?? 10),
      sort: `customerId,${options.sortDirection ?? 'asc'}`,
    })
    return get(`/api/v1/customers?${params.toString()}`)
  },
  /** 送出客戶建立覆核案件，核准前不建立客戶主檔。 */
  create(
    command: CreateCustomerRequest,
    assignedReviewerId: string,
  ): Promise<ReviewSubmissionResult> {
    return jsonRequest('/api/v1/customers', 'POST', command, {
      'Idempotency-Key': crypto.randomUUID(),
      ...reviewAssignmentHeaders(assignedReviewerId),
    })
  },
  /** 授權解密自然人目前有效資料，供調整表單回填。 */
  findEditDetail(customerId: string): Promise<CustomerEditDetail> {
    return get(`/api/v1/customers/${encodeURIComponent(customerId)}/edit`)
  },
  /** 授權查詢自然人或公司行號完整資料，供共用唯讀視窗呈現。 */
  findDetail(customerId: string): Promise<CustomerEditDetail> {
    return get(`/api/v1/customers/${encodeURIComponent(customerId)}`)
  },
  /** 送出包含異動前後快照的客戶修改覆核案件。 */
  update(
    customerId: string,
    command: UpdateCustomerRequest,
    assignedReviewerId: string,
  ): Promise<ReviewSubmissionResult> {
    return jsonRequest(`/api/v1/customers/${encodeURIComponent(customerId)}`, 'PUT', command, {
      'Idempotency-Key': crypto.randomUUID(),
      ...reviewAssignmentHeaders(assignedReviewerId),
    })
  },
  /** 送出客戶邏輯刪除覆核案件，核准前正式資料維持啟用。 */
  delete(
    customerId: string,
    command: DeleteCustomerRequest,
    assignedReviewerId: string,
  ): Promise<ReviewSubmissionResult> {
    return jsonRequest(`/api/v1/customers/${encodeURIComponent(customerId)}`, 'DELETE', command, {
      'Idempotency-Key': crypto.randomUUID(),
      ...reviewAssignmentHeaders(assignedReviewerId),
    })
  },
}
