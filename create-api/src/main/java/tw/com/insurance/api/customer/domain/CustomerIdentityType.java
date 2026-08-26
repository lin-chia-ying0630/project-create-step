package tw.com.insurance.api.customer.domain;

import java.util.Arrays;

/** 客戶可使用的固定身分識別文件類型。 */
public enum CustomerIdentityType {
	NATIONAL_ID,
	RESIDENT_CERTIFICATE,
	PASSPORT,
	BUSINESS_REGISTRATION_NO;

	/**
	 * 將 API 代碼轉為受控的識別文件類型。
	 *
	 * @param code
	 *            API 傳入的識別類型代碼
	 * @return 對應的識別文件類型
	 * @throws IllegalArgumentException
	 *             代碼不存在時拋出
	 */
	public static CustomerIdentityType fromCode(String code) {
		return Arrays.stream(values()).filter(type -> type.name().equals(code)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("未知的識別類型"));
	}
}
