package tw.com.insurance.api.authorization.service;

import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.CreateUserRequest;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.CreateReviewerRequest;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.CurrentAuthorization;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.ReviewerOption;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.RoleAssignmentRequest;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.RoleAuthorization;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.ScreenAssignmentRequest;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.ScreenOption;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.UserAuthorization;
import static tw.com.insurance.api.authorization.dto.AuthorizationDtos.UpdateReviewerRequest;
import java.util.List;
import tw.com.insurance.api.authorization.application.AuthorizationGuard;

public interface AuthorizationService extends AuthorizationGuard {
	CurrentAuthorization current(String userId);
	List<UserAuthorization> findUsers(String operatorId);
	List<RoleAuthorization> findRoles(String operatorId);
	List<ScreenOption> findScreens(String operatorId);
	List<ReviewerOption> findReviewersExcluding(String currentUserId, String query);
	void createUser(String operatorId, CreateUserRequest request);
	void createReviewer(String operatorId, CreateReviewerRequest request);
	void updateReviewer(String operatorId, String reviewerId, UpdateReviewerRequest request);
	void deleteReviewer(String operatorId, String reviewerId);
	void assignRoles(String operatorId, String userId, RoleAssignmentRequest request);
	void assignScreens(String operatorId, String roleCode, ScreenAssignmentRequest request);
}
