package tw.com.insurance.api.review.application;

/** 跨業務模組共用的固定覆核操作種類與功能代碼。 */
public enum ReviewOperationType {
	CUSTOMER_CREATE("CUS_CREATE", "客戶建立"), CUSTOMER_UPDATE("CUS_UPDATE", "客戶修改"), CUSTOMER_DELETE("CUS_DELETE",
			"客戶刪除"), APPLICATION_CREATE("APP_CREATE", "保單登打"), POLICY_NUMBER_RESERVE("APP_POLICY_NO",
					"保單號碼編發"), POLICY_REVERSAL("POL_REVERSAL", "承保撤回"), UNDERWRITING_BATCH_ENQUEUE("UW_BATCH",
							"新契約批次承保作業"), UNDERWRITING_DECISION("UW_DECISION",
									"核保審查結果"), INITIAL_PREMIUM_MATCH("PRM_MATCH", "首期保費資料");

	private final String functionCode;
	private final String description;

	ReviewOperationType(String functionCode, String description) {
		this.functionCode = functionCode;
		this.description = description;
	}

	/** 回傳待審防重鎖使用的固定功能代碼。 */
	public String functionCode() {
		return functionCode;
	}

	/** 回傳前端顯示使用的繁體中文操作名稱。 */
	public String description() {
		return description;
	}
}
