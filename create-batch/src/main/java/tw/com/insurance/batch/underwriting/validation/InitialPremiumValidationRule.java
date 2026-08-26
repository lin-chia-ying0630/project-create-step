package tw.com.insurance.batch.underwriting.validation;

import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tw.com.insurance.batch.underwriting.domain.ValidationIssue;

/** 驗證首期保險費已完成銷帳。 */
@Component
@Order(30)
public class InitialPremiumValidationRule implements UnderwritingValidationRule {
	@Override
	public List<ValidationIssue> validate(UnderwritingValidationContext context) {
		return "MATCHED".equals(context.initialPremiumMatchStatus()) ? List.of()
				: List.of(new ValidationIssue("INITIAL_PREMIUM_NOT_MATCHED", "首期保險費尚未完成銷帳"));
	}
}
