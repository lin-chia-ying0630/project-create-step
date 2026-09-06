import { get, jsonRequest } from '../../../shared/api/apiClient'
import type { PremiumDuePreview, RemittanceSlipRequest } from '../types/premiumPayment'
import type { ReviewSubmissionResult } from '../../review/types/review'
import { reviewAssignmentHeaders } from '../../../shared/api/reviewerDirectoryApi'
export const premiumPaymentApi = {
  getDue(applicationNo: string): Promise<PremiumDuePreview> {
    return get(
      `/api/v1/new-contract/applications/${encodeURIComponent(applicationNo)}/initial-premium`,
    )
  },
  /** 新增送金單並送交覆核，核准後由後端完成銷帳。 */
  createRemittanceSlip(
    command: RemittanceSlipRequest,
    key: string,
    assignedReviewerId: string,
  ): Promise<ReviewSubmissionResult> {
    return jsonRequest('/api/v1/new-contract/remittance-slips', 'POST', command, {
      'Idempotency-Key': key,
      ...reviewAssignmentHeaders(assignedReviewerId),
    })
  },
}
