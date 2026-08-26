package tw.com.insurance.api.newcontract.service;

import tw.com.insurance.api.newcontract.dto.NewContractDtos.PremiumDuePreview;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.PremiumMatchResult;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.RemittanceSlipRequest;

/** 首期保費應收查詢與覆核核准後銷帳的應用服務。 */
public interface InitialPremiumService {
	/** 查詢要保案件目前的首期保費應收。 */
	PremiumDuePreview getPremiumDue(String applicationNo);

	/** 驗證收款代碼並於同一交易保存送金單、比對結果及案件階段。 */
	PremiumMatchResult matchPremium(RemittanceSlipRequest request);
}
