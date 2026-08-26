package tw.com.insurance.api.customer.domain;

/** 客戶地址的固定類型與繁中名稱。 */
public enum CustomerAddressType {
	REGISTERED("REGISTERED", "戶籍地址"),
	CONTACT("CONTACT", "通訊地址"),
	COMPANY("COMPANY", "公司地址");

	private final String code;
	private final String description;

	CustomerAddressType(String code, String description) {
		this.code = code;
		this.description = description;
	}

	/** 回傳持久層使用的地址類型代碼。 */
	public String code() {
		return code;
	}

	/** 回傳使用者介面顯示的繁中名稱。 */
	public String description() {
		return description;
	}
}
