package tw.com.insurance.api.customer.service;

import static tw.com.insurance.api.customer.dto.CustomerDtos.CreateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerResult;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerPage;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerEditDetail;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeleteReviewPayload;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerDeletionResult;
import static tw.com.insurance.api.customer.dto.CustomerDtos.DeleteCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.UpdateCustomerRequest;
import static tw.com.insurance.api.customer.dto.CustomerDtos.CustomerUpdateReviewPayload;

public interface CustomerService {
	/** 在建立覆核案件前驗證客戶建檔資料，不寫入正式資料或覆核資料。 */
	void validateForSubmission(CreateCustomerRequest request);

	CustomerResult create(CreateCustomerRequest request, String requestId, String reviewerId);
	/** 保留既有頁碼查詢呼叫，內部轉交相同查詢能力。 */
	default CustomerPage findPage(String queryText, int page, int pageSize, String sort) {
		return findPage(queryText, page, pageSize, sort, null);
	}
	/** cursor 為 null 時使用 page；空字串代表 cursor 第一頁。 */
	CustomerPage findPage(String queryText, int page, int pageSize, String sort, String cursor);
	/** 授權查詢客戶完整資料，支援自然人及公司行號。 */
	CustomerEditDetail findDetail(String customerId, String operatorId, String requestId);
	CustomerEditDetail findEditDetail(String customerId, String operatorId, String requestId);
	CustomerUpdateReviewPayload prepareUpdate(String customerId, UpdateCustomerRequest request, String operatorId,
			String requestId);
	CustomerResult update(CustomerUpdateReviewPayload payload, String requestId, String reviewerId);
	CustomerDeleteReviewPayload prepareDelete(String customerId, DeleteCustomerRequest request, String operatorId,
			String requestId);
	CustomerDeletionResult deactivate(CustomerDeleteReviewPayload payload, String requestId, String reviewerId);
}
