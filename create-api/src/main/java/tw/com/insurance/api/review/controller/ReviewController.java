package tw.com.insurance.api.review.controller;

import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewDecisionRequest;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewDetail;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewPageResult;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewOperationOption;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReassignReviewRequest;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewAssigneeOption;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tw.com.insurance.api.common.ApiSuccessCode;
import tw.com.insurance.api.common.ResponseBodyDto;
import tw.com.insurance.api.common.util.RequestIdResolver;
import tw.com.insurance.api.review.service.ReviewService;

/** 提供覆核待辦、明細、核准與退回 API。 */
@Validated
@RestController
@RequestMapping("/api/v1/reviews")
public class ReviewController {
	private final ReviewService service;

	public ReviewController(ReviewService service) {
		this.service = service;
	}

	/** 查詢指定狀態的覆核案件。 */
	@GetMapping
	public ResponseBodyDto<ReviewPageResult> findPage(@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "P") String status, @RequestParam(defaultValue = "1") @Min(1) int page,
			@RequestParam(defaultValue = "10") @Min(1) @Max(100) int pageSize,
			@RequestParam(defaultValue = "reviewId,asc") String sort,
			@RequestParam(defaultValue = "") @Size(max = 200) String query,
			@RequestParam(defaultValue = "") @Size(max = 64) String operationType,
			@RequestParam(required = false) @Size(max = 1024) String cursor,
			@RequestParam(defaultValue = "assigned") @Size(max = 16) String assignmentScope) {
		return ResponseBodyDto.success(ApiSuccessCode.REVIEWS_QUERIED, service.findPage(jwt.getSubject(), status, page,
				pageSize, sort, query, operationType, cursor, assignmentScope));
	}

	/** 取得覆核功能的英文代碼與繁中顯示名稱資料字典。 */
	@GetMapping("/operation-types")
	public ResponseBodyDto<List<ReviewOperationOption>> findOperationOptions(@AuthenticationPrincipal Jwt jwt) {
		return ResponseBodyDto.success(ApiSuccessCode.REVIEW_OPERATION_TYPES_QUERIED,
				service.findOperationOptions(jwt.getSubject()));
	}

	/** 取得單筆覆核內容。 */
	@GetMapping("/{reviewId}")
	public ResponseBodyDto<ReviewDetail> findById(@PathVariable @NotBlank String reviewId,
			@AuthenticationPrincipal Jwt jwt) {
		return ResponseBodyDto.success(ApiSuccessCode.REVIEW_DETAIL_QUERIED,
				service.findById(reviewId, jwt.getSubject()));
	}

	/** 核准並套用正式業務異動。 */
	@PostMapping("/{reviewId}/approve")
	public ResponseBodyDto<ReviewDetail> approve(@PathVariable @NotBlank String reviewId,
			@Valid @RequestBody ReviewDecisionRequest request, @AuthenticationPrincipal Jwt jwt,
			@RequestHeader(value = "X-Request-ID", required = false) String requestId) {
		return ResponseBodyDto.success(ApiSuccessCode.REVIEW_APPROVED,
				service.approve(reviewId, request, jwt.getSubject(), RequestIdResolver.resolve(requestId)));
	}

	/** 退回案件且不異動正式業務資料。 */
	@PostMapping("/{reviewId}/reject")
	public ResponseBodyDto<ReviewDetail> reject(@PathVariable @NotBlank String reviewId,
			@Valid @RequestBody ReviewDecisionRequest request, @AuthenticationPrincipal Jwt jwt,
			@RequestHeader(value = "X-Request-ID", required = false) String requestId) {
		return ResponseBodyDto.success(ApiSuccessCode.REVIEW_REJECTED,
				service.reject(reviewId, request, jwt.getSubject(), RequestIdResolver.resolve(requestId)));
	}

	/** 供授權管理員查詢排除原送審人的有效轉派候選人。 */
	@GetMapping("/{reviewId}/assignee-options")
	public ResponseBodyDto<List<ReviewAssigneeOption>> findAssigneeOptions(@PathVariable @NotBlank String reviewId,
			@RequestParam(defaultValue = "") @Size(max = 100) String query, @AuthenticationPrincipal Jwt jwt) {
		return ResponseBodyDto.success(ApiSuccessCode.REVIEW_ASSIGNEES_QUERIED,
				service.findAssigneeOptions(reviewId, jwt.getSubject(), query));
	}

	/** 由授權管理員將待覆核案件轉派給另一位合格覆核人員。 */
	@PostMapping("/{reviewId}/reassign")
	public ResponseBodyDto<ReviewDetail> reassign(@PathVariable @NotBlank String reviewId,
			@Valid @RequestBody ReassignReviewRequest request, @AuthenticationPrincipal Jwt jwt,
			@RequestHeader(value = "X-Request-ID", required = false) String requestId) {
		return ResponseBodyDto.success(ApiSuccessCode.REVIEW_REASSIGNED,
				service.reassign(reviewId, request, jwt.getSubject(), RequestIdResolver.resolve(requestId)));
	}
}
