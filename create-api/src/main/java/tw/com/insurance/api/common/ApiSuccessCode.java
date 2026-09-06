package tw.com.insurance.api.common;

/** API 固定成功代碼與繁體中文訊息的唯一來源。 */
public enum ApiSuccessCode {
	AUTH_CURRENT_QUERIED("AUTH-2001", "目前使用者授權查詢成功"), AUTH_USERS_QUERIED("AUTH-2002", "使用者授權清單查詢成功"), AUTH_USER_CREATED(
			"AUTH-2003", "使用者建立成功"), AUTH_ROLES_QUERIED("AUTH-2004", "角色清單查詢成功"), AUTH_SCREENS_QUERIED("AUTH-2005",
					"畫面權限清單查詢成功"), AUTH_REVIEWERS_QUERIED("AUTH-2006", "覆核人員清單查詢成功"), AUTH_USER_ROLES_UPDATED(
							"AUTH-2007",
							"使用者角色更新成功"), AUTH_ROLE_SCREENS_UPDATED("AUTH-2008", "角色畫面權限更新成功"), AUTH_REVIEWER_CREATED(
									"AUTH-2009",
									"覆核人員建立成功"), AUTH_REVIEWER_UPDATED("AUTH-2010", "覆核人員修改成功"), AUTH_REVIEWER_DELETED(
											"AUTH-2011", "覆核人員刪除成功"), CUSTOMER_CREATE_SUBMITTED("CUS-2001",
													"客戶建立已送覆核"), CUSTOMERS_QUERIED("CUS-2002",
															"客戶清單查詢成功"), CUSTOMER_EDIT_DETAIL_QUERIED("CUS-2003",
																	"客戶調整資料查詢成功"), CUSTOMER_UPDATE_SUBMITTED("CUS-2004",
																			"客戶修改已送覆核"), CUSTOMER_DETAIL_QUERIED(
																					"CUS-2005",
																					"客戶完整資料查詢成功"), CUSTOMER_DELETE_SUBMITTED(
																							"CUS-2006",
																							"客戶刪除已送覆核"), INQUIRIES_QUERIED(
																									"INQ-2001",
																									"核保照會單清單查詢成功"), INQUIRY_QUERIED(
																											"INQ-2002",
																											"核保照會單查詢成功"), INQUIRY_PDF_CREATED(
																													"INQ-2003",
																													"核保照會單 PDF 產生成功"), SQL_FIELD_METADATA_QUERIED(
																															"META-2001",
																															"SQL 欄位中文名稱查詢成功"), CODE_DEFINITION_TABLES_QUERIED(
																																	"CODE-2001",
																																	"代碼表清單查詢成功"), CODE_DEFINITION_OPTIONS_QUERIED(
																																			"CODE-2002",
																																			"代碼對照查詢成功"), CODE_DEFINITION_PAGE_QUERIED(
																																					"CODE-2003",
																																					"代碼對照分頁查詢成功"), APPLICATION_CREATE_SUBMITTED(
																																							"NCT-2001",
																																							"保單登打已送覆核"), PAYMENT_INSTRUMENT_VALIDATED(
																																									"NCT-2002",
																																									"付款資料格式驗證成功"), POLICY_NUMBER_RESERVE_SUBMITTED(
																																											"NCT-2003",
																																											"保單號碼編發已送覆核"), APPLICATION_QUERIED(
																																													"NCT-2004",
																																													"保單資料查詢成功"), APPLICATIONS_QUERIED(
																																															"NCT-2005",
																																															"保單資料清單查詢成功"), PREMIUM_DUE_QUERIED(
																																																	"NCT-2006",
																																																	"首期保費應繳資料查詢成功"), REMITTANCE_SLIP_SUBMITTED(
																																																			"NCT-2007",
																																																			"新增送金單已送覆核"), UNDERWRITING_BATCH_SUBMITTED(
																																																					"NCT-2008",
																																																					"新契約批次承保作業已送覆核"), UNDERWRITING_BATCH_EXECUTIONS_QUERIED(
																																																							"NCT-2009",
																																																							"新契約批次承保執行紀錄查詢成功"), UNDERWRITING_REVIEW_CANDIDATES_QUERIED(
																																																									"NCT-2010",
																																																									"待核保審查清單查詢成功"), UNDERWRITING_REVIEW_QUERIED(
																																																											"NCT-2011",
																																																											"核保審查案件查詢成功"), UNDERWRITING_OUTCOMES_QUERIED(
																																																													"NCT-2012",
																																																													"核保結果選項查詢成功"), UNDERWRITING_DECISION_SUBMITTED(
																																																															"NCT-2013",
																																																															"核保結果修改已送覆核"), POLICY_REVERSAL_PREVIEW_QUERIED(
																																																																	"NCT-2014",
																																																																	"承保撤回預覽查詢成功"), REVERSIBLE_POLICIES_QUERIED(
																																																																			"NCT-2015",
																																																																			"可承保撤回保單查詢成功"), POLICY_REVERSAL_SUBMITTED(
																																																																					"NCT-2016",
																																																																					"承保撤回已送覆核"), PRODUCT_DEFINITIONS_QUERIED(
																																																																							"PRD-2001",
																																																																							"保險商品定義查詢成功"), POSTAL_CODE_QUERIED(
																																																																									"PST-2001",
																																																																									"郵遞區號查詢成功"), REVIEWS_QUERIED(
																																																																											"REV-2001",
																																																																											"覆核待辦查詢成功"), REVIEW_OPERATION_TYPES_QUERIED(
																																																																													"REV-2002",
																																																																													"覆核功能對照查詢成功"), REVIEW_DETAIL_QUERIED(
																																																																															"REV-2003",
																																																																															"覆核明細查詢成功"), REVIEW_APPROVED(
																																																																																	"REV-2004",
																																																																																	"覆核核准完成"), REVIEW_REJECTED(
																																																																																			"REV-2005",
																																																																																			"覆核退回完成"), REVIEW_ASSIGNEES_QUERIED(
																																																																																					"REV-2006",
																																																																																					"可指派覆核人員查詢成功"), REVIEW_REASSIGNED(
																																																																																							"REV-2007",
																																																																																							"覆核案件轉派完成"), SSO_AUTHENTICATED(
																																																																																									"SEC-2001",
																																																																																									"已登入");

	private final String code;
	private final String message;

	ApiSuccessCode(String code, String message) {
		this.code = code;
		this.message = message;
	}

	public String code() {
		return code;
	}

	public String message() {
		return message;
	}
}
