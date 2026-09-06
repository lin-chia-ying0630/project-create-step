package tw.com.insurance.api.customer.service.impl.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeleteReviewPayload;
import tw.com.insurance.api.customer.service.CustomerService;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 解析客戶刪除快照，覆核核准後才將正式客戶邏輯停用。 */
@Component
public class CustomerDeleteReviewHandler implements ReviewOperationHandler {
	private final CustomerService customerService;
	private final ObjectMapper objectMapper;
	private final CustomerReviewFieldValueLabels fieldValueLabels;

	public CustomerDeleteReviewHandler(CustomerService customerService, ObjectMapper objectMapper,
			CustomerReviewFieldValueLabels fieldValueLabels) {
		this.customerService = customerService;
		this.objectMapper = objectMapper;
		this.fieldValueLabels = fieldValueLabels;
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

	@Override
	public java.util.Map<String, java.util.Map<String, String>> fieldValueLabels(byte[] payload) throws Exception {
		return fieldValueLabels.resolve(payload);
	}
}
