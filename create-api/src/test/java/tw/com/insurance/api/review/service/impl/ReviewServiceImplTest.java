package tw.com.insurance.api.review.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tw.com.insurance.api.newcontract.codedefinition.dto.CodeDefinitionDto;
import tw.com.insurance.api.newcontract.codedefinition.service.CodeDefinitionService;
import tw.com.insurance.api.review.domain.ReviewOperationType;
import tw.com.insurance.api.review.service.handler.ReviewOperationHandlerRegistry;
import tw.com.insurance.api.review.persistence.ReviewMapper;

/** 驗證覆核工作台分類由後端參與計數與分頁。 */
class ReviewServiceImplTest {
	private final ReviewMapper mapper = mock(ReviewMapper.class);
	private final CodeDefinitionService codeDefinitionService = mock(CodeDefinitionService.class);
	private final ReviewServiceImpl service = new ReviewServiceImpl(mapper, mock(ReviewOperationHandlerRegistry.class),
			new ObjectMapper(), codeDefinitionService, "test-only-encryption-key");

	/** 分類沒有待覆核案件時，只執行 count，不再發出必定為空的分頁查詢。 */
	@Test
	void shouldApplyOperationTypeToCountAndPageQueries() {
		when(mapper.countByStatus("P", null, "CUSTOMER_CREATE")).thenReturn(0L);

		var result = service.findPage("P", 1, 10, "reviewId,asc", "", "CUSTOMER_CREATE");

		assertThat(result.items()).isEmpty();
		assertThat(result.totalItems()).isZero();
		verify(mapper).countByStatus("P", null, "CUSTOMER_CREATE");
		verify(mapper, never()).findPage("P", 0, 10, "reviewId", "asc", null, "CUSTOMER_CREATE");
	}

	/** 覆核 cursor 綁定篩選條件，並以最後 reviewId 接續查詢下一頁。 */
	@Test
	void shouldTraverseReviewCursorPages() {
		when(mapper.countByStatus("P", null, "CUSTOMER_CREATE")).thenReturn(3L);
		when(mapper.findCursor("P", null, 3, "asc", null, "CUSTOMER_CREATE"))
				.thenReturn(List.of(reviewRow("review-001"), reviewRow("review-002"), reviewRow("review-003")));

		var first = service.findPage("P", 1, 2, "reviewId,asc", "", "CUSTOMER_CREATE", "");

		assertThat(first.items()).extracting(item -> item.reviewId()).containsExactly("review-001", "review-002");
		assertThat(first.hasNext()).isTrue();
		assertThat(first.nextCursor()).isNotBlank();

		when(mapper.findCursor("P", "review-002", 3, "asc", null, "CUSTOMER_CREATE"))
				.thenReturn(List.of(reviewRow("review-003")));
		var second = service.findPage("P", 1, 2, "reviewId,asc", "", "CUSTOMER_CREATE",
				first.nextCursor());

		assertThat(second.page()).isEqualTo(2);
		assertThat(second.items()).extracting(item -> item.reviewId()).containsExactly("review-003");
		assertThat(second.hasNext()).isFalse();
		verify(mapper).findCursor("P", "review-002", 3, "asc", null, "CUSTOMER_CREATE");
	}

	/** 身分文件中文須取自代碼設定服務，不得由前端或 enum 另建對照。 */
	@Test
	void shouldReturnConfiguredIdentityTypeDescription() {
		when(codeDefinitionService.findActiveOptions("customer-master", "identity_type_code"))
				.thenReturn(List.of(new CodeDefinitionDto("NATIONAL_ID", "國民身分證", "National ID", null, null,
						null, null, null, "1.0")));
		var submitted = service.submit(ReviewOperationType.CUSTOMER_CREATE, "identity-hash",
				Map.of("identityTypeCode", "NATIONAL_ID"), "maker-001");
		ArgumentCaptor<byte[]> payload = ArgumentCaptor.forClass(byte[].class);
		verify(mapper).insertCase(eq(submitted.reviewId()), eq("CUSTOMER_CREATE"), eq("CUS_CREATE"),
				eq("identity-hash"), payload.capture(), eq("maker-001"));
		Map<String, Object> row = new HashMap<>();
		row.put("review_id", submitted.reviewId());
		row.put("operation_type", "CUSTOMER_CREATE");
		row.put("payload_ciphertext", payload.getValue());
		when(mapper.findById(submitted.reviewId())).thenReturn(row);

		var detail = service.findById(submitted.reviewId());

		assertThat(detail.fieldValueLabels()).containsEntry("identityTypeCode",
				Map.of("NATIONAL_ID", "國民身分證"));
	}

	/** 建立覆核 cursor 測試所需的清單 persistence row。 */
	private static Map<String, Object> reviewRow(String reviewId) {
		Map<String, Object> row = new HashMap<>();
		row.put("review_id", reviewId);
		row.put("operation_type", "CUSTOMER_CREATE");
		row.put("business_key", "business-001");
		row.put("review_status", "P");
		row.put("maker_id", "maker-001");
		return row;
	}
}
