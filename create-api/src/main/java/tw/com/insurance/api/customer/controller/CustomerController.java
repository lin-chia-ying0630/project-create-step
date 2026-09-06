package tw.com.insurance.api.customer.controller;

import static tw.com.insurance.api.customer.dto.CustomerDtos.CreateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerPage;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerEditDetail;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerCreateReviewPayload;
import static tw.com.insurance.api.customer.dto.CustomerDtos.UpdateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.DeleteCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeleteReviewPayload;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tw.com.insurance.api.common.ResponseBodyDto;
import tw.com.insurance.api.common.ApiSuccessCode;
import tw.com.insurance.api.common.util.RequestIdResolver;
import tw.com.insurance.api.review.application.ReviewBusinessKey;
import tw.com.insurance.api.review.application.ReviewOperationType;
import tw.com.insurance.api.review.application.ReviewSubmissionResult;
import tw.com.insurance.api.review.application.ReviewSubmissionService;
import tw.com.insurance.api.review.application.ReviewSubmissionHeaders;
import tw.com.insurance.api.customer.service.CustomerService;

@RestController
@RequestMapping("/api/v1/customers")
public class CustomerController {
	private final ReviewSubmissionService service;
	private final CustomerService customerService;
	public CustomerController(ReviewSubmissionService service, CustomerService customerService) {
		this.service = service;
		this.customerService = customerService;
	}
	/** 客戶資料只建立覆核案件，核准前不寫入客戶主檔。 */
	@PostMapping
	ResponseBodyDto<ReviewSubmissionResult> create(@Valid @RequestBody CreateCustomerRequest request,
			@AuthenticationPrincipal Jwt jwt,
			@RequestHeader(ReviewSubmissionHeaders.ASSIGNED_REVIEWER_ID) String assignedReviewerId) {
		customerService.validateForSubmission(request);
		String businessKey = ReviewBusinessKey.sensitive(request.identityTypeCode(), request.identityNo());
		return ResponseBodyDto.success(ApiSuccessCode.CUSTOMER_CREATE_SUBMITTED,
				service.submit(ReviewOperationType.CUSTOMER_CREATE, businessKey,
						new CustomerCreateReviewPayload(null, request), jwt.getSubject(), assignedReviewerId));
	}
	/** 初次進入客戶建立畫面即列出十筆客戶摘要。 */
	@GetMapping
	ResponseBodyDto<CustomerPage> findPage(@RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "") String query, @RequestParam(defaultValue = "10") int pageSize,
			@RequestParam(defaultValue = "customerId,asc") String sort, @RequestParam(required = false) String cursor) {
		return ResponseBodyDto.success(ApiSuccessCode.CUSTOMERS_QUERIED,
				customerService.findPage(query, page, pageSize, sort, cursor));
	}
	/** 解密並回傳自然人目前有效資料供調整表單回填，同時留下敏感查詢稽核。 */
	@GetMapping("/{customerId}/edit")
	ResponseBodyDto<CustomerEditDetail> findEditDetail(@PathVariable String customerId,
			@AuthenticationPrincipal Jwt jwt,
			@RequestHeader(value = "X-Request-ID", required = false) String requestId) {
		return ResponseBodyDto.success(ApiSuccessCode.CUSTOMER_EDIT_DETAIL_QUERIED,
				customerService.findEditDetail(customerId, jwt.getSubject(), RequestIdResolver.resolve(requestId)));
	}

	/** 授權解密自然人或公司行號完整資料供共用查詢視窗呈現，並留下敏感查詢稽核。 */
	@GetMapping("/{customerId}")
	ResponseBodyDto<CustomerEditDetail> findDetail(@PathVariable String customerId, @AuthenticationPrincipal Jwt jwt,
			@RequestHeader(value = "X-Request-ID", required = false) String requestId) {
		return ResponseBodyDto.success(ApiSuccessCode.CUSTOMER_DETAIL_QUERIED,
				customerService.findDetail(customerId, jwt.getSubject(), RequestIdResolver.resolve(requestId)));
	}

	/** 驗證並建立含異動前後快照的客戶修改覆核案件，核准前不更新正式資料。 */
	@PutMapping("/{customerId}")
	ResponseBodyDto<ReviewSubmissionResult> update(@PathVariable String customerId,
			@Valid @RequestBody UpdateCustomerRequest request, @AuthenticationPrincipal Jwt jwt,
			@RequestHeader(value = "X-Request-ID", required = false) String requestId,
			@RequestHeader(ReviewSubmissionHeaders.ASSIGNED_REVIEWER_ID) String assignedReviewerId) {
		var payload = customerService.prepareUpdate(customerId, request, jwt.getSubject(),
				RequestIdResolver.resolve(requestId));
		return ResponseBodyDto.success(ApiSuccessCode.CUSTOMER_UPDATE_SUBMITTED, service.submit(
				ReviewOperationType.CUSTOMER_UPDATE, customerId, payload, jwt.getSubject(), assignedReviewerId));
	}

	/** 建立客戶邏輯刪除覆核案件；核准前正式客戶仍保持啟用。 */
	@DeleteMapping("/{customerId}")
	ResponseBodyDto<ReviewSubmissionResult> delete(@PathVariable String customerId,
			@Valid @RequestBody DeleteCustomerRequest request, @AuthenticationPrincipal Jwt jwt,
			@RequestHeader(value = "X-Request-ID", required = false) String requestId,
			@RequestHeader(ReviewSubmissionHeaders.ASSIGNED_REVIEWER_ID) String assignedReviewerId) {
		CustomerDeleteReviewPayload payload = customerService.prepareDelete(customerId, request, jwt.getSubject(),
				RequestIdResolver.resolve(requestId));
		return ResponseBodyDto.success(ApiSuccessCode.CUSTOMER_DELETE_SUBMITTED, service.submit(
				ReviewOperationType.CUSTOMER_DELETE, customerId, payload, jwt.getSubject(), assignedReviewerId));
	}
}
