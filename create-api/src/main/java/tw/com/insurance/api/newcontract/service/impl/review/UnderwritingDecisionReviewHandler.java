package tw.com.insurance.api.newcontract.service.impl.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.UnderwritingDecisionRequest;
import tw.com.insurance.api.newcontract.service.NewContractService;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 執行核保決定覆核核准後的正式 use case。 */
@Component
public class UnderwritingDecisionReviewHandler implements ReviewOperationHandler {
	private final NewContractService newContractService;
	private final ObjectMapper objectMapper;

	public UnderwritingDecisionReviewHandler(NewContractService newContractService, ObjectMapper objectMapper) {
		this.newContractService = newContractService;
		this.objectMapper = objectMapper;
	}

	@Override
	public ReviewOperationType operationType() {
		return ReviewOperationType.UNDERWRITING_DECISION;
	}

	@Override
	public Object execute(byte[] payload, String reviewerId, String requestId) throws Exception {
		return newContractService.decideUnderwriting(objectMapper.readValue(payload, UnderwritingDecisionRequest.class),
				reviewerId);
	}
}
