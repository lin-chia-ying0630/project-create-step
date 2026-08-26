package tw.com.insurance.api.customer.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeleteReviewPayload;
import tw.com.insurance.api.customer.persistence.CustomerMapper;
import tw.com.insurance.api.newcontract.codedefinition.service.CodeDefinitionService;

class CustomerServiceImplDeletionTest {
	private final CustomerMapper mapper = mock(CustomerMapper.class);
	private final CustomerServiceImpl service = new CustomerServiceImpl(mapper, mock(CodeDefinitionService.class),
			"test-only-customer-encryption-key");

	@Test
	void approvalDeactivatesMatchingActiveVersionAndWritesAudit() {
		when(mapper.lockCustomer("customer-001")).thenReturn(customerRow("ACTIVE", 3L));
		when(mapper.deactivateCustomer("customer-001", 3L, "checker-001")).thenReturn(1);
		CustomerDeleteReviewPayload payload = new CustomerDeleteReviewPayload("customer-001", 3L, null);

		var result = service.deactivate(payload, "request-001", "checker-001");

		assertThat(result.recordStatus()).isEqualTo("INACTIVE");
		assertThat(result.recordVersion()).isEqualTo(4L);
		verify(mapper).insertUpdateAudit(org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.eq("customer-001"), org.mockito.ArgumentMatchers.eq("checker-001"),
				org.mockito.ArgumentMatchers.eq("request-001"), org.mockito.ArgumentMatchers.eq("DELETE"));
	}

	@Test
	void alreadyInactiveCustomerCannotBeDeletedAgain() {
		when(mapper.lockCustomer("customer-001")).thenReturn(customerRow("INACTIVE", 3L));

		assertThatThrownBy(() -> service.deactivate(new CustomerDeleteReviewPayload("customer-001", 3L, null),
				"request-001", "checker-001")).isInstanceOfSatisfying(BusinessException.class,
					error -> assertThat(error.errorCode()).isEqualTo("CUS-4093"));
	}

	/** 建立刪除交易鎖定所需的最小主檔資料。 */
	private static Map<String, Object> customerRow(String status, long version) {
		Map<String, Object> row = new HashMap<>();
		row.put("customer_id", "customer-001");
		row.put("record_status", status);
		row.put("record_version", version);
		return row;
	}
}
