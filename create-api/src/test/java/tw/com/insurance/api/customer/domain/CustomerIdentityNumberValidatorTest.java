package tw.com.insurance.api.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CustomerIdentityNumberValidatorTest {
	@Test
	void validNationalIdPassesChecksum() {
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.NATIONAL_ID, "A123456789")).isTrue();
	}

	@Test
	void nationalIdWithWrongGenderCodeOrChecksumIsRejected() {
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.NATIONAL_ID, "A823456789")).isFalse();
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.NATIONAL_ID, "A123456788")).isFalse();
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.NATIONAL_ID, "A123456784")).isFalse();
	}

	@Test
	void newResidentCertificateUsesEightOrNineAndChecksum() {
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.RESIDENT_CERTIFICATE, "A800000014"))
				.isTrue();
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.RESIDENT_CERTIFICATE, "A800000015"))
				.isFalse();
	}

	@Test
	void legacyResidentCertificateRemainsAcceptedDuringOfficialTransition() {
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.RESIDENT_CERTIFICATE, "AB12345677"))
				.isTrue();
	}

	@Test
	void passportAcceptsOnlyReasonableUppercaseAlphanumericDocumentNumber() {
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.PASSPORT, "P123456789")).isTrue();
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.PASSPORT, "P12-456")).isFalse();
		assertThat(CustomerIdentityNumberValidator.isValid(CustomerIdentityType.PASSPORT, "12345")).isFalse();
	}

	@Test
	void infersGenderFromNationalAndResidentCertificateNumbers() {
		assertThat(CustomerIdentityNumberValidator.inferGenderCode(CustomerIdentityType.NATIONAL_ID, "A123456789"))
				.isEqualTo("M");
		assertThat(CustomerIdentityNumberValidator.inferGenderCode(CustomerIdentityType.RESIDENT_CERTIFICATE,
				"A800000014")).isEqualTo("M");
		assertThat(CustomerIdentityNumberValidator.inferGenderCode(CustomerIdentityType.RESIDENT_CERTIFICATE,
				"AB12345677")).isEqualTo("F");
		assertThat(CustomerIdentityNumberValidator.inferGenderCode(CustomerIdentityType.PASSPORT, "P123456789"))
				.isEqualTo("X");
	}
}
