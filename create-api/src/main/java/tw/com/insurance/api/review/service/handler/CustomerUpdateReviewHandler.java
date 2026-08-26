package tw.com.insurance.api.review.service.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerUpdateReviewPayload;
import tw.com.insurance.api.customer.service.CustomerService;
import tw.com.insurance.api.review.domain.ReviewOperationType;

/** 解析客戶修改前後快照，核准後才將 after 快照套用至正式客戶資料。 */
@Component
public class CustomerUpdateReviewHandler implements ReviewOperationHandler {
	private final CustomerService customerService;
	private final ObjectMapper objectMapper;

	public CustomerUpdateReviewHandler(CustomerService customerService, ObjectMapper objectMapper) {
		this.customerService = customerService;
		this.objectMapper = objectMapper;
	}

	@Override
	public ReviewOperationType operationType() {
		return ReviewOperationType.CUSTOMER_UPDATE;
	}

	@Override
	public Object execute(byte[] payload, String reviewerId, String requestId) throws Exception {
		return customerService.update(objectMapper.readValue(payload, CustomerUpdateReviewPayload.class), requestId,
				reviewerId);
	}
}
