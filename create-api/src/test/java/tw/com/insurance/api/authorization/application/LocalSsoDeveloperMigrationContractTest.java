package tw.com.insurance.api.authorization.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class LocalSsoDeveloperMigrationContractTest {
	@Test
	void migrationProvisionsThePortalSubjectWithApplicationRoles() throws Exception {
		String migration;
		try (var stream = getClass().getResourceAsStream("/db/migration/V50__provision_local_sso_developer.sql")) {
			assertThat(stream).as("V50 local SSO developer migration").isNotNull();
			migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}

		assertThat(migration).contains("'developer', 'Developer'")
				.contains("role.role_code IN ('ADMIN', 'REVIEWER', 'MAKER')")
				.contains("existing.user_id = 'developer'");
	}
}
