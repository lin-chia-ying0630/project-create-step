package tw.com.insurance.api.customer.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.customer.persistence.CustomerMapper;
import tw.com.insurance.api.newcontract.codedefinition.service.CodeDefinitionService;

class CustomerServiceImplPaginationTest {
	private final CustomerMapper mapper = mock(CustomerMapper.class);
	private final CustomerServiceImpl service = new CustomerServiceImpl(mapper, mock(CodeDefinitionService.class),
			"test-only-customer-encryption-key");

	/** 舊 page 呼叫仍使用 OFFSET 並保留原有總筆數及頁數契約。 */
	@Test
	void shouldPreserveLegacyPagePagination() {
		when(mapper.countCustomers("")).thenReturn(3L);
		when(mapper.findCustomerPage("", 0, 2, "customerId", "asc"))
				.thenReturn(List.of(row("customer-001"), row("customer-002")));

		var result = service.findPage("", 1, 2, "customerId,asc");

		assertThat(result.items()).extracting(item -> item.customerId())
				.containsExactly("customer-001", "customer-002");
		assertThat(result.totalItems()).isEqualTo(3);
		assertThat(result.totalPages()).isEqualTo(2);
		assertThat(result.nextCursor()).isNull();
		assertThat(result.hasNext()).isTrue();
		verify(mapper).findCustomerPage("", 0, 2, "customerId", "asc");
	}

	/** cursor 會多取一筆產生下一頁 token，下一頁從上一頁最後 ID 之後查詢。 */
	@Test
	void shouldTraverseCustomerCursorPages() {
		when(mapper.countCustomers("")).thenReturn(3L);
		when(mapper.findCustomerCursor("", null, 3, "asc"))
				.thenReturn(List.of(row("customer-001"), row("customer-002"), row("customer-003")));

		var first = service.findPage("", 1, 2, "customerId,asc", "");

		assertThat(first.items()).extracting(item -> item.customerId())
				.containsExactly("customer-001", "customer-002");
		assertThat(first.hasNext()).isTrue();
		assertThat(first.nextCursor()).isNotBlank();

		when(mapper.findCustomerCursor("", "customer-002", 3, "asc"))
				.thenReturn(List.of(row("customer-003")));
		var second = service.findPage("", 1, 2, "customerId,asc", first.nextCursor());

		assertThat(second.page()).isEqualTo(2);
		assertThat(second.items()).extracting(item -> item.customerId()).containsExactly("customer-003");
		assertThat(second.hasNext()).isFalse();
		assertThat(second.nextCursor()).isNull();
		verify(mapper).findCustomerCursor("", "customer-002", 3, "asc");
	}

	/** 建立清單所需的非敏感 persistence row。 */
	private static Map<String, Object> row(String customerId) {
		return Map.of("customer_id", customerId, "customer_type_code", "1", "customer_name", "測試客戶",
				"nationality_code", "TW", "record_status", "ACTIVE", "created_by", "maker",
				"updated_by", "checker");
	}
}
