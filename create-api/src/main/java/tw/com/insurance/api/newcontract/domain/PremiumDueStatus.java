package tw.com.insurance.api.newcontract.domain;

import java.util.Arrays;

/** 首期保費應收的封閉狀態與使用者顯示文字。 */
public enum PremiumDueStatus {
	PENDING("PENDING", "待收款"), MATCHED("MATCHED", "已銷帳");

	private final String code;
	private final String description;

	PremiumDueStatus(String code, String description) {
		this.code = code;
		this.description = description;
	}

	public String code() {
		return code;
	}

	public String description() {
		return description;
	}

	/** 將資料庫狀態轉為唯一領域定義；未知值代表資料契約已損壞。 */
	public static PremiumDueStatus fromCode(String code) {
		return Arrays.stream(values()).filter(status -> status.code.equals(code)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("未知的首期保費應收狀態：" + code));
	}
}
