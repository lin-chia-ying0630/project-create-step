package tw.com.insurance.api.review.domain;

import org.springframework.http.HttpStatus;
import tw.com.insurance.api.common.error.ErrorCode;

/** 覆核工作流固定錯誤契約。 */
public enum ReviewErrorCode implements ErrorCode {
	NOT_FOUND("REV-4041", "查無覆核案件", HttpStatus.NOT_FOUND), NOT_ASSIGNED("REV-4031", "此覆核案件未指派給目前使用者",
			HttpStatus.FORBIDDEN), DUPLICATE_PENDING("REV-4091", "相同業務資料已有待覆核案件", HttpStatus.CONFLICT), ALREADY_DECIDED(
					"REV-4092", "覆核案件已處理，請重新整理", HttpStatus.CONFLICT), ASSIGNEE_UNCHANGED("REV-4093", "案件已指派給此覆核人員",
							HttpStatus.CONFLICT), MAKER_CANNOT_REVIEW("REV-4221", "建立人不得覆核自己的案件",
									HttpStatus.UNPROCESSABLE_ENTITY), INVALID_ASSIGNEE("REV-4222", "指定覆核人員目前不可被指派",
											HttpStatus.UNPROCESSABLE_ENTITY), INVALID_PAYLOAD("REV-4001", "覆核案件內容無法解析",
													HttpStatus.BAD_REQUEST), INVALID_STATUS("REV-4002",
															"覆核狀態僅允許 P、A 或 R",
															HttpStatus.BAD_REQUEST), INVALID_OPERATION_TYPE("REV-4003",
																	"覆核功能分類不存在",
																	HttpStatus.BAD_REQUEST), INVALID_ASSIGNMENT_SCOPE(
																			"REV-4004", "覆核清單範圍不存在",
																			HttpStatus.BAD_REQUEST);

	private final String code;
	private final String message;
	private final HttpStatus httpStatus;
	ReviewErrorCode(String code, String message, HttpStatus httpStatus) {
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
