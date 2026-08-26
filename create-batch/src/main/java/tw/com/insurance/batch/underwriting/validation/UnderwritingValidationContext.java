package tw.com.insurance.batch.underwriting.validation;

import tw.com.insurance.batch.underwriting.domain.ApplicationCandidate;

/** 提供核保檢核需要的候選資料與持久層狀態快照，不讓規則直接查詢資料庫。 */
public record UnderwritingValidationContext(ApplicationCandidate candidate, String applicationStatus,
		String initialPremiumMatchStatus, String policyNo) {
}
