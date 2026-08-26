import type { PageResult } from '../../../shared/types/common'

export interface UnderwritingReviewPreview {
  applicationNo: string
  policyNo: string | null
  underwritingCaseNo: string
  productCode: string
  applicationDate: string
  requestedEffectiveDate: string
  currencyCode: string
  sumAssuredAmount: string
  premiumAmount: string
  newContractStageCode: string
  newContractStageNameEn: string
  newContractStageDescriptionZhTw: string
  currentDecisionCode: string | null
  currentContractStatusCode: string | null
  currentContractStatusDescription: string
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  reviewerId: string | null
  reviewedAt: string | null
  recordVersion: number
}

export interface UnderwritingReviewSummary {
  applicationNo: string
  policyNo: string | null
  underwritingCaseNo: string
  productCode: string
  applicationDate: string
  requestedEffectiveDate: string
  newContractStageCode: string
  newContractStageNameEn: string
  newContractStageDescriptionZhTw: string
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  reviewerId: string | null
  reviewedAt: string | null
}

export type UnderwritingReviewPage = PageResult<UnderwritingReviewSummary>

export interface UnderwritingOutcomeOption {
  decisionCode: string
  decisionDescription: string
  newContractStageCode: string
  newContractStageNameEn: string
  newContractStageDescriptionZhTw: string
  contractStatusCode: string
  contractStatusDescription: string
  insurable: boolean
}

export interface UnderwritingDecisionRequest {
  applicationNo: string
  decisionCode: string
  reasonCode: string
  reasonDescription: string
  expectedVersion: number
}
