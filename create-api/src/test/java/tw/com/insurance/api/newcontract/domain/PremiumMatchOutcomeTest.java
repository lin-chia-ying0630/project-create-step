package tw.com.insurance.api.newcontract.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PremiumMatchOutcomeTest {
	/** 幣別不同時即使金額相同也不可銷帳。 */
	@Test
	void shouldPrioritizeCurrencyMismatch() {
		assertThat(PremiumMatchOutcome.evaluate("TWD", "USD", BigDecimal.ZERO))
				.isEqualTo(PremiumMatchOutcome.CURRENCY_MISMATCH);
	}

	/** 同幣別時依實收減應收差額區分短收、溢收與完全相符。 */
	@Test
	void shouldEvaluateAmountDifference() {
		assertThat(PremiumMatchOutcome.evaluate("TWD", "TWD", new BigDecimal("-1")))
				.isEqualTo(PremiumMatchOutcome.UNDERPAID);
		assertThat(PremiumMatchOutcome.evaluate("TWD", "TWD", new BigDecimal("1")))
				.isEqualTo(PremiumMatchOutcome.OVERPAID);
		assertThat(PremiumMatchOutcome.evaluate("TWD", "TWD", BigDecimal.ZERO)).isEqualTo(PremiumMatchOutcome.MATCHED);
	}

	/** 固定結果的代碼、繁中說明與原因必須由同一個 enum 提供。 */
	@Test
	void shouldExposeCanonicalMetadata() {
		assertThat(PremiumMatchOutcome.fromCode("MATCHED").description()).isEqualTo("已銷帳");
		assertThat(PremiumMatchOutcome.fromCode("UNDERPAID").reasonCode()).isEqualTo("AMOUNT_UNDERPAID");
	}
}
