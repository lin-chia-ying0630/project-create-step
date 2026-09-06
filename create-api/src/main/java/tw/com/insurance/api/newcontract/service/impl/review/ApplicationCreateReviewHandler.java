package tw.com.insurance.api.newcontract.service.impl.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.CreateApplicationRequest;
import tw.com.insurance.api.newcontract.service.NewContractService;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 執行保單登打覆核核准後的正式建立 use case。 */
@Component
public class ApplicationCreateReviewHandler implements ReviewOperationHandler {
	private final NewContractService newContractService;
	private final ObjectMapper objectMapper;

	public ApplicationCreateReviewHandler(NewContractService newContractService, ObjectMapper objectMapper) {
		this.newContractService = newContractService;
		this.objectMapper = objectMapper;
	}

	@Override
	public ReviewOperationType operationType() {
		return ReviewOperationType.APPLICATION_CREATE;
	}

	@Override
	public Object execute(byte[] payload, String reviewerId, String requestId) throws Exception {
		return newContractService.createApplication(objectMapper.readValue(payload, CreateApplicationRequest.class));
	}
}
