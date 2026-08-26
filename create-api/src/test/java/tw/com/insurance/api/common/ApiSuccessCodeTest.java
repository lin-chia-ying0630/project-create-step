package tw.com.insurance.api.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ApiSuccessCodeTest {
	@Test
	void everySuccessCodeAndMessageIsUnique() {
		assertThat(Arrays.stream(ApiSuccessCode.values()).map(ApiSuccessCode::code).collect(Collectors.toSet()))
				.hasSameSizeAs(ApiSuccessCode.values());
		assertThat(Arrays.stream(ApiSuccessCode.values()).map(ApiSuccessCode::message).collect(Collectors.toSet()))
				.hasSameSizeAs(ApiSuccessCode.values());
		assertThat(Arrays.stream(ApiSuccessCode.values()).map(ApiSuccessCode::code))
				.allMatch(code -> code.matches("[A-Z]+-[0-9]{4}"));
	}

	@Test
	void responseUsesCodeAndMessageFromSharedEnum() {
		ResponseBodyDto<Boolean> response = ResponseBodyDto.success(ApiSuccessCode.AUTH_USER_ROLES_UPDATED, true);

		assertThat(response.success()).isTrue();
		assertThat(response.successCode()).isEqualTo("AUTH-2007");
		assertThat(response.message()).isEqualTo("使用者角色更新成功");
		assertThat(response.data()).isTrue();
	}
}
