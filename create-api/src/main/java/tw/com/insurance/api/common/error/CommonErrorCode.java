package tw.com.insurance.api.common.error;

import org.springframework.http.HttpStatus;

public enum CommonErrorCode implements ErrorCode {
	INVALID_REQUEST("REQ-4001", "輸入資料格式錯誤", HttpStatus.BAD_REQUEST), INVALID_CURSOR("REQ-4002",
			"分頁游標無效、已過期或與目前查詢條件不一致", HttpStatus.BAD_REQUEST), SYSTEM_FAILURE("SYS-9001", "系統處理失敗，請稍後再試",
			HttpStatus.INTERNAL_SERVER_ERROR);

	private final String code;
	private final String message;
	private final HttpStatus httpStatus;
	CommonErrorCode(String code, String message, HttpStatus httpStatus) {
		this.code = code;
		this.message = message;
		this.httpStatus = httpStatus;
	}
	public String code() {
		return code;
	}
	public String message() {
		return message;
	}
	public HttpStatus httpStatus() {
		return httpStatus;
	}
}
