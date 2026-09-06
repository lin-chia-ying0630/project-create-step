package tw.com.insurance.api.inquiry.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.codedefinition.application.CodeDefinitionCatalog;
import tw.com.insurance.api.inquiry.persistence.UnderwritingInquiryMapper;
import tw.com.insurance.api.newcontract.application.NewContractStageCatalog;

/** 驗證照會查詢的動態狀態中文只取自代碼定義 application contract。 */
class UnderwritingInquiryServiceImplTest {
	private final UnderwritingInquiryMapper mapper = mock(UnderwritingInquiryMapper.class);
	private final NewContractStageCatalog stageCatalog = mock(NewContractStageCatalog.class);
	private final CodeDefinitionCatalog codeDefinitionCatalog = mock(CodeDefinitionCatalog.class);
	private final UnderwritingInquiryServiceImpl service = new UnderwritingInquiryServiceImpl(mapper, stageCatalog,
			codeDefinitionCatalog);

	/** 清單狀態中文應採資料庫代碼字典，不保留 Service 內 switch。 */
	@Test
	void shouldDescribeInquiryStatusFromCodeDefinitionCatalog() {
		when(mapper.countInquiries()).thenReturn(1L);
		when(mapper.findInquiryPage(0, 10, "inquiryNo", "asc")).thenReturn(List.of(inquiryRow()));
		when(codeDefinitionCatalog.findActiveDescriptions("underwriting", "inquiry_stage_code"))
				.thenReturn(Map.of("UW", "等待照會回覆／警示"));

		var page = service.findPage(1, 10, "inquiryNo,asc");

		assertThat(page.items()).singleElement()
				.satisfies(item -> assertThat(item.inquiryStatusDescription()).isEqualTo("等待照會回覆／警示"));
	}

	/** 建立照會清單測試所需的 persistence row。 */
	private static Map<String, Object> inquiryRow() {
		Map<String, Object> row = new HashMap<>();
		row.put("inquiry_no", "TEST-INQUIRY-0001");
		row.put("application_no", "TEST-APPLICATION-0001");
		row.put("policy_no", "TEST-POLICY-0001");
		row.put("inquiry_status", "UW");
		row.put("issued_at", LocalDateTime.of(2026, 8, 29, 9, 0));
		row.put("created_by", "test-maker");
		row.put("created_at", LocalDateTime.of(2026, 8, 29, 9, 0));
		row.put("updated_by", "test-maker");
		row.put("updated_at", LocalDateTime.of(2026, 8, 29, 9, 0));
		return row;
	}
}
