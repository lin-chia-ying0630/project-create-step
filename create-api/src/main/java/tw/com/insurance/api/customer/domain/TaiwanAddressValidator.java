package tw.com.insurance.api.customer.domain;

/** 驗證臺灣地區通訊地址的基本可投遞格式，不宣稱查證實際門牌是否存在。 */
public final class TaiwanAddressValidator {
	private TaiwanAddressValidator() {
	}

	/**
	 * 驗證臺灣前三碼郵遞區號的輸入格式。
	 *
	 * @param postalCode
	 *            郵遞區號
	 * @return 是否為三位數格式
	 */
	public static boolean isValidPostalCodeFormat(String postalCode) {
		return postalCode != null && postalCode.matches("[0-9]{3}");
	}

	/**
	 * 驗證含行政區、路街／巷弄／村里及門牌號碼的地址文字。
	 *
	 * @param address
	 *            使用者輸入的路街、巷弄、村里及門牌地址；行政區與郵遞區號分欄保存
	 * @return 是否符合臺灣地址基本格式
	 */
	public static boolean isValidAddress(String address) {
		if (address == null)
			return false;
		String normalized = address.trim().replaceAll("\\s+", " ");
		if (normalized.length() < 5 || normalized.length() > 300)
			return false;
		if (!normalized.matches("[\\p{IsHan}A-Za-z0-9０-９\\s之號樓室段路街巷弄村里鄰庄、，.．\\-－—]+"))
			return false;
		boolean hasTaiwanAddressUnit = normalized.matches(".*[路街巷弄村里鄰庄].*");
		boolean hasHouseNumber = normalized.matches(".*[0-9０-９]+之?[0-9０-９]*號.*");
		return hasTaiwanAddressUnit && hasHouseNumber;
	}

	/** 驗證國外地址的基本可保存格式，不套用臺灣門牌或郵遞區號規則。 */
	public static boolean isValidForeignAddress(String address) {
		if (address == null)
			return false;
		String normalized = address.trim().replaceAll("\\s+", " ");
		if (normalized.length() < 5 || normalized.length() > 300)
			return false;
		return !normalized.matches(".*https?://.*") && normalized.matches("[\\p{L}\\p{N}\\s.,#'’/()\\-－—]+")
				&& normalized.matches(".*[\\p{L}\\p{N}].*");
	}

	/** 驗證國外郵遞區號可保存的常見英數格式；未填時由業務允許。 */
	public static boolean isValidForeignPostalCode(String postalCode) {
		return postalCode == null || postalCode.isBlank() || postalCode.matches("[A-Za-z0-9][A-Za-z0-9 -]{0,9}");
	}
}
