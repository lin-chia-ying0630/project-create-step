package tw.com.insurance.api.authorization.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/** 使用者角色及畫面授權 API 契約。 */
public final class AuthorizationDtos {
	private AuthorizationDtos() {
	}
	public record CurrentAuthorization(String userId, String userName, List<String> roleCodes,
			List<String> roleNamesZhTw, List<String> screenCodes, List<String> routeNames) {
	}
	public record UserAuthorization(String userId, String userName, boolean active, List<String> roleCodes) {
	}
	public record RoleAuthorization(String roleCode, String roleNameZhTw, boolean active, List<String> screenCodes) {
	}
	public record ScreenOption(String screenCode, String screenNameZhTw, String routeName) {
	}
	public record ReviewerOption(String userId, String userName) {
	}
	public record CreateUserRequest(@NotBlank @Size(max = 100) String userId,
			@NotBlank @Size(max = 100) String userName) {
	}
	public record CreateReviewerRequest(@NotBlank @Size(max = 100) String userId) {
	}
	public record UpdateReviewerRequest(@NotBlank @Size(max = 100) String userName) {
	}
	public record RoleAssignmentRequest(@NotNull List<String> roleCodes) {
	}
	public record ScreenAssignmentRequest(@NotNull List<String> screenCodes) {
	}
}
