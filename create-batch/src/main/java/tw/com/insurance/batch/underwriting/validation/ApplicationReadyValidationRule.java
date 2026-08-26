package tw.com.insurance.batch.underwriting.validation;

import java.util.List;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import tw.com.insurance.batch.underwriting.domain.ValidationIssue;

/** 驗證要保案件已進入待發單階段。 */
@Component
@Order(20)
public class ApplicationReadyValidationRule implements UnderwritingValidationRule {
	@Override
	public List<ValidationIssue> validate(UnderwritingValidationContext context) {
		return "PW".equals(context.applicationStatus()) ? List.of()
				: List.of(new ValidationIssue("APPLICATION_NOT_READY_FOR_ISSUANCE", "要保案件不是待發單狀態"));
	}
}
