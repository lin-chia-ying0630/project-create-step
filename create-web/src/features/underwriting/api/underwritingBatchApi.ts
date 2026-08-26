import { get, jsonRequest } from '../../../shared/api/apiClient'
import type {
  UnderwritingBatchExecutionSummary,
  UnderwritingBatchRequest,
} from '../types/underwritingBatch'
import type { ReviewSubmissionResult } from '../../review/types/review'

export const underwritingBatchApi = {
  enqueue(
    command: UnderwritingBatchRequest,
    idempotencyKey: string,
  ): Promise<ReviewSubmissionResult> {
    return jsonRequest('/api/v1/new-contract/underwriting-batch/requests', 'POST', command, {
      'Idempotency-Key': idempotencyKey,
    })
  },
  latestExecutions(): Promise<UnderwritingBatchExecutionSummary[]> {
    return get('/api/v1/new-contract/underwriting-batch/executions?page=1&pageSize=20')
  },
}
