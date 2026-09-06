package tw.com.insurance.api.review.service.impl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 驗證覆核 handler 註冊表拒絕缺少或重複的操作實作。 */
class ReviewOperationHandlerRegistryTest {
	@Test
	void 缺少任何覆核操作Handler時應立即失敗() {
		var incomplete = Arrays.stream(ReviewOperationType.values()).skip(1).map(this::handler).toList();

		assertThatThrownBy(() -> new ReviewOperationHandlerRegistry(incomplete))
				.isInstanceOf(IllegalStateException.class).hasMessage("覆核操作 handler 未完整註冊");
	}

	@Test
	void 重複覆核操作Handler時應立即失敗() {
		var handlers = new java.util.ArrayList<ReviewOperationHandler>();
		Arrays.stream(ReviewOperationType.values()).map(this::handler).forEach(handlers::add);
		handlers.add(handler(ReviewOperationType.CUSTOMER_CREATE));

		assertThatThrownBy(() -> new ReviewOperationHandlerRegistry(handlers)).isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("覆核操作 handler 重複");
	}

	/** 建立只用於 registry 結構測試的無副作用 handler。 */
	private ReviewOperationHandler handler(ReviewOperationType operationType) {
		return new ReviewOperationHandler() {
			@Override
			public ReviewOperationType operationType() {
				return operationType;
			}

			@Override
			public Object execute(byte[] payload, String reviewerId, String requestId) {
				return null;
			}
		};
	}
}
