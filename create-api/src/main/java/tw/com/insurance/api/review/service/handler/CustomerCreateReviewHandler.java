package tw.com.insurance.api.review.service.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerCreateReviewPayload;
import tw.com.insurance.api.customer.service.CustomerService;
import tw.com.insurance.api.review.domain.ReviewOperationType;

/** 執行客戶建立覆核核准後的正式建立 use case。 */
@Component
public class CustomerCreateReviewHandler implements ReviewOperationHandler {
	private final CustomerService customerService;
	private final ObjectMapper objectMapper;

	public CustomerCreateReviewHandler(CustomerService customerService, ObjectMapper objectMapper) {
		this.customerService = customerService;
		this.objectMapper = objectMapper;
	}

	@Override
	public ReviewOperationType operationType() {
		return ReviewOperationType.CUSTOMER_CREATE;
	}

	@Override
	public Object execute(byte[] payload, String reviewerId, String requestId) throws Exception {
		CustomerCreateReviewPayload snapshot = objectMapper.readValue(payload, CustomerCreateReviewPayload.class);
		return customerService.create(snapshot.after(), requestId, reviewerId);
	}
}
