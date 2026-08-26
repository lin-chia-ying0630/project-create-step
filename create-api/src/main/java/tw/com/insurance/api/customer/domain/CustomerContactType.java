package tw.com.insurance.api.customer.domain;

/** 客戶聯絡資料的固定類型與繁中名稱。 */
public enum CustomerContactType {
	REGISTERED_PHONE("REGISTERED_PHONE", "戶籍電話"),
	CONTACT_PHONE("CONTACT_PHONE", "通訊電話"),
	COMPANY_PHONE("COMPANY_PHONE", "公司電話"),
	MOBILE("MOBILE", "手機"),
	EMAIL("EMAIL", "電子郵件");

	private final String code;
	private final String description;

	CustomerContactType(String code, String description) {
		this.code = code;
		this.description = description;
	}

	/** 回傳持久層使用的聯絡類型代碼。 */
	public String code() {
		return code;
	}

	/** 回傳使用者介面顯示的繁中名稱。 */
	public String description() {
		return description;
	}
}
