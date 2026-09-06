import { get, jsonRequest } from '../../../shared/api/apiClient'
import type {
  PolicyReversalPage,
  PolicyReversalPreview,
  PolicyReversalRequest,
} from '../types/policyReversal'
import type { ReviewSubmissionResult } from '../../review/types/review'
import { reviewAssignmentHeaders } from '../../../shared/api/reviewerDirectoryApi'

export const policyReversalApi = {
  list(page = 1, pageSize = 10, sort = 'policyNo,asc'): Promise<PolicyReversalPage> {
    const params = new URLSearchParams({ page: String(page), pageSize: String(pageSize), sort })
    return get(`/api/v1/new-contract/policy-reversals?${params.toString()}`)
  },
  preview(policyNo: string): Promise<PolicyReversalPreview> {
    return get(`/api/v1/new-contract/policy-reversals/${encodeURIComponent(policyNo)}/preview`)
  },
  execute(
    command: PolicyReversalRequest,
    idempotencyKey: string,
    assignedReviewerId: string,
  ): Promise<ReviewSubmissionResult> {
    return jsonRequest('/api/v1/new-contract/policy-reversals', 'POST', command, {
      'Idempotency-Key': idempotencyKey,
      ...reviewAssignmentHeaders(assignedReviewerId),
    })
  },
}
