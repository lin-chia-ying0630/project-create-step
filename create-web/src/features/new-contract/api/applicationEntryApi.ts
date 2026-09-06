import { jsonRequest, request } from '../../../shared/api/apiClient'
import type {
  ApplicationQueryPage,
  ApplicationQueryResult,
  CreateApplicationRequest,
  PaymentInstrumentValidationRequest,
  PaymentInstrumentValidationResult,
} from '../types/applicationEntry'
import type { ReviewSubmissionResult } from '../../review/types/review'
import { reviewAssignmentHeaders } from '../../../shared/api/reviewerDirectoryApi'
export const applicationEntryApi = {
  validatePaymentInstrument(
    command: PaymentInstrumentValidationRequest,
  ): Promise<PaymentInstrumentValidationResult> {
    return jsonRequest('/api/v1/new-contract/payment-instruments/validate', 'POST', command)
  },
  create(
    command: CreateApplicationRequest,
    assignedReviewerId: string,
  ): Promise<ReviewSubmissionResult> {
    return jsonRequest(
      '/api/v1/new-contract/applications',
      'POST',
      command,
      reviewAssignmentHeaders(assignedReviewerId),
    )
  },
  reservePolicyNumber(
    applicationNo: string,
    assignedReviewerId: string,
  ): Promise<ReviewSubmissionResult> {
    return request(
      `/api/v1/new-contract/applications/${encodeURIComponent(applicationNo)}/policy-number`,
      { method: 'POST', headers: reviewAssignmentHeaders(assignedReviewerId) },
    )
  },
  query(query: string): Promise<ApplicationQueryResult[]> {
    return request(`/api/v1/new-contract/applications/query/${encodeURIComponent(query)}`)
  },
  queryPage(
    query = '',
    page = 1,
    pageSize = 10,
    sort = 'applicationNo,asc',
  ): Promise<ApplicationQueryPage> {
    const params = new URLSearchParams({
      query,
      page: String(page),
      pageSize: String(pageSize),
      sort,
    })
    return request(`/api/v1/new-contract/applications/query?${params.toString()}`)
  },
}
