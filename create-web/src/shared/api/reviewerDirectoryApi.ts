import { get } from './apiClient'

export interface ReviewerOption {
  userId: string
  userName: string
}

export const ASSIGNED_REVIEWER_HEADER = 'X-Assigned-Reviewer-ID'

/** 建立各送審 API 共用的覆核指派 header。 */
export function reviewAssignmentHeaders(assignedReviewerId: string): Record<string, string> {
  return { [ASSIGNED_REVIEWER_HEADER]: assignedReviewerId.trim() }
}

/** 跨功能共用的有效覆核人員候選查詢。 */
export const reviewerDirectoryApi = {
  findCandidates(query = '', signal?: AbortSignal): Promise<ReviewerOption[]> {
    return get(
      `/api/v1/authorization/reviewers?query=${encodeURIComponent(query.trim())}`,
      signal ? { signal } : undefined,
    )
  },
}
