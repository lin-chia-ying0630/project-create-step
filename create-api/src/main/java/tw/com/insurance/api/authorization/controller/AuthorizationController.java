package tw.com.insurance.api.authorization.controller;

import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.CreateReviewerRequest;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.CreateUserRequest;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.CurrentAuthorization;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.ReviewerOption;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.RoleAssignmentRequest;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.RoleAuthorization;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.ScreenAssignmentRequest;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.ScreenOption;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.UserAuthorization;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.UpdateReviewerRequest;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tw.com.insurance.api.authorization.service.AuthorizationService;
import tw.com.insurance.api.common.ApiSuccessCode;
import tw.com.insurance.api.common.ResponseBodyDto;

/** 提供目前授權、授權管理與覆核人員清單 API。 */
@RestController
@RequestMapping("/api/v1/authorization")
public class AuthorizationController {
	private final AuthorizationService service;

	public AuthorizationController(AuthorizationService service) {
		this.service = service;
	}

	@GetMapping("/me")
	public ResponseBodyDto<CurrentAuthorization> current(@AuthenticationPrincipal Jwt jwt) {
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_CURRENT_QUERIED, service.current(jwt.getSubject()));
	}

	@GetMapping("/users")
	public ResponseBodyDto<List<UserAuthorization>> users(@AuthenticationPrincipal Jwt jwt) {
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_USERS_QUERIED, service.findUsers(jwt.getSubject()));
	}

	@PostMapping("/users")
	public ResponseBodyDto<Boolean> createUser(@Valid @RequestBody CreateUserRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		service.createUser(jwt.getSubject(), request);
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_USER_CREATED, true);
	}

	@GetMapping("/roles")
	public ResponseBodyDto<List<RoleAuthorization>> roles(@AuthenticationPrincipal Jwt jwt) {
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_ROLES_QUERIED, service.findRoles(jwt.getSubject()));
	}

	@GetMapping("/screens")
	public ResponseBodyDto<List<ScreenOption>> screens(@AuthenticationPrincipal Jwt jwt) {
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_SCREENS_QUERIED, service.findScreens(jwt.getSubject()));
	}

	@GetMapping("/reviewers")
	public ResponseBodyDto<List<ReviewerOption>> reviewers(@RequestParam(defaultValue = "") String query,
			@AuthenticationPrincipal Jwt jwt) {
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_REVIEWERS_QUERIED,
				service.findReviewersExcluding(jwt.getSubject(), query));
	}

	@PostMapping("/reviewers")
	public ResponseBodyDto<Boolean> createReviewer(@Valid @RequestBody CreateReviewerRequest request,
			@AuthenticationPrincipal Jwt jwt) {
		service.createReviewer(jwt.getSubject(), request);
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_REVIEWER_CREATED, true);
	}

	@PutMapping("/reviewers/{reviewerId}")
	public ResponseBodyDto<Boolean> updateReviewer(@PathVariable String reviewerId,
			@Valid @RequestBody UpdateReviewerRequest request, @AuthenticationPrincipal Jwt jwt) {
		service.updateReviewer(jwt.getSubject(), reviewerId, request);
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_REVIEWER_UPDATED, true);
	}

	@DeleteMapping("/reviewers/{reviewerId}")
	public ResponseBodyDto<Boolean> deleteReviewer(@PathVariable String reviewerId,
			@AuthenticationPrincipal Jwt jwt) {
		service.deleteReviewer(jwt.getSubject(), reviewerId);
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_REVIEWER_DELETED, true);
	}

	@PutMapping("/users/{userId}/roles")
	public ResponseBodyDto<Boolean> assignRoles(@PathVariable String userId,
			@Valid @RequestBody RoleAssignmentRequest request, @AuthenticationPrincipal Jwt jwt) {
		service.assignRoles(jwt.getSubject(), userId, request);
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_USER_ROLES_UPDATED, true);
	}

	@PutMapping("/roles/{roleCode}/screens")
	public ResponseBodyDto<Boolean> assignScreens(@PathVariable String roleCode,
			@Valid @RequestBody ScreenAssignmentRequest request, @AuthenticationPrincipal Jwt jwt) {
		service.assignScreens(jwt.getSubject(), roleCode, request);
		return ResponseBodyDto.success(ApiSuccessCode.AUTH_ROLE_SCREENS_UPDATED, true);
	}
}
