package tw.com.insurance.api.customer.domain;

import java.util.Optional;

/** 依通訊地址地區執行電話與手機的基本格式驗證。 */
public final class CustomerPhoneNumberValidator {
	private static final String TAIWAN_MOBILE_PATTERN = "09[0-9]{8}";
	private static final String TAIWAN_PHONE_PATTERN = "0[2-8][0-9]{7,8}";
	private static final String INTERNATIONAL_PHONE_PATTERN = "\\+[1-9][0-9]{7,14}";

	private CustomerPhoneNumberValidator() {
	}

	/**
	 * 移除顯示分隔符號並依地址地區驗證；國外號碼必須包含國際國碼。
	 *
	 * @param region
	 *            通訊地址地區
	 * @param type
	 *            聯絡資料類型
	 * @param value
	 *            使用者輸入的電話號碼
	 * @return 有效時回傳正規化號碼，空白或無效時回傳空值
	 */
	public static Optional<String> normalize(AddressRegion region, CustomerContactType type, String value) {
		if (value == null || value.isBlank()) {
			return Optional.empty();
		}
		String normalized = value.trim().replaceAll("[() .-]", "");
		boolean valid = region == AddressRegion.TAIWAN
				? isValidTaiwanNumber(type, normalized)
				: normalized.matches(INTERNATIONAL_PHONE_PATTERN);
		return valid ? Optional.of(normalized) : Optional.empty();
	}

	/** 臺灣手機使用 09 開頭十碼；聯絡與公司電話使用含區碼的市話基本格式。 */
	private static boolean isValidTaiwanNumber(CustomerContactType type, String value) {
		return type == CustomerContactType.MOBILE
				? value.matches(TAIWAN_MOBILE_PATTERN)
				: value.matches(TAIWAN_PHONE_PATTERN);
	}
}
