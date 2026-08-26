package tw.com.insurance.api.newcontract.service.impl;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.newcontract.codedefinition.service.CodeDefinitionService;
import tw.com.insurance.api.newcontract.domain.NewContractApplicationStatus;
import tw.com.insurance.api.newcontract.domain.NewContractErrorCode;
import tw.com.insurance.api.newcontract.domain.PremiumDueStatus;
import tw.com.insurance.api.newcontract.domain.PremiumMatchOutcome;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.PremiumDuePreview;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.PremiumMatchResult;
import tw.com.insurance.api.newcontract.dto.NewContractDtos.RemittanceSlipRequest;
import tw.com.insurance.api.newcontract.persistence.NewContractMapper;
import tw.com.insurance.api.newcontract.service.InitialPremiumService;

@Service
public class InitialPremiumServiceImpl implements InitialPremiumService {
	private final NewContractMapper mapper;
	private final CodeDefinitionService codeDefinitionService;

	public InitialPremiumServiceImpl(NewContractMapper mapper, CodeDefinitionService codeDefinitionService) {
		this.mapper = mapper;
		this.codeDefinitionService = codeDefinitionService;
	}

	/** 查詢首期保費應收，並以領域 enum 提供唯一繁中狀態說明。 */
	@Override
	@Transactional(readOnly = true)
	public PremiumDuePreview getPremiumDue(String applicationNo) {
		Map<String, Object> row = mapper.findPremiumDue(applicationNo);
		if (row == null)
			throw new BusinessException(NewContractErrorCode.PREMIUM_DUE_NOT_FOUND);
		String dueStatus = text(row, "due_status");
		return new PremiumDuePreview(text(row, "application_no"), text(row, "premium_due_id"),
				text(row, "currency_code"), decimal(row, "calculated_premium_amount"),
				text(row, "calculation_rule_version"), dueStatus, PremiumDueStatus.fromCode(dueStatus).description());
	}

	/** 覆核核准後建立送金單與銷帳結果；多表寫入在同一交易內同成同敗。 */
	@Override
	@Transactional
	public PremiumMatchResult matchPremium(RemittanceSlipRequest request) {
		if (!codeDefinitionService.isActiveCode("initial-premium", "payment_channel_code",
				request.paymentChannelCode()))
			throw new BusinessException(NewContractErrorCode.INVALID_PAYMENT_CHANNEL);
		if (!codeDefinitionService.isActiveCode("initial-premium", "payer_role_code", request.payerRoleCode()))
			throw new BusinessException(NewContractErrorCode.INVALID_PAYER_ROLE);
		PremiumDuePreview due = getPremiumDue(request.applicationNo());
		BigDecimal difference = request.receivedAmount().subtract(due.calculatedPremiumAmount());
		PremiumMatchOutcome outcome = PremiumMatchOutcome.evaluate(due.currencyCode(), request.currencyCode(),
				difference);
		String slipId = UUID.randomUUID().toString();
		String matchId = UUID.randomUUID().toString();
		try {
			mapper.insertRemittance(slipId, request.paymentReceiptNo(), request.applicationNo(),
					request.paymentChannelCode(), request.collectionReference(), request.currencyCode(),
					request.receivedAmount(), outcome.matched() ? "MATCHED" : "RECEIVED", request.receivedAt(),
					request.payerRoleCode());
			mapper.insertPremiumMatch(matchId, due.premiumDueId(), slipId, due.calculatedPremiumAmount(),
					request.receivedAmount(), difference, request.currencyCode(), outcome.code(), outcome.reasonCode());
		} catch (DuplicateKeyException exception) {
			throw new BusinessException(NewContractErrorCode.PAYMENT_ALREADY_MATCHED);
		}
		if (outcome.matched())
			mapper.updateDueStatus(due.premiumDueId(), PremiumDueStatus.MATCHED.code());
		mapper.updateApplicationMatch(request.applicationNo(), outcome.code(),
				NewContractApplicationStatus.WAITING_POLICY_ISSUANCE.newContractStageCode());
		return new PremiumMatchResult(matchId, outcome.code(), outcome.description(), due.calculatedPremiumAmount(),
				request.receivedAmount(), difference, outcome.matched());
	}

	/** 讀取 MyBatis 查詢列的文字欄位。 */
	private static String text(Map<String, Object> row, String key) {
		Object value = row.get(key);
		return value == null ? null : value.toString();
	}

	/** 讀取 MyBatis 查詢列的金額欄位並保留既有精度。 */
	private static BigDecimal decimal(Map<String, Object> row, String key) {
		Object value = row.get(key);
		return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
	}
}
