package tw.com.insurance.api.customer.controller;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CreateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerCreateReviewPayload;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerUpdateReviewPayload;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeleteReviewPayload;
import static tw.com.insurance.api.customer.dto.CustomerDtos.DeleteCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.UpdateCustomerRequest;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.oauth2.jwt.Jwt;
import tw.com.insurance.api.customer.service.CustomerService;
import tw.com.insurance.api.review.application.ReviewOperationType;
import tw.com.insurance.api.review.application.ReviewSubmissionService;

class CustomerControllerTest {
	/** cursor 查詢參數必須由 Controller 原樣交給 Service，不在 HTTP 層解析 token。 */
	@Test
	void customerQueryForwardsOptionalCursor() {
		ReviewSubmissionService reviewService = mock(ReviewSubmissionService.class);
		CustomerService customerService = mock(CustomerService.class);

		new CustomerController(reviewService, customerService).findPage(1, "", 20, "customerId,desc", "cursor-token");

		verify(customerService).findPage("", 1, 20, "customerId,desc", "cursor-token");
	}

	@Test
	void customerDetailUsesAuthenticatedOperatorForSensitiveAudit() {
		ReviewSubmissionService reviewService = mock(ReviewSubmissionService.class);
		CustomerService customerService = mock(CustomerService.class);
		Jwt jwt = mock(Jwt.class);
		when(jwt.getSubject()).thenReturn("query-user");

		new CustomerController(reviewService, customerService).findDetail("customer-001", jwt, "request-001");

		verify(customerService).findDetail("customer-001", "query-user", "request-001");
	}

	@Test
	void validatesCustomerBeforeCreatingReviewCase() {
		ReviewSubmissionService reviewService = mock(ReviewSubmissionService.class);
		CustomerService customerService = mock(CustomerService.class);
		Jwt jwt = mock(Jwt.class);
		CreateCustomerRequest request = validRequest("A123456789");
		when(jwt.getSubject()).thenReturn("maker-001");

		new CustomerController(reviewService, customerService).create(request, jwt, "reviewer-001");

		InOrder order = inOrder(customerService, reviewService);
		order.verify(customerService).validateForSubmission(request);
		order.verify(reviewService).submit(eq(ReviewOperationType.CUSTOMER_CREATE), anyString(),
				eq(new CustomerCreateReviewPayload(null, request)), eq("maker-001"), eq("reviewer-001"));
	}

	@Test
	void customerUpdateStoresBeforeAndAfterSnapshotInReviewCase() {
		ReviewSubmissionService reviewService = mock(ReviewSubmissionService.class);
		CustomerService customerService = mock(CustomerService.class);
		Jwt jwt = mock(Jwt.class);
		CreateCustomerRequest before = validRequest("A123456789");
		CreateCustomerRequest after = validRequest("A123456789");
		UpdateCustomerRequest request = new UpdateCustomerRequest(3L, after);
		CustomerUpdateReviewPayload payload = new CustomerUpdateReviewPayload("customer-001", 3L, before, after);
		when(jwt.getSubject()).thenReturn("maker-001");
		when(customerService.prepareUpdate(eq("customer-001"), eq(request), eq("maker-001"), anyString()))
				.thenReturn(payload);

		new CustomerController(reviewService, customerService).update("customer-001", request, jwt, null,
				"reviewer-001");

		InOrder order = inOrder(customerService, reviewService);
		order.verify(customerService).prepareUpdate(eq("customer-001"), eq(request), eq("maker-001"), anyString());
		order.verify(reviewService).submit(ReviewOperationType.CUSTOMER_UPDATE, "customer-001", payload, "maker-001",
				"reviewer-001");
	}

	@Test
	void customerDeleteStoresCurrentSnapshotInReviewCase() {
		ReviewSubmissionService reviewService = mock(ReviewSubmissionService.class);
		CustomerService customerService = mock(CustomerService.class);
		Jwt jwt = mock(Jwt.class);
		DeleteCustomerRequest request = new DeleteCustomerRequest(3L);
		CustomerDeleteReviewPayload payload = new CustomerDeleteReviewPayload("customer-001", 3L,
				validRequest("A123456789"));
		when(jwt.getSubject()).thenReturn("maker-001");
		when(customerService.prepareDelete(eq("customer-001"), eq(request), eq("maker-001"), anyString()))
				.thenReturn(payload);

		new CustomerController(reviewService, customerService).delete("customer-001", request, jwt, null,
				"reviewer-001");

		InOrder order = inOrder(customerService, reviewService);
		order.verify(customerService).prepareDelete(eq("customer-001"), eq(request), eq("maker-001"), anyString());
		order.verify(reviewService).submit(ReviewOperationType.CUSTOMER_DELETE, "customer-001", payload, "maker-001",
				"reviewer-001");
	}

	/** 建立符合 Bean Validation 的自然人送審資料。 */
	private static CreateCustomerRequest validRequest(String identityNo) {
		return new CreateCustomerRequest("1", "NATIONAL_ID", identityNo, "測試客戶", null, LocalDate.of(1990, 1, 1), null,
				null, null, null, "TW", "TW", null, null, null, "0912345678", "test@example.com", "TAIWAN", "100",
				"臺北市中正區忠孝東路1號", null, null, null, null, null, null, "00010010", "SAVINGS", "RETIREMENT", "2026-01");
	}
}
