package tw.com.insurance.api.customer.domain;

/** 客戶通訊地址的地區類型。 */
public enum AddressRegion {
	TAIWAN, FOREIGN;

	/** 將 API 代碼轉為地址地區；舊覆核資料未帶值時沿用臺灣地址。 */
	public static AddressRegion fromCode(String code) {
		if (code == null || code.isBlank())
			return TAIWAN;
		for (AddressRegion region : values())
			if (region.name().equals(code))
				return region;
		throw new IllegalArgumentException("未知的地址地區");
	}
}
