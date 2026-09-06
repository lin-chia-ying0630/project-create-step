import { get, jsonRequest } from '../../../shared/api/apiClient'
import type {
  UnderwritingBatchExecutionSummary,
  UnderwritingBatchRequest,
} from '../types/underwritingBatch'
import type { ReviewSubmissionResult } from '../../review/types/review'
import { reviewAssignmentHeaders } from '../../../shared/api/reviewerDirectoryApi'

export const underwritingBatchApi = {
  enqueue(
    command: UnderwritingBatchRequest,
    idempotencyKey: string,
    assignedReviewerId: string,
  ): Promise<ReviewSubmissionResult> {
    return jsonRequest('/api/v1/new-contract/underwriting-batch/requests', 'POST', command, {
      'Idempotency-Key': idempotencyKey,
      ...reviewAssignmentHeaders(assignedReviewerId),
    })
  },
  latestExecutions(): Promise<UnderwritingBatchExecutionSummary[]> {
    return get('/api/v1/new-contract/underwriting-batch/executions?page=1&pageSize=20')
  },
}
