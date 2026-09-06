package tw.com.insurance.api.authorization.service.impl;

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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.com.insurance.api.authorization.application.ReviewerCandidate;
import tw.com.insurance.api.authorization.domain.AuthorizationErrorCode;
import tw.com.insurance.api.authorization.application.SystemRole;
import tw.com.insurance.api.authorization.persistence.AuthorizationMapper;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.ScreenRow;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.UserRow;
import tw.com.insurance.api.authorization.service.AuthorizationService;
import tw.com.insurance.api.common.BusinessException;

/** 管理使用者角色、角色畫面權限與可覆核人員查詢。 */
@Service
public class AuthorizationServiceImpl implements AuthorizationService {
	private final AuthorizationMapper mapper;

	public AuthorizationServiceImpl(AuthorizationMapper mapper) {
		this.mapper = mapper;
	}

	/** 取得目前使用者的有效角色與畫面授權；未知或停用使用者採拒絕存取。 */
	@Override
	public CurrentAuthorization current(String userId) {
		UserRow user = mapper.findUser(userId);
		if (user == null || !"Y".equals(user.activeFlag())) {
			return new CurrentAuthorization(userId, userId, List.of(), List.of(), List.of(), List.of());
		}
		List<String> roleCodes = mapper.findRoleCodes(userId);
		List<ScreenRow> screens = mapper.findScreensByUser(userId);
		return new CurrentAuthorization(userId, user.userName(), roleCodes,
				roleCodes.stream().map(code -> SystemRole.fromCode(code).description()).toList(),
				screens.stream().map(ScreenRow::screenCode).toList(),
				screens.stream().map(ScreenRow::routeName).toList());
	}

	/** 驗證使用者具有指定有效角色，否則拒絕執行敏感功能。 */
	@Override
	public void requireRole(String userId, SystemRole role) {
		if (!mapper.findRoleCodes(userId).contains(role.code())) {
			throw new BusinessException(AuthorizationErrorCode.FORBIDDEN);
		}
	}

	/** 確認指派目標為啟用中的覆核人員，且符合 Maker-Checker 職務分離。 */
	@Override
	public void requireAssignableReviewer(String makerId, String reviewerId) {
		UserRow reviewer = reviewerId == null || reviewerId.isBlank() ? null : mapper.findUser(reviewerId);
		if (reviewer == null || !"Y".equals(reviewer.activeFlag()) || makerId.equals(reviewerId)
				|| mapper.countUserRole(reviewerId, SystemRole.REVIEWER.code()) == 0) {
			throw new BusinessException(AuthorizationErrorCode.INVALID_REVIEWER_ASSIGNMENT);
		}
	}

	/** 以 authorization 模組作為覆核角色與啟用狀態的唯一查詢來源。 */
	@Override
	public List<ReviewerCandidate> findAssignableReviewersExcluding(String excludedUserId, String query) {
		String normalizedQuery = query == null ? "" : query.trim();
		return mapper.findReviewersExcluding(excludedUserId, SystemRole.REVIEWER.code(), normalizedQuery).stream()
				.map(row -> new ReviewerCandidate(row.userId(), row.userName())).toList();
	}

	/** 查詢全部使用者及其角色，僅授權管理員可執行。 */
	@Override
	public List<UserAuthorization> findUsers(String operatorId) {
		requireRole(operatorId, SystemRole.ADMIN);
		return mapper.findUsers().stream().map(row -> new UserAuthorization(row.userId(), row.userName(),
				"Y".equals(row.activeFlag()), mapper.findRoleCodes(row.userId()))).toList();
	}

	/** 查詢角色及其畫面權限，僅授權管理員可執行。 */
	@Override
	public List<RoleAuthorization> findRoles(String operatorId) {
		requireRole(operatorId, SystemRole.ADMIN);
		return mapper.findRoles().stream()
				.map(row -> new RoleAuthorization(row.roleCode(), SystemRole.fromCode(row.roleCode()).description(),
						"Y".equals(row.activeFlag()), mapper.findScreenCodesByRole(row.roleCode())))
				.toList();
	}

	/** 查詢可授權畫面，僅授權管理員可執行。 */
	@Override
	public List<ScreenOption> findScreens(String operatorId) {
		requireRole(operatorId, SystemRole.ADMIN);
		return mapper.findScreens().stream()
				.map(row -> new ScreenOption(row.screenCode(), row.screenNameZhTw(), row.routeName())).toList();
	}

	/** 查詢其他啟用中且具有覆核角色的人員；排除本人由 SQL 條件保證。 */
	@Override
	public List<ReviewerOption> findReviewersExcluding(String currentUserId, String query) {
		return findAssignableReviewersExcluding(currentUserId, query).stream()
				.map(row -> new ReviewerOption(row.userId(), row.userName())).toList();
	}

	/** 建立可被指派角色的 SSO 使用者，並以同一交易寫入授權稽核。 */
	@Override
	@Transactional
	public void createUser(String operatorId, CreateUserRequest request) {
		requireRole(operatorId, SystemRole.ADMIN);
		if (mapper.findUser(request.userId()) != null) {
			throw new BusinessException(AuthorizationErrorCode.USER_ALREADY_EXISTS);
		}
		mapper.insertUser(request.userId(), request.userName());
		mapper.insertAuditEvent(operatorId, "USER", request.userId(), "CREATE_USER", null, request.userName());
	}

