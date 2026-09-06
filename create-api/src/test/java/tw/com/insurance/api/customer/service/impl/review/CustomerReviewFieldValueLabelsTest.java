package tw.com.insurance.api.customer.service.impl.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.codedefinition.application.CodeDefinitionCatalog;

/** 驗證客戶覆核動態代碼中文由資料庫代碼服務提供。 */
class CustomerReviewFieldValueLabelsTest {
	private final ObjectMapper objectMapper = new ObjectMapper();
	private final CodeDefinitionCatalog codeDefinitionCatalog = mock(CodeDefinitionCatalog.class);
	private final CustomerReviewFieldValueLabels labels = new CustomerReviewFieldValueLabels(objectMapper,
			codeDefinitionCatalog);

	@Test
	void 包含身分別欄位時應回傳資料庫繁中對照() throws Exception {
		when(codeDefinitionCatalog.findActiveDescriptions("customer-master", "identity_type_code"))
				.thenReturn(Map.of("NATIONAL_ID", "國民身分證"));

		var result = labels.resolve(objectMapper
				.writeValueAsBytes(java.util.Map.of("after", java.util.Map.of("identityTypeCode", "NATIONAL_ID"))));

		assertThat(result).containsEntry("identityTypeCode", java.util.Map.of("NATIONAL_ID", "國民身分證"));
	}

	@Test
	void 不含身分別欄位時不應查詢代碼服務() throws Exception {
		var result = labels.resolve(objectMapper.writeValueAsBytes(java.util.Map.of("applicationNo", "TEST-APP-001")));

		assertThat(result).isEmpty();
		verifyNoInteractions(codeDefinitionCatalog);
	}
}
