package tw.com.insurance.api.newcontract.service.impl.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.UnderwritingBatchRequest;
import tw.com.insurance.api.newcontract.service.NewContractService;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 執行新契約批次排程覆核核准後的正式 use case。 */
@Component
public class UnderwritingBatchEnqueueReviewHandler implements ReviewOperationHandler {
	private final NewContractService newContractService;
	private final ObjectMapper objectMapper;

	public UnderwritingBatchEnqueueReviewHandler(NewContractService newContractService, ObjectMapper objectMapper) {
		this.newContractService = newContractService;
		this.objectMapper = objectMapper;
	}

	@Override
	public ReviewOperationType operationType() {
		return ReviewOperationType.UNDERWRITING_BATCH_ENQUEUE;
	}

	@Override
	public Object execute(byte[] payload, String reviewerId, String requestId) throws Exception {
		return newContractService.enqueue(objectMapper.readValue(payload, UnderwritingBatchRequest.class));
	}
}
