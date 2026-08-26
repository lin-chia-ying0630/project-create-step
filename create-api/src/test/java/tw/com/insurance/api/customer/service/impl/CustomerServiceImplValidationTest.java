package tw.com.insurance.api.customer.service.impl;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CreateCustomerRequest;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.customer.persistence.CustomerMapper;
import tw.com.insurance.api.newcontract.codedefinition.service.CodeDefinitionService;

class CustomerServiceImplValidationTest {
	private CustomerServiceImpl service;

	@BeforeEach
	void setUp() {
		CodeDefinitionService codeDefinitionService = mock(CodeDefinitionService.class);
		when(codeDefinitionService.isActiveCode(anyString(), anyString(), anyString())).thenReturn(true);
		service = new CustomerServiceImpl(mock(CustomerMapper.class), codeDefinitionService,
				"test-only-pii-key-with-32-characters");
	}

	@Test
	void naturalPersonAcceptsOneAddressAndOnePhone() {
		assertThatCode(() -> service.validateForSubmission(
				naturalRequest(null, "0912345678", "TAIWAN", "100", "臺北市中正區忠孝東路1號", null, null, null)))
				.doesNotThrowAnyException();
	}

	@Test
	void naturalPersonRequiresRegisteredPhoneOrMobile() {
		assertThatThrownBy(() -> service
				.validateForSubmission(naturalRequest(null, null, "TAIWAN", "100", "臺北市中正區忠孝東路1號", null, null, null)))
				.isInstanceOfSatisfying(BusinessException.class,
						error -> org.assertj.core.api.Assertions.assertThat(error.errorCode()).isEqualTo("CUS-4009"));
	}

	@Test
	void registeredPhoneRequiresRegisteredAddress() {
		assertThatThrownBy(() -> service.validateForSubmission(
				naturalRequest("02-2345-6789", null, null, null, null, "TAIWAN", "100", "臺北市中正區忠孝東路1號")))
				.isInstanceOfSatisfying(BusinessException.class,
						error -> org.assertj.core.api.Assertions.assertThat(error.errorCode()).isEqualTo("CUS-4012"));
	}

	@Test
	void organizationRequiresCompanyAddressAndCompanyPhone() {
		assertThatThrownBy(() -> service.validateForSubmission(organizationRequest(null, "02-2345-6789")))
				.isInstanceOfSatisfying(BusinessException.class,
						error -> org.assertj.core.api.Assertions.assertThat(error.errorCode()).isEqualTo("CUS-4013"));
		assertThatThrownBy(() -> service.validateForSubmission(organizationRequest("臺北市中正區忠孝東路1號", null)))
				.isInstanceOfSatisfying(BusinessException.class,
						error -> org.assertj.core.api.Assertions.assertThat(error.errorCode()).isEqualTo("CUS-4009"));
	}

	/** 建立自然人驗證資料，僅開放本測試關注的電話與兩種地址。 */
	private static CreateCustomerRequest naturalRequest(String registeredPhone, String mobilePhone,
			String registeredRegion, String registeredPostal, String registeredAddress, String companyRegion,
			String companyPostal, String companyAddress) {
		return new CreateCustomerRequest("1", "NATIONAL_ID", "A123456789", "測試客戶", null, LocalDate.of(1990, 1, 1), null,
				null, null, null, "TW", "TW", registeredPhone, null, null, mobilePhone, "test@example.com",
				registeredRegion, registeredPostal, registeredAddress, null, null, null, companyRegion, companyPostal,
				companyAddress, "00010010", "SAVINGS", "RETIREMENT", "2026-01");
	}

	/** 建立公司行號驗證資料，公司地址與公司電話由個別案例決定。 */
	private static CreateCustomerRequest organizationRequest(String companyAddress, String companyPhone) {
		return new CreateCustomerRequest("2", "BUSINESS_REGISTRATION_NO", "04595257", "測試公司", null, null,
				LocalDate.of(2020, 1, 1), "測試負責人", "FINANCIAL_SERVICES", "COMPANY", "TW", "TW", null, null,
				companyPhone, null, "test@example.com", null, null, null, null, null, null, "TAIWAN", "100",
				companyAddress, "00010010", "SAVINGS", "RETIREMENT", "2026-01");
	}
}
