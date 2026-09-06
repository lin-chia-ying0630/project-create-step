package tw.com.insurance.api.codedefinition.domain;

import org.springframework.http.HttpStatus;
import tw.com.insurance.api.common.error.ErrorCode;

/** 代碼定義基礎服務的固定錯誤代碼與可帶入欄位識別資訊的訊息樣板。 */
public enum CodeDefinitionErrorCode implements ErrorCode {
	CODE_TABLE_NOT_FOUND("COD-5001", "未建立代碼對照表：對應代碼群組 {%s}、代碼欄位 {%s}",
			HttpStatus.INTERNAL_SERVER_ERROR), CODE_VALUE_INVALID("COD-4001", "代碼值無效：對應代碼群組 {%s}、代碼欄位 {%s}",
					HttpStatus.BAD_REQUEST);

	private final String code;
	private final String message;
	private final HttpStatus httpStatus;

	CodeDefinitionErrorCode(String code, String message, HttpStatus httpStatus) {
		this.code = code;
		this.message = message;
		this.httpStatus = httpStatus;
	}

	@Override
	public String code() {
		return code;
	}

	@Override
	public String message() {
		return message;
	}

	@Override
	public HttpStatus httpStatus() {
		return httpStatus;
	}
}
