package tw.com.insurance.api.authorization.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.mockito.InOrder;
import tw.com.insurance.api.authorization.application.SystemRole;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.CreateUserRequest;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.CreateReviewerRequest;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.ScreenAssignmentRequest;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.RoleAssignmentRequest;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.UpdateReviewerRequest;
import tw.com.insurance.api.authorization.persistence.AuthorizationMapper;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.ReviewerRow;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.RoleRow;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.ScreenRow;
import tw.com.insurance.api.authorization.persistence.AuthorizationRows.UserRow;
import tw.com.insurance.api.common.BusinessException;

class AuthorizationServiceImplTest {
	@Mock
	private AuthorizationMapper mapper;
	private AuthorizationServiceImpl service;

	@BeforeEach
	void setUp() {
		MockitoAnnotations.openMocks(this);
		service = new AuthorizationServiceImpl(mapper);
	}

	@Test
	void reviewerDirectoryPassesCurrentUserToSqlExclusion() {
		when(mapper.findReviewersExcluding("maker-01", "REVIEWER", "王"))
				.thenReturn(List.of(new ReviewerRow("reviewer-02", "王覆核")));

		assertThat(service.findReviewersExcluding("maker-01", " 王 ")).singleElement()
				.satisfies(item -> assertThat(item.userId()).isEqualTo("reviewer-02"));
		verify(mapper).findReviewersExcluding("maker-01", "REVIEWER", "王");
	}

