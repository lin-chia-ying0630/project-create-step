package tw.com.insurance.api.review.service.impl;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 依固定覆核操作類型選擇唯一 handler，避免 application service 持續擴張 switch。 */
@Component
public class ReviewOperationHandlerRegistry {
	private final Map<ReviewOperationType, ReviewOperationHandler> handlers;

	/** 建立操作類型與 handler 的唯一對照，重複或缺少類型在啟動時立即失敗。 */
	public ReviewOperationHandlerRegistry(List<ReviewOperationHandler> handlers) {
		Map<ReviewOperationType, ReviewOperationHandler> indexed = new EnumMap<>(ReviewOperationType.class);
		for (ReviewOperationHandler handler : handlers) {
			if (indexed.put(handler.operationType(), handler) != null)
				throw new IllegalStateException("覆核操作 handler 重複: " + handler.operationType());
		}
		if (indexed.size() != ReviewOperationType.values().length)
			throw new IllegalStateException("覆核操作 handler 未完整註冊");
		this.handlers = Map.copyOf(indexed);
	}

	/** 將覆核操作交由已註冊的唯一 handler 執行。 */
	public Object execute(ReviewOperationType operationType, byte[] payload, String reviewerId, String requestId)
			throws Exception {
		return handlers.get(operationType).execute(payload, reviewerId, requestId);
	}

	/** 由所屬業務模組提供 payload 中動態代碼的繁中對照。 */
	public Map<String, Map<String, String>> fieldValueLabels(ReviewOperationType operationType, byte[] payload)
			throws Exception {
		return handlers.get(operationType).fieldValueLabels(payload);
	}
}
