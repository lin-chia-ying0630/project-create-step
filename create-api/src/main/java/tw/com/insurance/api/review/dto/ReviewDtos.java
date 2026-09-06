package tw.com.insurance.api.review.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** 覆核 API 的 request／response transport contract。 */
public final class ReviewDtos {
	private ReviewDtos() {
	}
	public record ReviewSummary(String reviewId, String operationType, String operationDescription, String businessKey,
			String reviewStatus, String makerId, LocalDateTime submittedAt, String assignedReviewerId,
			LocalDateTime assignedAt, String reviewerId, LocalDateTime reviewedAt) {
	}
	public record ReviewDetail(String reviewId, String operationType, String operationDescription, String businessKey,
			String reviewStatus, String makerId, LocalDateTime submittedAt, String assignedReviewerId,
			LocalDateTime assignedAt, String reviewerId, String reviewComment, LocalDateTime reviewedAt,
			JsonNode payload, Map<String, String> fieldLabels, Map<String, Map<String, String>> fieldValueLabels,
			JsonNode result) {
	}
	public record ReviewDecisionRequest(@Size(max = 500) String comment) {
	}
	/** 同時支援既有 page 與選用 cursor 的覆核清單回應。 */
	public record ReviewPageResult(List<ReviewSummary> items, long totalItems, int page, int pageSize, int totalPages,
			String nextCursor, boolean hasNext) {
	}
	public record ReviewOperationOption(String value, String label) {
	}
	public record ReviewAssigneeOption(String userId, String userName) {
	}
	public record ReassignReviewRequest(@NotBlank @Size(max = 100) String assignedReviewerId) {
	}
}
