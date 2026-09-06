package tw.com.insurance.api.authorization.application;

import java.util.List;

/** 提供各業務 application use case 執行角色授權檢查的公開契約。 */
public interface AuthorizationGuard {
	/**
	 * 確認使用者具有指定有效角色，否則拒絕執行。
	 *
	 * @param userId 已驗證的使用者識別碼
	 * @param role 必要的固定系統角色
	 */
	void requireRole(String userId, SystemRole role);

	/** 驗證目標為啟用中的覆核人員，且不是本案送審人。 */
	void requireAssignableReviewer(String makerId, String reviewerId);

	/** 查詢啟用中的覆核人員，並排除不得覆核本案的送審人。 */
	List<ReviewerCandidate> findAssignableReviewersExcluding(String excludedUserId, String query);
}
