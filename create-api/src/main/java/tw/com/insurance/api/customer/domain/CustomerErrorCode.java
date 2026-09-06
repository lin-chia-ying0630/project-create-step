package tw.com.insurance.api.customer.domain;

import org.springframework.http.HttpStatus;
import tw.com.insurance.api.common.error.ErrorCode;

public enum CustomerErrorCode implements ErrorCode {
	INVALID_CUSTOMER_TYPE("CUS-4000", "客戶類型僅可為自然人或公司行號", HttpStatus.BAD_REQUEST), INVALID_IDENTITY_NUMBER("CUS-4001",
			"證件號碼格式或檢查碼錯誤", HttpStatus.BAD_REQUEST), PERSON_REQUIRED_FIELDS("CUS-4002", "自然人須填寫出生日期，性別由證件號碼帶入",
					HttpStatus.BAD_REQUEST), ORGANIZATION_REQUIRED_FIELDS("CUS-4003", "公司行號須填寫負責人、行業別及組織類型",
							HttpStatus.BAD_REQUEST), INVALID_BUSINESS_NO("CUS-4004", "公司行號須使用 8 碼統一編號",
									HttpStatus.BAD_REQUEST), INVALID_IDENTITY_TYPE("CUS-4007", "識別類型不適用於目前客戶類型",
											HttpStatus.BAD_REQUEST), INVALID_ADDRESS("CUS-4008",
													"地址須符合臺灣地區路街／巷弄／村里及門牌格式", HttpStatus.BAD_REQUEST), PHONE_REQUIRED(
															"CUS-4009", "自然人須於戶籍電話或手機至少填寫一項；公司行號須填寫公司電話",
															HttpStatus.BAD_REQUEST), INVALID_PHONE_NUMBER("CUS-4010",
																	"電話號碼格式錯誤；國外號碼須包含 +國碼",
																	HttpStatus.BAD_REQUEST), ADDRESS_REQUIRED(
																			"CUS-4011", "自然人須於戶籍地址或公司地址至少填寫一項",
																			HttpStatus.BAD_REQUEST), PHONE_ADDRESS_REQUIRED(
																					"CUS-4012",
																					"戶籍電話須填有戶籍地址；公司電話須填有公司地址",
																					HttpStatus.BAD_REQUEST), COMPANY_ADDRESS_REQUIRED(
																							"CUS-4013", "公司行號須填寫公司地址",
																							HttpStatus.BAD_REQUEST), IMMUTABLE_IDENTITY(
																									"CUS-4014",
																									"修改客戶時不可變更識別類型或證件號碼",
																									HttpStatus.BAD_REQUEST), CUSTOMER_NOT_FOUND(
																											"CUS-4041",
																											"查無客戶資料",
																											HttpStatus.NOT_FOUND), VERSION_CONFLICT(
																													"CUS-4092",
																													"客戶資料已被其他人修改，請重新查詢後再送出",
																													HttpStatus.CONFLICT), STATUS_CONFLICT(
																															"CUS-4093",
																															"客戶已非啟用狀態，無法重複刪除",
																															HttpStatus.CONFLICT), DUPLICATE_IDENTITY(
																																	"CUS-4091",
																																	"此身分識別資料已建立客戶",
																																	HttpStatus.CONFLICT);

	private final String code;
	private final String message;
	private final HttpStatus httpStatus;
	CustomerErrorCode(String code, String message, HttpStatus httpStatus) {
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
