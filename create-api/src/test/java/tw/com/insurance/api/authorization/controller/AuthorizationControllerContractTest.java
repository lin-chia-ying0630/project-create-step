package tw.com.insurance.api.authorization.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.CurrentAuthorization;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.CreateReviewerRequest;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.ReviewerOption;
import tw.com.insurance.api.authorization.dto.AuthorizationDtos.UpdateReviewerRequest;
import tw.com.insurance.api.authorization.service.AuthorizationService;

/** 固定目前登入者授權 API 的 JSON 欄位與繁中角色契約。 */
@WebMvcTest(AuthorizationController.class)
class AuthorizationControllerContractTest {
	private final MockMvc mockMvc;

	@Autowired
	AuthorizationControllerContractTest(MockMvc mockMvc) {
		this.mockMvc = mockMvc;
	}

	@MockitoBean
	private AuthorizationService authorizationService;

	@Test
	void currentAuthorizationReturnsAccountRoleNamesAndRoutePermissions() throws Exception {
		when(authorizationService.current("reviewer-01")).thenReturn(new CurrentAuthorization("reviewer-01", "王覆核",
				List.of("REVIEWER"), List.of("覆核人員"), List.of("REVIEW_WORK_QUEUE"), List.of("review-work-queue")));

		mockMvc.perform(get("/api/v1/authorization/me").with(jwt().jwt(token -> token.subject("reviewer-01"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.successCode").value("AUTH-2001"))
				.andExpect(jsonPath("$.data.userId").value("reviewer-01"))
				.andExpect(jsonPath("$.data.roleCodes[0]").value("REVIEWER"))
				.andExpect(jsonPath("$.data.roleNamesZhTw[0]").value("覆核人員"))
				.andExpect(jsonPath("$.data.routeNames[0]").value("review-work-queue"));
	}

	@Test
	void reviewerQueryPassesCurrentUserAndQueryToService() throws Exception {
		when(authorizationService.findReviewersExcluding("admin-01", "王"))
				.thenReturn(List.of(new ReviewerOption("reviewer-02", "王覆核")));

		mockMvc.perform(get("/api/v1/authorization/reviewers").param("query", "王")
				.with(jwt().jwt(token -> token.subject("admin-01"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.successCode").value("AUTH-2006"))
				.andExpect(jsonPath("$.data[0].userId").value("reviewer-02"));
		verify(authorizationService).findReviewersExcluding("admin-01", "王");
	}

	@Test
	void reviewerCrudReturnsUniqueSuccessCodes() throws Exception {
		mockMvc.perform(post("/api/v1/authorization/reviewers").contentType("application/json")
				.content("{\"userId\":\"reviewer-02\"}")
				.with(jwt().jwt(token -> token.subject("admin-01"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.successCode").value("AUTH-2009"));
		mockMvc.perform(put("/api/v1/authorization/reviewers/reviewer-02").contentType("application/json")
				.content("{\"userName\":\"王大明\"}").with(jwt().jwt(token -> token.subject("admin-01"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.successCode").value("AUTH-2010"));
		mockMvc.perform(delete("/api/v1/authorization/reviewers/reviewer-02")
				.with(jwt().jwt(token -> token.subject("admin-01"))))
				.andExpect(status().isOk()).andExpect(jsonPath("$.successCode").value("AUTH-2011"));

		verify(authorizationService).createReviewer("admin-01", new CreateReviewerRequest("reviewer-02"));
		verify(authorizationService).updateReviewer("admin-01", "reviewer-02", new UpdateReviewerRequest("王大明"));
		verify(authorizationService).deleteReviewer("admin-01", "reviewer-02");
	}
}
