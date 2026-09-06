package tw.com.insurance.api.review.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tw.com.insurance.api.authorization.application.AuthorizationGuard;
import tw.com.insurance.api.authorization.application.SystemRole;
import tw.com.insurance.api.metadata.application.SqlFieldMetadataCatalog;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.review.application.ReviewOperationType;
import tw.com.insurance.api.review.dto.ReviewDtos.ReassignReviewRequest;
import tw.com.insurance.api.review.persistence.ReviewMapper;

/** 驗證覆核工作台分類由後端參與計數與分頁。 */
class ReviewServiceImplTest {
	private final ReviewMapper mapper = mock(ReviewMapper.class);
	private final ReviewOperationHandlerRegistry operationHandlers = mock(ReviewOperationHandlerRegistry.class);
	private final AuthorizationGuard authorizationGuard = mock(AuthorizationGuard.class);
	private final SqlFieldMetadataCatalog fieldMetadataCatalog = mock(SqlFieldMetadataCatalog.class);
	private final ReviewServiceImpl service = new ReviewServiceImpl(mapper, operationHandlers, authorizationGuard,
			fieldMetadataCatalog, new ObjectMapper(), "test-only-encryption-key");

	/** 分類沒有待覆核案件時，只執行 count，不再發出必定為空的分頁查詢。 */
	@Test
	void shouldApplyOperationTypeToCountAndPageQueries() {
		when(mapper.countByStatus("P", null, "CUSTOMER_CREATE", "reviewer-001")).thenReturn(0L);

		var result = service.findPage("reviewer-001", "P", 1, 10, "reviewId,asc", "", "CUSTOMER_CREATE", null,
				"assigned");

		assertThat(result.items()).isEmpty();
		assertThat(result.totalItems()).isZero();
		verify(mapper).countByStatus("P", null, "CUSTOMER_CREATE", "reviewer-001");
		verify(authorizationGuard).requireRole("reviewer-001", SystemRole.REVIEWER);
		verify(mapper, never()).findPage("P", 0, 10, "reviewId", "asc", null, "CUSTOMER_CREATE", "reviewer-001");
	}

	/** 覆核 cursor 綁定篩選條件，並以最後 reviewId 接續查詢下一頁。 */
	@Test
	void shouldTraverseReviewCursorPages() {
		when(mapper.countByStatus("P", null, "CUSTOMER_CREATE", "reviewer-001")).thenReturn(3L);
		when(mapper.findCursor("P", null, 3, "asc", null, "CUSTOMER_CREATE", "reviewer-001"))
				.thenReturn(List.of(reviewRow("review-001"), reviewRow("review-002"), reviewRow("review-003")));

		var first = service.findPage("reviewer-001", "P", 1, 2, "reviewId,asc", "", "CUSTOMER_CREATE", "", "assigned");

		assertThat(first.items()).extracting(item -> item.reviewId()).containsExactly("review-001", "review-002");
		assertThat(first.hasNext()).isTrue();
		assertThat(first.nextCursor()).isNotBlank();

		when(mapper.findCursor("P", "review-002", 3, "asc", null, "CUSTOMER_CREATE", "reviewer-001"))
				.thenReturn(List.of(reviewRow("review-003")));
		var second = service.findPage("reviewer-001", "P", 1, 2, "reviewId,asc", "", "CUSTOMER_CREATE",
				first.nextCursor(), "assigned");

		assertThat(second.page()).isEqualTo(2);
		assertThat(second.items()).extracting(item -> item.reviewId()).containsExactly("review-003");
		assertThat(second.hasNext()).isFalse();
		verify(mapper).findCursor("P", "review-002", 3, "asc", null, "CUSTOMER_CREATE", "reviewer-001");
	}

	/** 欄名與動態代碼中文分別由資料庫 COMMENT 與 payload 所屬模組提供。 */
	@Test
	void shouldReturnFieldValueLabelsFromOperationHandler() throws Exception {
		when(fieldMetadataCatalog.findDescriptionByApiField("registeredPhone"))
				.thenReturn(java.util.Optional.of("戶籍電話"));
		when(operationHandlers.fieldValueLabels(eq(ReviewOperationType.CUSTOMER_CREATE), any(byte[].class)))
				.thenReturn(Map.of("identityTypeCode", Map.of("NATIONAL_ID", "國民身分證")));
		var submitted = service.submit(ReviewOperationType.CUSTOMER_CREATE, "identity-hash",
				Map.of("identityTypeCode", "NATIONAL_ID", "registeredPhone", "0223456789"), "maker-001",
				"reviewer-001");
		ArgumentCaptor<byte[]> payload = ArgumentCaptor.forClass(byte[].class);
		verify(mapper).insertCase(eq(submitted.reviewId()), eq("CUSTOMER_CREATE"), eq("CUS_CREATE"),
				eq("identity-hash"), payload.capture(), eq("maker-001"), eq("reviewer-001"));
		Map<String, Object> row = new HashMap<>();
		row.put("review_id", submitted.reviewId());
		row.put("operation_type", "CUSTOMER_CREATE");
		row.put("payload_ciphertext", payload.getValue());
		row.put("assigned_reviewer_id", "reviewer-001");
		when(mapper.findById(submitted.reviewId())).thenReturn(row);

		var detail = service.findById(submitted.reviewId(), "reviewer-001");

		assertThat(detail.fieldLabels()).containsEntry("registeredPhone", "戶籍電話");
		assertThat(detail.fieldValueLabels()).containsEntry("identityTypeCode", Map.of("NATIONAL_ID", "國民身分證"));
	}

