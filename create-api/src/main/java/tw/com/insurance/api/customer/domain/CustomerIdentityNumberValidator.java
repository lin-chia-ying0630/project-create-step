package tw.com.insurance.api.customer.domain;

/** 依臺灣現行證號格式驗證客戶識別號碼，不執行外部證件真偽查詢。 */
public final class CustomerIdentityNumberValidator {
	private static final String LETTER_CODES = "ABCDEFGHJKLMNPQRSTUVXYWZIO";

	private CustomerIdentityNumberValidator() {
	}

	/**
	 * 依識別文件類型驗證正規化後的號碼。
	 *
	 * @param type
	 *            識別文件類型
	 * @param value
	 *            僅含大寫英文字母與數字的號碼
	 * @return 格式與適用檢查碼是否有效
	 */
	public static boolean isValid(CustomerIdentityType type, String value) {
		if (value == null || value.isBlank())
			return false;
		return switch (type) {
			case NATIONAL_ID -> value.matches("[A-Z][12][0-9]{8}") && hasValidTaiwanChecksum(value);
			case RESIDENT_CERTIFICATE -> isValidResidentCertificate(value);
			case PASSPORT -> value.matches("[A-Z0-9]{6,20}");
			case BUSINESS_REGISTRATION_NO -> value.matches("[0-9]{8}");
		};
	}

	/**
	 * 依臺灣證件號碼可公開推導的性別碼回傳 M／F；護照及無法判定的證件回傳 X。
	 *
	 * @param type
	 *            識別文件類型
	 * @param value
	 *            已正規化的大寫證件號碼
	 * @return 系統性別碼，無法由證件判定時為 X
	 */
	public static String inferGenderCode(CustomerIdentityType type, String value) {
		if (value == null || value.length() < 2)
			return "X";
		return switch (type) {
			case NATIONAL_ID -> value.charAt(1) == '1' ? "M" : "F";
			case RESIDENT_CERTIFICATE -> inferResidentGender(value);
			case PASSPORT, BUSINESS_REGISTRATION_NO -> "X";
		};
	}

	/** 新式居留證以 8／9 表示性別，舊式居留證以 A/C 或 B/D 表示性別。 */
	private static String inferResidentGender(String value) {
		char marker = value.charAt(1);
		return marker == '8' || marker == 'A' || marker == 'C' ? "M" : "F";
	}

	/** 驗證目前仍可使用的新式及舊式外來人口統一證號。 */
	private static boolean isValidResidentCertificate(String value) {
		if (value.matches("[A-Z][89][0-9]{8}"))
			return hasValidTaiwanChecksum(value);
		if (!value.matches("[A-Z][A-D][0-9]{8}"))
			return false;
		int secondLetterCode = letterCode(value.charAt(1));
		if (secondLetterCode < 10)
			return false;
		return hasValidTaiwanChecksum(value.charAt(0) + String.valueOf(secondLetterCode % 10) + value.substring(2));
	}

	/** 套用國民身分證與新式外來人口統一證號共用的加權檢查碼。 */
	private static boolean hasValidTaiwanChecksum(String value) {
		int firstLetterCode = letterCode(value.charAt(0));
		if (firstLetterCode < 10)
			return false;
		int sum = firstLetterCode / 10 + (firstLetterCode % 10) * 9;
		for (int index = 1; index < 9; index++)
			sum += (value.charAt(index) - '0') * (9 - index);
		sum += value.charAt(9) - '0';
		return sum % 10 == 0;
	}

	/** 將戶政區域英文字母轉為兩位數代碼。 */
	private static int letterCode(char letter) {
		int index = LETTER_CODES.indexOf(letter);
		return index < 0 ? -1 : index + 10;
	}
}
