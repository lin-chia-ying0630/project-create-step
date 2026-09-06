package tw.com.insurance.api.customer.service.impl.review;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import tw.com.insurance.api.customer.dto.CustomerDtos.CustomerUpdateReviewPayload;
import tw.com.insurance.api.customer.service.CustomerService;
import tw.com.insurance.api.review.application.ReviewOperationHandler;
import tw.com.insurance.api.review.application.ReviewOperationType;

/** 解析客戶修改前後快照，核准後才將 after 快照套用至正式客戶資料。 */
@Component
public class CustomerUpdateReviewHandler implements ReviewOperationHandler {
	private final CustomerService customerService;
	private final ObjectMapper objectMapper;
	private final CustomerReviewFieldValueLabels fieldValueLabels;

	public CustomerUpdateReviewHandler(CustomerService customerService, ObjectMapper objectMapper,
			CustomerReviewFieldValueLabels fieldValueLabels) {
		this.customerService = customerService;
		this.objectMapper = objectMapper;
		this.fieldValueLabels = fieldValueLabels;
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

	@Override
	public java.util.Map<String, java.util.Map<String, String>> fieldValueLabels(byte[] payload) throws Exception {
		return fieldValueLabels.resolve(payload);
	}
}
