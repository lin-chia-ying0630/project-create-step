package tw.com.insurance.api.common.error;

import org.springframework.http.HttpStatus;

/** 固定業務錯誤的代碼、訊息與 HTTP 狀態契約。 */
public interface ErrorCode {
	String code();
	String message();
	HttpStatus httpStatus();
}
