package tw.com.insurance.batch.underwriting.validation;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import tw.com.insurance.batch.underwriting.domain.ApplicationCandidate;
import tw.com.insurance.batch.underwriting.domain.ValidationIssue;

/** 驗證批次核保 Pipeline 依序執行規則並完整彙總問題。 */
class UnderwritingValidationPipelineTests {
	private final UnderwritingValidationPipeline pipeline = new UnderwritingValidationPipeline(List.of(
			new BasicPolicyValidator(), new ApplicationReadyValidationRule(), new InitialPremiumValidationRule(),
			new PolicyNumberValidationRule()));

	@Test
	void 應依規則順序彙總所有核保問題() {
		var candidate = new ApplicationCandidate("APP-TEST-003", "CUSTOMER-A", "CUSTOMER-B", "LIFE", "1", "TWD",
				BigDecimal.ZERO, new BigDecimal("-1"), LocalDate.of(2026, 8, 8), LocalDate.of(2026, 8, 7));
		var context = new UnderwritingValidationContext(candidate, "AP", "NOT_RECEIVED", null);

		assertThat(pipeline.validate(context)).extracting(ValidationIssue::ruleCode).containsExactly(
				"BASIC_AMOUNT_RANGE", "BASIC_DATE_ORDER", "APPLICATION_NOT_READY_FOR_ISSUANCE",
				"INITIAL_PREMIUM_NOT_MATCHED", "POLICY_NUMBER_MISSING");
	}

	@Test
	void 全部規則通過時不產生核保問題() {
		var candidate = new ApplicationCandidate("APP-TEST-004", "CUSTOMER-A", "CUSTOMER-B", "LIFE", "1", "TWD",
				new BigDecimal("1000000"), new BigDecimal("12000"), LocalDate.of(2026, 8, 8),
				LocalDate.of(2026, 8, 9));
		var context = new UnderwritingValidationContext(candidate, "PW", "MATCHED", "P000000001");

		assertThat(pipeline.validate(context)).isEmpty();
	}
}
