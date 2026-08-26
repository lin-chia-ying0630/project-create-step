package tw.com.insurance.batch.underwriting.validation;

import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tw.com.insurance.batch.underwriting.domain.ValidationIssue;

/** 驗證案件已取得固定保單號碼。 */
@Component
@Order(40)
public class PolicyNumberValidationRule implements UnderwritingValidationRule {
	@Override
	public List<ValidationIssue> validate(UnderwritingValidationContext context) {
		return context.policyNo() != null ? List.of()
				: List.of(new ValidationIssue("POLICY_NUMBER_MISSING", "案件未取得固定保單號碼"));
	}
}
