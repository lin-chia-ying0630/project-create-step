package tw.com.insurance.api.common.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RequestIdResolverTest {
	@Test
	void keepsProvidedRequestId() {
		assertThat(RequestIdResolver.resolve("REQ-001")).isEqualTo("REQ-001");
	}

	@Test
	void createsUuidWhenRequestIdIsMissing() {
		assertThat(RequestIdResolver.resolve(" "))
				.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");
	}
}
