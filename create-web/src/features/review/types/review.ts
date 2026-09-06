import type { PageResult } from '../../../shared/types/common'

/** 覆核 feature 的 transport contract。 */
export interface ReviewSubmissionResult {
  reviewId: string
  operationType: string
  operationDescription: string
  businessKey: string
  reviewStatus: string
  assignedReviewerId: string
  submittedAt: string
}

export interface ReviewSummary extends ReviewSubmissionResult {
  makerId: string
  assignedAt: string
  reviewerId: string | null
  reviewedAt: string | null
}

export interface ReviewDetail extends ReviewSummary {
  reviewComment: string | null
  payload: Record<string, unknown>
  fieldLabels: Record<string, string>
  fieldValueLabels: Record<string, Record<string, string>>
  result: Record<string, unknown> | null
}

export type ReviewPageResult = PageResult<ReviewSummary>

/** 後端覆核資料字典提供的英文代碼與繁中名稱。 */
export interface ReviewOperationOption {
  value: string
  label: string
}

export interface ReviewAssigneeOption {
  userId: string
  userName: string
}
