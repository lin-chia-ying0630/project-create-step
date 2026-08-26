package tw.com.insurance.api.inquiry.domain;

import org.springframework.http.HttpStatus;
import tw.com.insurance.api.common.error.ErrorCode;

public enum UnderwritingInquiryErrorCode implements ErrorCode {
	NOT_FOUND("INQ-4041", "查無核保照會單", HttpStatus.NOT_FOUND), POLICY_NUMBER_NOT_RESERVED("INQ-4091",
			"照會案件尚未取得固定保單號碼，不得產生照會單", HttpStatus.CONFLICT);

	private final String code;
	private final String message;
	private final HttpStatus httpStatus;
	UnderwritingInquiryErrorCode(String code, String message, HttpStatus httpStatus) {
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
