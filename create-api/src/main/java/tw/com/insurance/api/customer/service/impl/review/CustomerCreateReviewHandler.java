package tw.com.insurance.api.customer.service.impl.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerCreateReviewPayload;
import tw.com.insurance.api.customer.service.CustomerService;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 執行客戶建立覆核核准後的正式建立 use case。 */
@Component
public class CustomerCreateReviewHandler implements ReviewOperationHandler {
	private final CustomerService customerService;
	private final ObjectMapper objectMapper;
	private final CustomerReviewFieldValueLabels fieldValueLabels;

	public CustomerCreateReviewHandler(CustomerService customerService, ObjectMapper objectMapper,
			CustomerReviewFieldValueLabels fieldValueLabels) {
		this.customerService = customerService;
		this.objectMapper = objectMapper;
		this.fieldValueLabels = fieldValueLabels;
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

	@Override
	public java.util.Map<String, java.util.Map<String, String>> fieldValueLabels(byte[] payload) throws Exception {
		return fieldValueLabels.resolve(payload);
	}
}
