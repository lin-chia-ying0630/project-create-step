package tw.com.insurance.api.customer.service.impl.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CreateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerCreateReviewPayload;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerResult;
import tw.com.insurance.api.customer.service.CustomerService;

class CustomerCreateReviewHandlerTest {
	@Test
	void executesOnlyTheAfterSnapshotAfterApproval() throws Exception {
		CustomerService customerService = mock(CustomerService.class);
		ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
		CreateCustomerRequest after = validRequest();
		CustomerResult expected = mock(CustomerResult.class);
		when(customerService.create(after, "request-001", "reviewer-001")).thenReturn(expected);
		byte[] payload = objectMapper.writeValueAsBytes(new CustomerCreateReviewPayload(null, after));

		Object actual = new CustomerCreateReviewHandler(customerService, objectMapper,
				mock(CustomerReviewFieldValueLabels.class)).execute(payload, "reviewer-001", "request-001");

		assertThat(actual).isSameAs(expected);
		verify(customerService).create(after, "request-001", "reviewer-001");
	}

	/** 建立不含正式個資的自然人測試快照。 */
	private static CreateCustomerRequest validRequest() {
		return new CreateCustomerRequest("1", "NATIONAL_ID", "A123456789", "測試客戶", null, LocalDate.of(1990, 1, 1), null,
				null, null, null, "TW", "TW", null, null, null, "0912345678", "test@example.com", "TAIWAN", "100",
				"臺北市中正區忠孝東路1號", null, null, null, null, null, null, "00010010", "SAVINGS", "RETIREMENT", "2026-01");
	}
}
