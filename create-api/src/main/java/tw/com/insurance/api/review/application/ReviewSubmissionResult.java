package tw.com.insurance.api.review.application;

import java.time.LocalDateTime;

/** 跨模組送審完成後回傳的穩定 application contract。 */
public record ReviewSubmissionResult(String reviewId, String operationType, String operationDescription,
		String businessKey, String reviewStatus, String assignedReviewerId, LocalDateTime submittedAt) {
}
