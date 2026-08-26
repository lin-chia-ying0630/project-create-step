package tw.com.insurance.api.review.service.handler;

import tw.com.insurance.api.review.domain.ReviewOperationType;

/** 將單一覆核操作的 payload 解析與正式 use case 呼叫隔離於可測試 handler。 */
public interface ReviewOperationHandler {
	/** 回傳此 handler 唯一支援的覆核操作類型。 */
	ReviewOperationType operationType();

	/** 解析已解密 payload 並執行正式業務異動；交易仍由外層覆核 use case 管理。 */
	Object execute(byte[] payload, String reviewerId, String requestId) throws Exception;
}
