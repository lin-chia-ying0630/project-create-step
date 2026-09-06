package tw.com.insurance.api.customer.service.impl.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CreateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeleteReviewPayload;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeletionResult;
import tw.com.insurance.api.customer.service.CustomerService;

class CustomerDeleteReviewHandlerTest {
	@Test
	void deactivatesCustomerOnlyAfterApproval() throws Exception {
		CustomerService customerService = mock(CustomerService.class);
		ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
		CustomerDeleteReviewPayload payload = new CustomerDeleteReviewPayload("customer-001", 3L, validRequest());
		CustomerDeletionResult expected = new CustomerDeletionResult("customer-001", "INACTIVE", 4L);
		when(customerService.deactivate(payload, "request-001", "reviewer-001")).thenReturn(expected);

		Object actual = new CustomerDeleteReviewHandler(customerService, objectMapper,
				mock(CustomerReviewFieldValueLabels.class))
				.execute(objectMapper.writeValueAsBytes(payload), "reviewer-001", "request-001");

		assertThat(actual).isEqualTo(expected);
		verify(customerService).deactivate(payload, "request-001", "reviewer-001");
	}

	/** 建立刪除覆核使用的虛構客戶快照。 */
	private static CreateCustomerRequest validRequest() {
		return new CreateCustomerRequest("1", "NATIONAL_ID", "A123456789", "測試客戶", null, LocalDate.of(1990, 1, 1), null,
				null, null, null, "TW", "TW", null, null, null, "0912345678", "test@example.com", "TAIWAN", "100",
				"臺北市中正區忠孝東路1號", null, null, null, null, null, null, "00010010", "SAVINGS", "RETIREMENT", "2026-01");
	}
}
