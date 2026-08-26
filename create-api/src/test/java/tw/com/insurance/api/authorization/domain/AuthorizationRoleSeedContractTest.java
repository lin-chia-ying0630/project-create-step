package tw.com.insurance.api.authorization.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class AuthorizationRoleSeedContractTest {
	private static final Pattern ROLE_SEED = Pattern.compile("\\('([A-Z_]+)','([^']+)'\\)");

	@Test
	void flywaySeedMirrorsTheFixedRoleEnum() throws Exception {
		String migration;
		try (var stream = getClass()
				.getResourceAsStream("/db/migration/V45__create_user_role_screen_authorization.sql")) {
			assertThat(stream).as("V45 role seed migration").isNotNull();
			migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		}
		String seedHeader = String.join(" ", "INSERT", "INTO", "new_contract.app_role", "(role_code,role_name_zh_tw)",
				"VALUES");
		int seedStart = migration.indexOf(seedHeader);
		assertThat(seedStart).isGreaterThanOrEqualTo(0);
		String roleSeedStatement = migration.substring(seedStart, migration.indexOf(';', seedStart));
		Map<String, String> seededRoles = ROLE_SEED.matcher(roleSeedStatement).results()
				.collect(Collectors.toMap(match -> match.group(1), match -> match.group(2)));
		Map<String, String> enumRoles = Arrays.stream(AuthorizationRole.values())
				.collect(Collectors.toMap(AuthorizationRole::code, AuthorizationRole::description));

		assertThat(seededRoles).containsExactlyInAnyOrderEntriesOf(enumRoles);
	}
}
