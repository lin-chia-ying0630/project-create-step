package tw.com.insurance.api.review.service.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeleteReviewPayload;
import tw.com.insurance.api.customer.service.CustomerService;
import tw.com.insurance.api.review.domain.ReviewOperationType;

/** 解析客戶刪除快照，覆核核准後才將正式客戶邏輯停用。 */
@Component
public class CustomerDeleteReviewHandler implements ReviewOperationHandler {
	private final CustomerService customerService;
	private final ObjectMapper objectMapper;

	public CustomerDeleteReviewHandler(CustomerService customerService, ObjectMapper objectMapper) {
		this.customerService = customerService;
		this.objectMapper = objectMapper;
	}

	@Override
	public ReviewOperationType operationType() {
		return ReviewOperationType.CUSTOMER_DELETE;
	}

	@Override
	public Object execute(byte[] payload, String reviewerId, String requestId) throws Exception {
		return customerService.deactivate(objectMapper.readValue(payload, CustomerDeleteReviewPayload.class), requestId,
				reviewerId);
	}
}
