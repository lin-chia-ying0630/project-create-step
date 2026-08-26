package tw.com.insurance.api.common;

import tw.com.insurance.api.common.error.ErrorCode;

public class BusinessException extends RuntimeException {
	private final ErrorCode error;

	public BusinessException(ErrorCode error) {
		super(error.message());
		this.error = error;
	}

	public String errorCode() {
		return error.code();
	}

	/** 回傳建立例外時使用的固定錯誤契約。 */
	public ErrorCode error() {
		return error;
	}
}
