package tw.com.insurance.api.newcontract.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.CreateApplicationRequest;

/** 驗證登錄字號的輸入契約；測試值僅用於格式檢核，不代表有效登錄資格。 */
class InsuranceAgentCodeValidationTest {
	/** 選填欄位接受未提供、空字串及包含前導零的十碼數字。 */
	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {"0000000001", "2026100001"})
	void acceptsOptionalOrTenDigitValue(String value) {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			assertThat(
					factory.getValidator().validateValue(CreateApplicationRequest.class, "insuranceAgentCode", value))
					.isEmpty();
		}
	}

	/** 拒絕長度錯誤、英文字母、全形數字、空白與換行，防止繞過畫面限制。 */
	@ParameterizedTest
	@ValueSource(strings = {"123456789", "12345678901", "A234567890", "１２３４５６７８９０", " ", "12345 7890", " 1234567890",
			"1234567890\n"})
	void rejectsMalformedValue(String value) {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			assertThat(
					factory.getValidator().validateValue(CreateApplicationRequest.class, "insuranceAgentCode", value))
					.singleElement()
					.satisfies(violation -> assertThat(violation.getMessage()).isEqualTo("招攬人員登錄字號須為 10 碼半形數字"));
		}
	}
}
