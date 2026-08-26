package tw.com.insurance.api.newcontract.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.newcontract.codedefinition.service.CodeDefinitionService;
import tw.com.insurance.api.newcontract.domain.NewContractApplicationStatus;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.RemittanceSlipRequest;
import tw.com.insurance.api.newcontract.persistence.NewContractMapper;

class InitialPremiumServiceImplTest {
	private NewContractMapper mapper;
	private CodeDefinitionService codeDefinitionService;
	private InitialPremiumServiceImpl service;

	/** 每一測試建立隔離的持久層與動態代碼服務。 */
	@BeforeEach
	void setUp() {
		mapper = mock(NewContractMapper.class);
		codeDefinitionService = mock(CodeDefinitionService.class);
		service = new InitialPremiumServiceImpl(mapper, codeDefinitionService);
		when(codeDefinitionService.isActiveCode("initial-premium", "payment_channel_code", "TRANSFER"))
				.thenReturn(true);
		when(codeDefinitionService.isActiveCode("initial-premium", "payer_role_code", "APPLICANT")).thenReturn(true);
		when(mapper.findPremiumDue("APP-001")).thenReturn(Map.of("application_no", "APP-001", "premium_due_id",
				"DUE-001", "currency_code", "TWD", "calculated_premium_amount", new BigDecimal("1000.00"),
				"calculation_rule_version", "V1", "due_status", "PENDING"));
	}

	/** 金額與幣別完全相符時，應更新應收為已銷帳並允許進入後續核保。 */
	@Test
	void shouldCompleteMatchedPremiumInOneUseCase() {
		var result = service.matchPremium(request("TWD", "1000.00"));

		assertThat(result.matchStatus()).isEqualTo("MATCHED");
		assertThat(result.matchStatusDescription()).isEqualTo("已銷帳");
		assertThat(result.mayUnderwrite()).isTrue();
		verify(mapper).updateDueStatus("DUE-001", "MATCHED");
		verify(mapper).updateApplicationMatch("APP-001", "MATCHED",
				NewContractApplicationStatus.WAITING_POLICY_ISSUANCE.newContractStageCode());
	}

	/** 短收只保存比對結果，不得把應收誤標為已銷帳。 */
	@Test
	void shouldKeepDueOpenWhenUnderpaid() {
		var result = service.matchPremium(request("TWD", "900.00"));

		assertThat(result.matchStatus()).isEqualTo("UNDERPAID");
		assertThat(result.matchStatusDescription()).isEqualTo("短收");
		assertThat(result.mayUnderwrite()).isFalse();
		verify(mapper, never()).updateDueStatus(anyString(), anyString());
		verify(mapper).updateApplicationMatch("APP-001", "UNDERPAID",
				NewContractApplicationStatus.WAITING_POLICY_ISSUANCE.newContractStageCode());
	}

	/** 建立固定格式的測試送金單，僅變動幣別與實收金額。 */
	private RemittanceSlipRequest request(String currencyCode, String amount) {
		return new RemittanceSlipRequest("APP-001", "RCPT-001", "TRANSFER", "BANK-REF-001", currencyCode,
				new BigDecimal(amount), LocalDateTime.of(2026, 8, 15, 10, 0), "APPLICANT");
	}
}
