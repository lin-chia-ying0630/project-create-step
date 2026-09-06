package tw.com.insurance.api.review.service;

import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewDecisionRequest;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewDetail;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewPageResult;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewOperationOption;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReassignReviewRequest;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewAssigneeOption;
import java.util.List;
import tw.com.insurance.api.review.application.ReviewSubmissionService;

/** 提供跨功能 Maker-Checker 送審、查詢與決行能力。 */
public interface ReviewService extends ReviewSubmissionService {
	/** cursor 為 null 時使用 page；空字串代表 cursor 第一頁。 */
	ReviewPageResult findPage(String reviewerId, String status, int page, int pageSize, String sort, String query,
			String operationType, String cursor, String assignmentScope);
	List<ReviewOperationOption> findOperationOptions(String reviewerId);
	ReviewDetail findById(String reviewId, String reviewerId);
	ReviewDetail approve(String reviewId, ReviewDecisionRequest request, String reviewerId, String requestId);
	ReviewDetail reject(String reviewId, ReviewDecisionRequest request, String reviewerId, String requestId);
	List<ReviewAssigneeOption> findAssigneeOptions(String reviewId, String operatorId, String query);
	ReviewDetail reassign(String reviewId, ReassignReviewRequest request, String operatorId, String requestId);
}
