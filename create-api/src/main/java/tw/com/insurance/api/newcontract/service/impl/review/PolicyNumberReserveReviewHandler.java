package tw.com.insurance.api.newcontract.service.impl.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.newcontract.service.NewContractService;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 執行固定保單號碼保留覆核核准後的正式 use case。 */
@Component
public class PolicyNumberReserveReviewHandler implements ReviewOperationHandler {
	private final NewContractService newContractService;
	private final ObjectMapper objectMapper;

	public PolicyNumberReserveReviewHandler(NewContractService newContractService, ObjectMapper objectMapper) {
		this.newContractService = newContractService;
		this.objectMapper = objectMapper;
	}

	@Override
	public ReviewOperationType operationType() {
		return ReviewOperationType.POLICY_NUMBER_RESERVE;
	}

	@Override
	public Object execute(byte[] payload, String reviewerId, String requestId) throws Exception {
		return newContractService.reservePolicyNumber(objectMapper.readTree(payload).path("applicationNo").asText());
	}
}
