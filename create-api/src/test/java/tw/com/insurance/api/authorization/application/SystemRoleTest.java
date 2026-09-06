package tw.com.insurance.api.authorization.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class SystemRoleTest {
	@Test
	void resolvesFixedRoleByCode() {
		assertThat(SystemRole.fromCode("REVIEWER")).isEqualTo(SystemRole.REVIEWER);
		assertThat(SystemRole.REVIEWER.description()).isEqualTo("覆核人員");
	}

	@Test
	void rejectsUnknownRoleCode() {
		assertThatThrownBy(() -> SystemRole.fromCode("UNKNOWN")).isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("UNKNOWN");
	}
}
