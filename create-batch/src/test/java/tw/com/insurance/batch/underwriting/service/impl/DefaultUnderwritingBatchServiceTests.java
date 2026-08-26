package tw.com.insurance.batch.underwriting.service.impl;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import tw.com.insurance.batch.underwriting.persistence.UnderwritingBatchMapper;
import tw.com.insurance.batch.underwriting.validation.ApplicationReadyValidationRule;
import tw.com.insurance.batch.underwriting.validation.BasicPolicyValidator;
import tw.com.insurance.batch.underwriting.validation.InitialPremiumValidationRule;
import tw.com.insurance.batch.underwriting.validation.PolicyNumberValidationRule;
import tw.com.insurance.batch.underwriting.validation.UnderwritingValidationPipeline;

class DefaultUnderwritingBatchServiceTests {
	@Test
	void execute_givenExecutionDate_claimsOnlyThatDateAndCompletesEmptyExecution() {
		UnderwritingBatchMapper mapper = mock(UnderwritingBatchMapper.class);
		LocalDate executionDate = LocalDate.of(2026, 8, 10);
		when(mapper.findClaimedCandidates(anyString())).thenReturn(List.of());

		new DefaultUnderwritingBatchService(mapper, validationPipeline()).execute(executionDate, "SCHEDULED");

		verify(mapper).claimPendingRequests(anyString(), org.mockito.ArgumentMatchers.eq(executionDate));
		verify(mapper).completeExecution(anyString(), org.mockito.ArgumentMatchers.eq(0),
				org.mockito.ArgumentMatchers.eq(0), org.mockito.ArgumentMatchers.eq(0),
				org.mockito.ArgumentMatchers.eq(0), org.mockito.ArgumentMatchers.eq("S"));
	}

	@Test
	void execute_givenMatchedSubmittedPolicy_marksUnderwritingApproved() {
		UnderwritingBatchMapper mapper = mock(UnderwritingBatchMapper.class);
		Map<String, Object> candidate = new java.util.HashMap<>();
		candidate.put("batch_request_id", "TEST-BATCH-REQUEST-001");
		candidate.put("application_no", "TEST-APPLICATION-001");
		candidate.put("applicant_customer_id", "TEST-CUSTOMER-001");
		candidate.put("insured_customer_id", "TEST-CUSTOMER-002");
		candidate.put("product_code", "TEST-LIFE");
		candidate.put("product_version", "1.0");
		candidate.put("currency_code", "TWD");
		candidate.put("sum_assured_amount", new BigDecimal("1000000.0000"));
		candidate.put("premium_amount", new BigDecimal("12000.0000"));
		candidate.put("application_date", LocalDate.of(2026, 8, 9));
		candidate.put("requested_effective_date", LocalDate.of(2026, 8, 10));
		candidate.put("application_status", "PW");
		candidate.put("initial_premium_match_status", "MATCHED");
		candidate.put("policy_no", "TEST-POLICY-001");
		when(mapper.findClaimedCandidates(anyString())).thenReturn(List.of(candidate));

		new DefaultUnderwritingBatchService(mapper, validationPipeline()).execute(LocalDate.of(2026, 8, 10),
				"SCHEDULED");

		verify(mapper).insertPolicyContract(anyString(), org.mockito.ArgumentMatchers.eq("TEST-APPLICATION-001"),
				anyString(), org.mockito.ArgumentMatchers.eq("TEST-POLICY-001"));
		verify(mapper).completeRequest("TEST-BATCH-REQUEST-001", "S", "SA");
		verify(mapper).updateApplicationValidation(org.mockito.ArgumentMatchers.eq("TEST-APPLICATION-001"),
				org.mockito.ArgumentMatchers.eq("PASS"), anyString(), org.mockito.ArgumentMatchers.eq("PS"));
		verify(mapper).completeExecution(anyString(), org.mockito.ArgumentMatchers.eq(1),
				org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.eq(0),
				org.mockito.ArgumentMatchers.eq(0), org.mockito.ArgumentMatchers.eq("S"));
	}

	/** 以正式規則順序組合 Service 測試使用的核保檢核 Pipeline。 */
	private UnderwritingValidationPipeline validationPipeline() {
		return new UnderwritingValidationPipeline(List.of(new BasicPolicyValidator(),
				new ApplicationReadyValidationRule(), new InitialPremiumValidationRule(),
				new PolicyNumberValidationRule()));
	}
}
