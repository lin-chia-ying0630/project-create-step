package tw.com.insurance.api.newcontract.domain;

import java.math.BigDecimal;
import java.util.Arrays;

/** 首期保費應收與實收比對的封閉結果，集中代碼、原因與繁中說明。 */
public enum PremiumMatchOutcome {
	MATCHED("MATCHED", "已銷帳", null, true), UNDERPAID("UNDERPAID", "短收", "AMOUNT_UNDERPAID", false), OVERPAID("OVERPAID",
			"溢收", "AMOUNT_OVERPAID", false), CURRENCY_MISMATCH("CURRENCY_MISMATCH", "幣別不符", "CURRENCY_MISMATCH", false);

	private final String code;
	private final String description;
	private final String reasonCode;
	private final boolean matched;

	PremiumMatchOutcome(String code, String description, String reasonCode, boolean matched) {
		this.code = code;
		this.description = description;
		this.reasonCode = reasonCode;
		this.matched = matched;
	}

	public String code() {
		return code;
	}

	public String description() {
		return description;
	}

	public String reasonCode() {
		return reasonCode;
	}

	public boolean matched() {
		return matched;
	}

	/** 先判斷幣別，再依實收減應收差額決定銷帳結果。 */
	public static PremiumMatchOutcome evaluate(String dueCurrencyCode, String receivedCurrencyCode,
			BigDecimal differenceAmount) {
		if (!dueCurrencyCode.equals(receivedCurrencyCode))
			return CURRENCY_MISMATCH;
		if (differenceAmount.signum() < 0)
			return UNDERPAID;
		if (differenceAmount.signum() > 0)
			return OVERPAID;
		return MATCHED;
	}

	/** 將既有結果代碼轉為唯一領域定義。 */
	public static PremiumMatchOutcome fromCode(String code) {
		return Arrays.stream(values()).filter(outcome -> outcome.code.equals(code)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("未知的首期保費銷帳結果：" + code));
	}
}
