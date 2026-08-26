package tw.com.insurance.api.authorization.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AuthorizationRoleTest {
	@Test
	void resolvesFixedRoleByCode() {
		assertThat(AuthorizationRole.fromCode("REVIEWER")).isEqualTo(AuthorizationRole.REVIEWER);
		assertThat(AuthorizationRole.REVIEWER.description()).isEqualTo("覆核人員");
	}

	@Test
	void rejectsUnknownRoleCode() {
		assertThatThrownBy(() -> AuthorizationRole.fromCode("UNKNOWN")).isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("UNKNOWN");
	}
}
