package tw.com.insurance.api.authorization.domain;

import java.util.Arrays;

/** 系統固定且封閉的授權角色。 */
public enum AuthorizationRole {
	ADMIN("ADMIN", "授權管理員"), REVIEWER("REVIEWER", "覆核人員"), MAKER("MAKER", "登打人員");

	private final String code;
	private final String description;

	AuthorizationRole(String code, String description) {
		this.code = code;
		this.description = description;
	}

	public String code() {
		return code;
	}

	public String description() {
		return description;
	}

	/** 將外部角色代碼嚴格轉成固定角色。 */
	public static AuthorizationRole fromCode(String code) {
		return Arrays.stream(values()).filter(role -> role.code.equals(code)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("未知授權角色代碼：" + code));
	}
}