	@Test
	void createReviewerCreatesUserRoleAndAuditInOrder() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));
		when(mapper.findUser("reviewer-02")).thenReturn(new UserRow("reviewer-02", "王覆核", "Y"));
		when(mapper.countUserRole("reviewer-02", "REVIEWER")).thenReturn(0);

		service.createReviewer("admin-01", new CreateReviewerRequest("reviewer-02"));

		InOrder order = inOrder(mapper);
		order.verify(mapper).insertUserRole("reviewer-02", "REVIEWER");
		order.verify(mapper).insertAuditEvent("admin-01", "USER", "reviewer-02", "CREATE_REVIEWER", null, "王覆核");
	}

	@Test
	void reviewerManagementRejectsCurrentUser() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));

		assertThatThrownBy(() -> service.createReviewer("admin-01", new CreateReviewerRequest("admin-01")))
				.isInstanceOf(BusinessException.class).hasMessage("不可新增、修改或刪除本人的覆核人員設定");
		verify(mapper, never()).insertUserRole("admin-01", "REVIEWER");

		assertThatThrownBy(() -> service.updateReviewer("admin-01", "admin-01", new UpdateReviewerRequest("本人")))
				.isInstanceOf(BusinessException.class).hasMessage("不可新增、修改或刪除本人的覆核人員設定");
		assertThatThrownBy(() -> service.deleteReviewer("admin-01", "admin-01")).isInstanceOf(BusinessException.class)
				.hasMessage("不可新增、修改或刪除本人的覆核人員設定");
		verify(mapper, never()).updateUserName("admin-01", "本人");
		verify(mapper, never()).deleteUserRole("admin-01", "REVIEWER");
	}

	@Test
	void updateReviewerChangesNameAndAuditsBeforeAfterValues() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));
		when(mapper.findUser("reviewer-02")).thenReturn(new UserRow("reviewer-02", "王覆核", "Y"));
		when(mapper.countUserRole("reviewer-02", "REVIEWER")).thenReturn(1);

		service.updateReviewer("admin-01", "reviewer-02", new UpdateReviewerRequest("王大明"));

		verify(mapper).updateUserName("reviewer-02", "王大明");
		verify(mapper).insertAuditEvent("admin-01", "USER", "reviewer-02", "UPDATE_REVIEWER", "王覆核", "王大明");
	}

	@Test
	void deleteReviewerOnlyRemovesReviewerRole() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));
		when(mapper.findUser("reviewer-02")).thenReturn(new UserRow("reviewer-02", "王覆核", "Y"));
		when(mapper.countUserRole("reviewer-02", "REVIEWER")).thenReturn(1);

		service.deleteReviewer("admin-01", "reviewer-02");

		verify(mapper).deleteUserRole("reviewer-02", "REVIEWER");
		verify(mapper).insertAuditEvent("admin-01", "USER", "reviewer-02", "DELETE_REVIEWER", "王覆核", null);
	}

	@Test
	void reviewerWithPendingAssignmentsCannotLoseRole() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));
		when(mapper.findUser("reviewer-02")).thenReturn(new UserRow("reviewer-02", "王覆核", "Y"));
		when(mapper.countUserRole("reviewer-02", "REVIEWER")).thenReturn(1);
		when(mapper.deleteUserRole("reviewer-02", "REVIEWER"))
				.thenThrow(new DataIntegrityViolationException("pending assignment"));

		assertThatThrownBy(() -> service.deleteReviewer("admin-01", "reviewer-02"))
				.isInstanceOf(BusinessException.class).hasMessage("此覆核人員仍有待覆核案件，請先完成或轉派案件");
		verify(mapper, never()).insertAuditEvent("admin-01", "USER", "reviewer-02", "DELETE_REVIEWER", "王覆核", null);
	}

	@Test
	void assigningSameReviewerRoleDoesNotDeleteProtectedRole() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));
		when(mapper.findUser("reviewer-02")).thenReturn(new UserRow("reviewer-02", "王覆核", "Y"));
		when(mapper.countRole("REVIEWER")).thenReturn(1);
		when(mapper.findRoleCodes("reviewer-02")).thenReturn(List.of("REVIEWER"));

		service.assignRoles("admin-01", "reviewer-02", new RoleAssignmentRequest(List.of("REVIEWER")));

		verify(mapper, never()).deleteUserRole("reviewer-02", "REVIEWER");
		verify(mapper, never()).insertUserRole("reviewer-02", "REVIEWER");
	}

	@Test
	void assignmentRequiresActiveReviewerDifferentFromMaker() {
		when(mapper.findUser("reviewer-02")).thenReturn(new UserRow("reviewer-02", "王覆核", "Y"));
		when(mapper.countUserRole("reviewer-02", "REVIEWER")).thenReturn(1);

		service.requireAssignableReviewer("maker-01", "reviewer-02");

		verify(mapper).countUserRole("reviewer-02", "REVIEWER");
		assertThatThrownBy(() -> service.requireAssignableReviewer("reviewer-02", "reviewer-02"))
				.isInstanceOf(BusinessException.class).hasMessageContaining("與送審人相同");
	}

	@Test
	void currentAuthorizationIncludesChineseRoleNamesFromFixedEnum() {
		when(mapper.findUser("reviewer-01")).thenReturn(new UserRow("reviewer-01", "王覆核", "Y"));
		when(mapper.findRoleCodes("reviewer-01")).thenReturn(List.of("MAKER", "REVIEWER"));
		when(mapper.findScreensByUser("reviewer-01"))
				.thenReturn(List.of(new ScreenRow("REVIEW_WORK_QUEUE", "覆核工作台", "review-work-queue")));

		var current = service.current("reviewer-01");

		assertThat(current.userId()).isEqualTo("reviewer-01");
		assertThat(current.roleNamesZhTw()).containsExactly("登打人員", "覆核人員");
		assertThat(current.routeNames()).containsExactly("review-work-queue");
	}

	@Test
	void roleAdministrationUsesChineseNamesFromFixedEnum() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));
		when(mapper.findRoles()).thenReturn(List.of(new RoleRow("REVIEWER", "Y")));
		when(mapper.findScreenCodesByRole("REVIEWER")).thenReturn(List.of("REVIEW_WORK_QUEUE"));

		var roles = service.findRoles("admin-01");

		assertThat(roles).singleElement().satisfies(role -> {
			assertThat(role.roleCode()).isEqualTo("REVIEWER");
			assertThat(role.roleNameZhTw()).isEqualTo("覆核人員");
		});
	}

	@Test
	void userWithoutReviewerRoleCannotUseReviewFunction() {
		when(mapper.findRoleCodes("maker-01")).thenReturn(List.of("MAKER"));

		assertThatThrownBy(() -> service.requireRole("maker-01", SystemRole.REVIEWER))
				.isInstanceOf(BusinessException.class).hasMessage("沒有執行此功能的角色權限");
	}

	@Test
	void createUserWritesAuditInSameServiceTransaction() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));
		when(mapper.findUser("reviewer-02")).thenReturn(null);

		service.createUser("admin-01", new CreateUserRequest("reviewer-02", "王覆核"));

		InOrder order = inOrder(mapper);
		order.verify(mapper).insertUser("reviewer-02", "王覆核");
		order.verify(mapper).insertAuditEvent("admin-01", "USER", "reviewer-02", "CREATE_USER", null, "王覆核");
	}

	@Test
	void invalidScreenIsRejectedBeforeExistingAssignmentsAreDeleted() {
		when(mapper.findRoleCodes("admin-01")).thenReturn(List.of("ADMIN"));
		when(mapper.countRole("REVIEWER")).thenReturn(1);
		when(mapper.countScreen("UNKNOWN_SCREEN")).thenReturn(0);

		assertThatThrownBy(() -> service.assignScreens("admin-01", "REVIEWER",
				new ScreenAssignmentRequest(List.of("UNKNOWN_SCREEN")))).isInstanceOf(BusinessException.class)
				.hasMessage("查無畫面權限");
		verify(mapper, never()).deleteRoleScreens("REVIEWER");
	}
}