	/** 將既有使用者加入 REVIEWER 角色，禁止管理者將本人加入覆核清單。 */
	@Override
	@Transactional
	public void createReviewer(String operatorId, CreateReviewerRequest request) {
		requireRole(operatorId, SystemRole.ADMIN);
		requireOtherUser(operatorId, request.userId());
		UserRow user = mapper.findUser(request.userId());
		if (user == null) {
			throw new BusinessException(AuthorizationErrorCode.USER_NOT_FOUND);
		}
		if (mapper.countUserRole(request.userId(), SystemRole.REVIEWER.code()) > 0) {
			throw new BusinessException(AuthorizationErrorCode.REVIEWER_ALREADY_EXISTS);
		}
		mapper.insertUserRole(request.userId(), SystemRole.REVIEWER.code());
		mapper.insertAuditEvent(operatorId, "USER", request.userId(), "CREATE_REVIEWER", null, user.userName());
	}

	/** 修改覆核人員姓名，保留既有使用者角色並寫入異動前後值。 */
	@Override
	@Transactional
	public void updateReviewer(String operatorId, String reviewerId, UpdateReviewerRequest request) {
		requireRole(operatorId, SystemRole.ADMIN);
		requireOtherUser(operatorId, reviewerId);
		UserRow reviewer = requireExistingReviewer(reviewerId);
		mapper.updateUserName(reviewerId, request.userName());
		mapper.insertAuditEvent(operatorId, "USER", reviewerId, "UPDATE_REVIEWER", reviewer.userName(),
				request.userName());
	}

	/** 從指定使用者移除 REVIEWER 角色，不刪除使用者與其他角色。 */
	@Override
	@Transactional
	public void deleteReviewer(String operatorId, String reviewerId) {
		requireRole(operatorId, SystemRole.ADMIN);
		requireOtherUser(operatorId, reviewerId);
		UserRow reviewer = requireExistingReviewer(reviewerId);
		try {
			mapper.deleteUserRole(reviewerId, SystemRole.REVIEWER.code());
		} catch (DataIntegrityViolationException exception) {
			throw new BusinessException(AuthorizationErrorCode.REVIEWER_HAS_PENDING_ASSIGNMENTS);
		}
		mapper.insertAuditEvent(operatorId, "USER", reviewerId, "DELETE_REVIEWER", reviewer.userName(), null);
	}

	/** 取代使用者的角色集合，驗證全部代碼後才寫入並追加稽核。 */
	@Override
	@Transactional
	public void assignRoles(String operatorId, String userId, RoleAssignmentRequest request) {
		requireRole(operatorId, SystemRole.ADMIN);
		if (mapper.findUser(userId) == null) {
			throw new BusinessException(AuthorizationErrorCode.USER_NOT_FOUND);
		}
		request.roleCodes().forEach(this::requireExistingRole);
		List<String> before = mapper.findRoleCodes(userId);
		List<String> desired = request.roleCodes().stream().distinct().toList();
		try {
			before.stream().filter(roleCode -> !desired.contains(roleCode))
					.forEach(roleCode -> mapper.deleteUserRole(userId, roleCode));
		} catch (DataIntegrityViolationException exception) {
			throw new BusinessException(AuthorizationErrorCode.REVIEWER_HAS_PENDING_ASSIGNMENTS);
		}
		desired.stream().filter(roleCode -> !before.contains(roleCode))
				.forEach(roleCode -> mapper.insertUserRole(userId, roleCode));
		mapper.insertAuditEvent(operatorId, "USER", userId, "ASSIGN_ROLES", String.join(",", before),
				String.join(",", desired));
	}

	/** 取代角色的畫面集合，驗證全部代碼後才寫入並追加稽核。 */
	@Override
	@Transactional
	public void assignScreens(String operatorId, String roleCode, ScreenAssignmentRequest request) {
		requireRole(operatorId, SystemRole.ADMIN);
		requireExistingRole(roleCode);
		request.screenCodes().forEach(this::requireExistingScreen);
		List<String> before = mapper.findScreenCodesByRole(roleCode);
		mapper.deleteRoleScreens(roleCode);
		request.screenCodes().stream().distinct().forEach(screenCode -> mapper.insertRoleScreen(roleCode, screenCode));
		mapper.insertAuditEvent(operatorId, "ROLE", roleCode, "ASSIGN_SCREENS", String.join(",", before),
				String.join(",", request.screenCodes()));
	}

	/** 確認角色代碼存在且啟用。 */
	private void requireExistingRole(String roleCode) {
		if (mapper.countRole(roleCode) == 0) {
			throw new BusinessException(AuthorizationErrorCode.ROLE_NOT_FOUND);
		}
	}

	/** 確認畫面權限代碼存在且啟用。 */
	private void requireExistingScreen(String screenCode) {
		if (mapper.countScreen(screenCode) == 0) {
			throw new BusinessException(AuthorizationErrorCode.SCREEN_NOT_FOUND);
		}
	}

	/** 禁止操作者異動自己的覆核人員設定，避免自己成為自己的覆核人。 */
	private void requireOtherUser(String operatorId, String reviewerId) {
		if (operatorId.equals(reviewerId)) {
			throw new BusinessException(AuthorizationErrorCode.SELF_REVIEWER_FORBIDDEN);
		}
	}

	/** 確認目標使用者存在且目前具有 REVIEWER 角色。 */
	private UserRow requireExistingReviewer(String reviewerId) {
		UserRow reviewer = mapper.findUser(reviewerId);
		if (reviewer == null || mapper.countUserRole(reviewerId, SystemRole.REVIEWER.code()) == 0) {
			throw new BusinessException(AuthorizationErrorCode.REVIEWER_NOT_FOUND);
		}
		return reviewer;
	}
}
