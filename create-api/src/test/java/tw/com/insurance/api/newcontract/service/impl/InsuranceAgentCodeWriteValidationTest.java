package tw.com.insurance.api.newcontract.service.impl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

import jakarta.validation.Validation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tw.com.insurance.api.codedefinition.application.CodeDefinitionValue;
import tw.com.insurance.api.codedefinition.domain.CodeDefinitionErrorCode;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.codedefinition.service.CodeDefinitionService;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.CreateApplicationRequest;
import tw.com.insurance.api.newcontract.persistence.NewContractMapper;
import tw.com.insurance.api.newcontract.productdefinition.service.ProductDefinitionService;
import tw.com.insurance.api.newcontract.service.InitialPremiumService;

/** 覆核與內部呼叫直接進入 Service 時，仍須遵循 API 的登錄字號契約。 */
class InsuranceAgentCodeWriteValidationTest {
	/** 錯誤字號必須在查詢及任何寫入之前被拒絕。 */
	@ParameterizedTest
	@ValueSource(strings = {"123456789", "12345678901", "A234567890", "１２３４５６７８９０", " ", "1234567890\n"})
	void rejectsInvalidCodeBeforePersistence(String value) {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var mapper = mock(NewContractMapper.class);
			var codes = mock(CodeDefinitionService.class);
			var service = new NewContractServiceImpl(mapper, codes, mock(ProductDefinitionService.class),
					mock(InitialPremiumService.class), "test-only-payment-token-key", factory.getValidator());
			var request = mock(CreateApplicationRequest.class);
			when(request.insuranceAgentCode()).thenReturn(value);
			assertThatThrownBy(() -> service.createApplication(request)).isInstanceOfSatisfying(BusinessException.class,
					error -> org.assertj.core.api.Assertions.assertThat(error.errorCode()).isEqualTo("REQ-4001"));
			verifyNoInteractions(mapper, codes);
		}
	}

	/** 合法格式通過後，三個動態代碼應以一次批次呼叫交給共用服務。 */
	@Test
	void delegatesAllCodeDefinitionsInSingleBatch() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var mapper = mock(NewContractMapper.class);
			var codes = mock(CodeDefinitionService.class);
			var service = new NewContractServiceImpl(mapper, codes, mock(ProductDefinitionService.class),
					mock(InitialPremiumService.class), "test-only-payment-token-key", factory.getValidator());
			var request = mock(CreateApplicationRequest.class);
			var payment = mock(
					tw.com.insurance.api.newcontract.dto.NewContractDtos.InitialPremiumAuthorizationInput.class);
			when(request.insuranceAgentCode()).thenReturn("0000000001");
			when(request.channelCode()).thenReturn("AGENT");
			when(request.currencyCode()).thenReturn("TWD");
			when(request.initialPremiumAuthorization()).thenReturn(payment);
			when(payment.payerRoleCode()).thenReturn("APPLICANT");
			doThrow(new BusinessException(CodeDefinitionErrorCode.CODE_VALUE_INVALID, "new-contract", "channel_code"))
					.when(codes).requireActiveCodes(any(CodeDefinitionValue[].class));

			assertThatThrownBy(() -> service.createApplication(request)).isInstanceOfSatisfying(BusinessException.class,
					error -> assertThat(error.errorCode()).isEqualTo("COD-4001"));
			ArgumentCaptor<CodeDefinitionValue[]> values = ArgumentCaptor.forClass(CodeDefinitionValue[].class);
			verify(codes).requireActiveCodes(values.capture());
			assertThat(values.getValue()).containsExactly(
					new CodeDefinitionValue("new-contract", "channel_code", "AGENT"),
					new CodeDefinitionValue("new-contract", "currency_code", "TWD"),
					new CodeDefinitionValue("initial-premium", "payer_role_code", "APPLICANT"));
			verifyNoInteractions(mapper);
		}
	}
}
