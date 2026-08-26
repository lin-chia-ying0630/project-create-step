package tw.com.insurance.api.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CustomerPhoneNumberValidatorTest {
	@Test
	void taiwanAddressValidatesMobileAndLandlineFormats() {
		assertThat(CustomerPhoneNumberValidator.normalize(AddressRegion.TAIWAN, CustomerContactType.MOBILE,
				"0912-345-678")).contains("0912345678");
		assertThat(CustomerPhoneNumberValidator.normalize(AddressRegion.TAIWAN, CustomerContactType.REGISTERED_PHONE,
				"02-2345-6789")).contains("0223456789");
		assertThat(CustomerPhoneNumberValidator.normalize(AddressRegion.TAIWAN, CustomerContactType.COMPANY_PHONE,
				"037-123456")).contains("037123456");
	}

	@Test
	void taiwanAddressRejectsWrongMobileAndLandlineFormats() {
		assertThat(
				CustomerPhoneNumberValidator.normalize(AddressRegion.TAIWAN, CustomerContactType.MOBILE, "0912-345-67"))
				.isEmpty();
		assertThat(CustomerPhoneNumberValidator.normalize(AddressRegion.TAIWAN, CustomerContactType.COMPANY_PHONE,
				"12345678")).isEmpty();
	}

	@Test
	void foreignAddressRequiresInternationalCountryCode() {
		assertThat(CustomerPhoneNumberValidator.normalize(AddressRegion.FOREIGN, CustomerContactType.MOBILE,
				"+1 202-555-0123")).contains("+12025550123");
		assertThat(CustomerPhoneNumberValidator.normalize(AddressRegion.FOREIGN, CustomerContactType.MOBILE,
				"202-555-0123")).isEmpty();
	}
}
