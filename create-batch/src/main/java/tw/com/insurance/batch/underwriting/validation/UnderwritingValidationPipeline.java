package tw.com.insurance.batch.underwriting.validation;

import java.util.List;
import org.springframework.stereotype.Component;
import tw.com.insurance.batch.underwriting.domain.ValidationIssue;

/** 依 Spring 注入順序執行全部核保規則並完整彙總問題，不在規則內異動案件。 */
@Component
public class UnderwritingValidationPipeline {
	private final List<UnderwritingValidationRule> rules;

	public UnderwritingValidationPipeline(List<UnderwritingValidationRule> rules) {
		this.rules = List.copyOf(rules);
	}

	/** 執行全部規則並依規則順序保留問題，供批次 use case 決定承保或照會。 */
	public List<ValidationIssue> validate(UnderwritingValidationContext context) {
		return rules.stream().flatMap(rule -> rule.validate(context).stream()).toList();
	}
}
