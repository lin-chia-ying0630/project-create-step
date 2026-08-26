package tw.com.insurance.api.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TaiwanAddressValidatorTest {
	@Test
	void acceptsTaiwanRoadAddressWithHouseNumber() {
		assertThat(TaiwanAddressValidator.isValidPostalCodeFormat("100")).isTrue();
		assertThat(TaiwanAddressValidator.isValidAddress("臺北市中正區忠孝東路一段1號")).isTrue();
	}

	@Test
	void acceptsRuralAddressWithVillageAndHouseNumber() {
		assertThat(TaiwanAddressValidator.isValidAddress("花蓮縣壽豐鄉豐山村12號")).isTrue();
	}

	@Test
	void rejectsInvalidPostalCodeAndAddressWithoutHouseNumber() {
		assertThat(TaiwanAddressValidator.isValidPostalCodeFormat("1000")).isFalse();
		assertThat(TaiwanAddressValidator.isValidAddress("臺北市中正區忠孝東路一段")).isFalse();
		assertThat(TaiwanAddressValidator.isValidAddress("https://example.com/1號")).isFalse();
	}

	@Test
	void acceptsForeignAddressWithoutTaiwanHouseNumberRule() {
		assertThat(TaiwanAddressValidator.isValidForeignAddress("10 Downing Street, London SW1A 2AA")).isTrue();
		assertThat(TaiwanAddressValidator.isValidForeignPostalCode("SW1A 2AA")).isTrue();
		assertThat(TaiwanAddressValidator.isValidForeignAddress("https://example.com/address")).isFalse();
	}
}
