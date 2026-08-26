package tw.com.insurance.batch.underwriting.validation;

import java.util.List;
import tw.com.insurance.batch.underwriting.domain.ValidationIssue;

/** 定義單一、無資料庫 I/O 的新契約批次核保檢核規則。 */
public interface UnderwritingValidationRule {
	/** 依不可變候選快照回傳零到多筆核保問題。 */
	List<ValidationIssue> validate(UnderwritingValidationContext context);
}
