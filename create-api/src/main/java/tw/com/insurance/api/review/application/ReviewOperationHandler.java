package tw.com.insurance.api.review.application;

import java.util.Map;

/** 定義覆核核准後執行正式業務 use case 的跨模組 application contract。 */
public interface ReviewOperationHandler {
	/** 回傳此 handler 唯一支援的覆核操作類型。 */
	ReviewOperationType operationType();

	/** 解析已解密 payload 並執行正式異動；交易由外層覆核 use case 管理。 */
	Object execute(byte[] payload, String reviewerId, String requestId) throws Exception;

	/** 回傳 payload 內動態代碼欄位的繁中對照；沒有動態代碼時回傳空集合。 */
	default Map<String, Map<String, String>> fieldValueLabels(byte[] payload) throws Exception {
		return Map.of();
	}
}
