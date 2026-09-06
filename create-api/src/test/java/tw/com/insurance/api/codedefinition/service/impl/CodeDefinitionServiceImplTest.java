package tw.com.insurance.api.codedefinition.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.codedefinition.application.CodeDefinitionValue;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.codedefinition.dto.CodeDefinitionDto;
import tw.com.insurance.api.codedefinition.persistence.CodeDefinitionMapper;

/** 驗證代碼定義查詢頁只向資料庫取得指定分頁。 */
class CodeDefinitionServiceImplTest {
	private final CodeDefinitionMapper mapper = mock(CodeDefinitionMapper.class);
	private final CodeDefinitionServiceImpl service = new CodeDefinitionServiceImpl(mapper);

	/** 職業代碼筆數再多也只應回傳要求的單頁資料與正確頁數。 */
	@Test
	void shouldReturnOnlyRequestedCodeDefinitionPage() {
		CodeDefinitionDto option = new CodeDefinitionDto("01010101", "測試職業", null, "01", "測試大分類", "0101", "測試中分類",
				"測試工作", "TEST-2026");
		when(mapper.existsCodeField("customer-kyc", "occupation_code")).thenReturn(true);
		when(mapper.countActiveOptions("customer-kyc", "occupation_code", "測試")).thenReturn(1324L);
		when(mapper.findActiveOptionPage("customer-kyc", "occupation_code", 10, 10, "測試")).thenReturn(List.of(option));

		var result = service.findActiveOptionPage("customer-kyc", "occupation_code", 2, 10, " 測試 ");

		assertThat(result.items()).containsExactly(option);
		assertThat(result.totalItems()).isEqualTo(1324);
		assertThat(result.page()).isEqualTo(2);
		assertThat(result.totalPages()).isEqualTo(133);
		verify(mapper).findActiveOptionPage("customer-kyc", "occupation_code", 10, 10, "測試");
	}

	/** 跨功能只能取得資料庫目前有效代碼的不可變繁中說明。 */
	@Test
	void shouldExposeActiveDescriptionsThroughApplicationContract() {
		CodeDefinitionDto waiting = new CodeDefinitionDto("UW", "等待照會回覆／警示", null, null, null, null, null, null,
				"TEST-2026");
		when(mapper.existsCodeField("underwriting", "inquiry_stage_code")).thenReturn(true);
		when(mapper.findActiveOptions("underwriting", "inquiry_stage_code")).thenReturn(List.of(waiting));

		var descriptions = service.findActiveDescriptions("underwriting", "inquiry_stage_code");

		assertThat(descriptions).containsExactlyEntriesOf(java.util.Map.of("UW", "等待照會回覆／警示"));
		assertThatThrownBy(() -> descriptions.put("US", "照會完成")).isInstanceOf(UnsupportedOperationException.class);
	}

	/** 完全沒有群組與欄位設定時，回報可直接定位的統一系統設定錯誤。 */
	@Test
	void shouldReportMissingCodeTableWithGroupAndField() {
		assertThatThrownBy(
				() -> service.requireActiveCodes(new CodeDefinitionValue("new-contract", "channel_code", "AGENT")))
				.isInstanceOfSatisfying(BusinessException.class, error -> {
					assertThat(error.errorCode()).isEqualTo("COD-5001");
					assertThat(error.getMessage()).isEqualTo("未建立代碼對照表：對應代碼群組 {new-contract}、代碼欄位 {channel_code}");
				});
	}

	/** 對照表存在但輸入值未啟用時，回報統一的輸入錯誤。 */
	@Test
	void shouldReportInvalidValueSeparatelyFromMissingTable() {
		when(mapper.existsCodeField("new-contract", "channel_code")).thenReturn(true);

		assertThatThrownBy(
				() -> service.requireActiveCodes(new CodeDefinitionValue("new-contract", "channel_code", "UNKNOWN")))
				.isInstanceOfSatisfying(BusinessException.class, error -> {
					assertThat(error.errorCode()).isEqualTo("COD-4001");
					assertThat(error.getMessage()).isEqualTo("代碼值無效：對應代碼群組 {new-contract}、代碼欄位 {channel_code}");
				});
	}

	/** 批次內所有代碼有效時只完成統一檢核，不產生例外。 */
	@Test
	void shouldValidateMultipleCodesInOneCall() {
		when(mapper.existsCodeField("new-contract", "channel_code")).thenReturn(true);
		when(mapper.existsCodeField("new-contract", "currency_code")).thenReturn(true);
		when(mapper.existsActiveCode("new-contract", "channel_code", "AGENT")).thenReturn(true);
		when(mapper.existsActiveCode("new-contract", "currency_code", "TWD")).thenReturn(true);

		service.requireActiveCodes(new CodeDefinitionValue("new-contract", "channel_code", "AGENT"),
				new CodeDefinitionValue("new-contract", "currency_code", "TWD"));

		verify(mapper).existsActiveCode("new-contract", "channel_code", "AGENT");
		verify(mapper).existsActiveCode("new-contract", "currency_code", "TWD");
	}
}
