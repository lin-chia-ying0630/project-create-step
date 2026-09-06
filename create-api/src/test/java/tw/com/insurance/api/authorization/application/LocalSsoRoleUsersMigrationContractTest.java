package tw.com.insurance.api.authorization.application;

import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.assertj.core.api.Assertions.assertThat;

class LocalSsoRoleUsersMigrationContractTest {
	@Test
	void provisionsOneRoleForEachLocalSsoIdentity() throws Exception {
		try (var input = getClass().getResourceAsStream("/db/migration/V51__provision_local_sso_role_users.sql")) {
			assertThat(input).isNotNull();
			String sql = new String(input.readAllBytes(), StandardCharsets.UTF_8);
			assertThat(sql).contains("'sso-admin' user_id, 'ADMIN' role_code").contains("'sso-maker', 'MAKER'")
					.contains("'sso-reviewer', 'REVIEWER'").contains("existing.user_id = source.user_id")
					.contains("existing.role_code = source.role_code");
		}
	}
}
