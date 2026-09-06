package tw.com.insurance.api.review.application;

/** 提供業務模組建立 Maker-Checker 覆核案件的最小 application contract。 */
public interface ReviewSubmissionService {
	/** 建立加密覆核案件與待審防重鎖，核准前不得異動正式業務資料。 */
	ReviewSubmissionResult submit(ReviewOperationType operationType, String businessKey, Object payload, String makerId,
			String assignedReviewerId);
}