	/** 直接輸入他人案件 ID 時，在解密 payload 前即拒絕存取。 */
	@Test
	void shouldRejectReviewerWhoIsNotAssigned() throws Exception {
		Map<String, Object> row = reviewRow("review-001");
		row.put("assigned_reviewer_id", "reviewer-002");
		when(mapper.findById("review-001")).thenReturn(row);

		assertThatThrownBy(() -> service.findById("review-001", "reviewer-001")).isInstanceOf(BusinessException.class)
				.hasMessage("此覆核案件未指派給目前使用者");
		verify(authorizationGuard).requireRole("reviewer-001", SystemRole.REVIEWER);
		verify(operationHandlers, never()).fieldValueLabels(any(), any());
	}

	/** ADMIN 全部待審範圍不帶指派人條件，與 Reviewer 個人待辦清單分離。 */
	@Test
	void shouldAllowAdminAssignmentManagementScope() {
		when(mapper.countByStatus("P", null, null, null)).thenReturn(0L);

		var result = service.findPage("admin-001", "P", 1, 10, "reviewId,asc", "", "", null, "all");

		assertThat(result.items()).isEmpty();
		verify(authorizationGuard).requireRole("admin-001", SystemRole.ADMIN);
		verify(mapper).countByStatus("P", null, null, null);
	}

	/** 轉派同步更新待審角色關聯與案件歷史欄位，並記錄指派前後人員。 */
	@Test
	void shouldReassignPendingReviewAndAuditBeforeAfter() {
		var submitted = service.submit(ReviewOperationType.CUSTOMER_CREATE, "business-001", Map.of("name", "測試"),
				"maker-001", "reviewer-001");
		ArgumentCaptor<byte[]> payload = ArgumentCaptor.forClass(byte[].class);
		verify(mapper).insertCase(eq(submitted.reviewId()), eq("CUSTOMER_CREATE"), eq("CUS_CREATE"), eq("business-001"),
				payload.capture(), eq("maker-001"), eq("reviewer-001"));
		Map<String, Object> before = reviewRow(submitted.reviewId());
		before.put("payload_ciphertext", payload.getValue());
		before.put("record_version", 0L);
		Map<String, Object> after = new HashMap<>(before);
		after.put("assigned_reviewer_id", "reviewer-002");
		when(mapper.findByIdForUpdate(submitted.reviewId())).thenReturn(before);
		when(mapper.updatePendingAssignment(submitted.reviewId(), "reviewer-002", "admin-001")).thenReturn(1);
		when(mapper.updateAssignment(submitted.reviewId(), "reviewer-002", "admin-001", 0L)).thenReturn(1);
		when(mapper.findById(submitted.reviewId())).thenReturn(after);

		var result = service.reassign(submitted.reviewId(), new ReassignReviewRequest("reviewer-002"), "admin-001",
				"request-001");

		assertThat(result.assignedReviewerId()).isEqualTo("reviewer-002");
		verify(authorizationGuard).requireRole("admin-001", SystemRole.ADMIN);
		verify(authorizationGuard).requireAssignableReviewer("maker-001", "reviewer-002");
		verify(mapper).insertAudit(anyString(), eq(submitted.reviewId()), eq("REASSIGN"), eq("admin-001"),
				eq("request-001"), eq("SUCCESS"), eq("reviewer-001"), eq("reviewer-002"));
	}

	/** 建立覆核 cursor 測試所需的清單 persistence row。 */
	private static Map<String, Object> reviewRow(String reviewId) {
		Map<String, Object> row = new HashMap<>();
		row.put("review_id", reviewId);
		row.put("operation_type", "CUSTOMER_CREATE");
		row.put("business_key", "business-001");
		row.put("review_status", "P");
		row.put("maker_id", "maker-001");
		row.put("assigned_reviewer_id", "reviewer-001");
		return row;
	}
}
