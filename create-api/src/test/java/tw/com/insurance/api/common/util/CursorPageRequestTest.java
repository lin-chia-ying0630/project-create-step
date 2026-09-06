package tw.com.insurance.api.common.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import tw.com.insurance.api.common.BusinessException;

class CursorPageRequestTest {
	/** 第一頁不需 token，下一頁 token 必須能還原頁次、方向及最後一筆 ID。 */
	@Test
	void shouldRoundTripNextCursorWithoutPersistingFilterText() {
		CursorPageRequest first = CursorPageRequest.of("", 20, "customerId,asc", "customerId", "測試客戶");

		String cursor = first.nextCursor("customer-020");
		CursorPageRequest next = CursorPageRequest.of(cursor, 20, "customerId,asc", "customerId", "測試客戶");

		assertThat(next.page()).isEqualTo(2);
		assertThat(next.pageSize()).isEqualTo(20);
		assertThat(next.sortDirection()).isEqualTo("asc");
		assertThat(next.lastId()).isEqualTo("customer-020");
		assertThat(cursor).doesNotContain("測試客戶");
	}

	/** cursor 不得改變查詢條件、每頁筆數或切換到非唯一排序欄位。 */
	@Test
	void shouldRejectCursorReusedWithDifferentContract() {
		String cursor = CursorPageRequest.of("", 10, "reviewId,desc", "reviewId", "P||CUSTOMER_CREATE")
				.nextCursor("review-010");

		assertThatThrownBy(() -> CursorPageRequest.of(cursor, 20, "reviewId,desc", "reviewId", "P||CUSTOMER_CREATE"))
				.isInstanceOfSatisfying(BusinessException.class,
						error -> assertThat(error.errorCode()).isEqualTo("REQ-4002"));
		assertThatThrownBy(() -> CursorPageRequest.of(cursor, 10, "reviewId,desc", "reviewId", "A||"))
				.isInstanceOf(BusinessException.class);
		assertThatThrownBy(() -> CursorPageRequest.of("", 10, "operationType,asc", "reviewId", "P||"))
				.isInstanceOf(BusinessException.class);
	}

	/** 無法解碼的外部字串必須回傳固定輸入錯誤，不洩漏解析細節。 */
	@Test
	void shouldRejectMalformedCursor() {
		assertThatThrownBy(() -> CursorPageRequest.of("not-a-valid-token", 10, "customerId,asc", "customerId", ""))
				.isInstanceOfSatisfying(BusinessException.class,
						error -> assertThat(error.errorCode()).isEqualTo("REQ-4002"));
	}
}
