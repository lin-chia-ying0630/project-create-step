package tw.com.insurance.api.authorization.domain;

import org.springframework.http.HttpStatus;
import tw.com.insurance.api.common.error.ErrorCode;

/** 授權模組固定錯誤代碼。 */
public enum AuthorizationErrorCode implements ErrorCode {
	FORBIDDEN("AUTH-4031", "沒有執行此功能的角色權限", HttpStatus.FORBIDDEN), USER_NOT_FOUND("AUTH-4041", "查無使用者",
			HttpStatus.NOT_FOUND), ROLE_NOT_FOUND("AUTH-4042", "查無角色", HttpStatus.NOT_FOUND), SCREEN_NOT_FOUND(
					"AUTH-4043", "查無畫面權限", HttpStatus.NOT_FOUND), REVIEWER_NOT_FOUND("AUTH-4044", "查無覆核人員",
							HttpStatus.NOT_FOUND), USER_ALREADY_EXISTS("AUTH-4091", "使用者已存在",
									HttpStatus.CONFLICT), REVIEWER_ALREADY_EXISTS("AUTH-4092", "此使用者已是覆核人員",
											HttpStatus.CONFLICT), REVIEWER_HAS_PENDING_ASSIGNMENTS("AUTH-4093",
													"此覆核人員仍有待覆核案件，請先完成或轉派案件",
													HttpStatus.CONFLICT), SELF_REVIEWER_FORBIDDEN("AUTH-4221",
															"不可新增、修改或刪除本人的覆核人員設定",
															HttpStatus.UNPROCESSABLE_ENTITY), INVALID_REVIEWER_ASSIGNMENT(
																	"AUTH-4222", "指定覆核人員不存在、已停用、未具覆核角色或與送審人相同",
																	HttpStatus.UNPROCESSABLE_ENTITY);
	private final String code;
	private final String message;
	private final HttpStatus httpStatus;
	AuthorizationErrorCode(String code, String message, HttpStatus httpStatus) {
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
