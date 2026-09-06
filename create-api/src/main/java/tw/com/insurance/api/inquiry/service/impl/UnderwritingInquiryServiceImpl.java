package tw.com.insurance.api.inquiry.service.impl;

import static tw.com.insurance.api.inquiry.dto.UnderwritingInquiryDtos.InquiryDetail;
import static tw.com.insurance.api.inquiry.dto.UnderwritingInquiryDtos.InquiryItem;
import static tw.com.insurance.api.inquiry.dto.UnderwritingInquiryDtos.InquiryPdfDocument;
import static tw.com.insurance.api.inquiry.dto.UnderwritingInquiryDtos.InquiryPage;
import static tw.com.insurance.api.inquiry.dto.UnderwritingInquiryDtos.InquirySummary;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.sql.Date;
import java.math.BigDecimal;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import tw.com.insurance.api.codedefinition.application.CodeDefinitionCatalog;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.common.util.PageSortRequest;
import tw.com.insurance.api.inquiry.persistence.UnderwritingInquiryMapper;
import tw.com.insurance.api.inquiry.service.UnderwritingInquiryService;
import tw.com.insurance.api.inquiry.domain.UnderwritingInquiryErrorCode;
import tw.com.insurance.api.inquiry.util.UnderwritingInquiryPdfGenerator;
import tw.com.insurance.api.newcontract.application.NewContractStageCatalog;

@Service
public class UnderwritingInquiryServiceImpl implements UnderwritingInquiryService {
	private final UnderwritingInquiryMapper mapper;
	private final NewContractStageCatalog stageCatalog;
	private final CodeDefinitionCatalog codeDefinitionCatalog;

	/** 建立核保照會查詢服務，階段說明只透過新契約 application contract 取得。 */
	public UnderwritingInquiryServiceImpl(UnderwritingInquiryMapper mapper, NewContractStageCatalog stageCatalog,
			CodeDefinitionCatalog codeDefinitionCatalog) {
		this.mapper = mapper;
		this.stageCatalog = stageCatalog;
		this.codeDefinitionCatalog = codeDefinitionCatalog;
	}
	public InquiryDetail find(String query) {
		Map<String, Object> row = mapper.findInquiry(query);
		if (row == null)
			throw new BusinessException(UnderwritingInquiryErrorCode.NOT_FOUND);
		String inquiryNo = text(row, "inquiry_no"), uwStatus = text(row, "underwriting_status"),
				inquiryStatus = text(row, "inquiry_status");
		var applicationStatus = stageCatalog.findByCode(text(row, "application_status"));
		var underwritingStatus = stageCatalog.findByCode(uwStatus);
		Map<String, String> inquiryDescriptions = codeDefinitionCatalog.findActiveDescriptions("underwriting",
				"inquiry_stage_code");
		Map<String, String> decisionDescriptions = codeDefinitionCatalog.findActiveDescriptions("underwriting",
				"underwriting_decision_code");
		String policyNo = nullableText(row, "policy_no");
		if (policyNo == null || policyNo.isBlank())
			throw new BusinessException(UnderwritingInquiryErrorCode.POLICY_NUMBER_NOT_RESERVED);
		List<InquiryItem> items = mapper
				.findItems(inquiryNo).stream().map(i -> new InquiryItem(text(i, "rule_code"), text(i, "rule_name"),
						text(i, "item_message"), nullableText(i, "response_text"), dateTime(i.get("responded_at"))))
				.toList();
		return new InquiryDetail(inquiryNo, text(row, "application_no"), policyNo, text(row, "underwriting_case_no"),
				number(row, "application_revision"), maskReference(text(row, "applicant_customer_id")),
				maskName(text(row, "applicant_name")), maskReference(text(row, "insured_customer_id")),
				maskName(text(row, "insured_name")), text(row, "product_code"), date(row.get("application_date")),
				date(row.get("requested_effective_date")), text(row, "currency_code"),
				decimal(row, "sum_assured_amount"), decimal(row, "premium_amount"), applicationStatus.stageCode(),
				applicationStatus.stageNameEn(), applicationStatus.stageDescriptionZhTw(),
				applicationStatus.contractStatusCode(), applicationStatus.contractStatusDescription(), uwStatus,
				underwritingStatus.stageDescriptionZhTw(), nullableText(row, "underwriting_decision_code"),
				decisionDescription(nullableText(row, "underwriting_decision_code"), decisionDescriptions),
				inquiryStatus, descriptionOf(inquiryStatus, inquiryDescriptions), dateTime(row.get("issued_at")),
				dateTime(row.get("resolved_at")), items);
	}
	public InquiryPdfDocument createPdf(String query) {
		InquiryDetail detail = find(query);
		byte[] content = UnderwritingInquiryPdfGenerator.generate(detail);
		return new InquiryPdfDocument(detail.inquiryNo(), "核保照會單-" + detail.inquiryNo() + ".pdf", "application/pdf",
				Base64.getEncoder().encodeToString(content));
	}

	/** 初次進入即以十筆分頁列出照會單摘要，明細及 PDF 維持點選後載入。 */
	@Override
	public InquiryPage findPage(int page, int pageSize, String sort) {
		PageSortRequest query = PageSortRequest.of(page, pageSize, sort,
				Set.of("inquiryNo", "applicationNo", "policyNo"), "inquiryNo");
		long totalItems = mapper.countInquiries();
		if (totalItems == 0)
			return new InquiryPage(List.of(), 0, query.page(), query.pageSize(), 0);
		Map<String, String> inquiryDescriptions = codeDefinitionCatalog.findActiveDescriptions("underwriting",
				"inquiry_stage_code");
		List<InquirySummary> items = mapper
				.findInquiryPage(query.offset(), query.pageSize(), query.sortField(), query.sortDirection()).stream()
				.map(row -> new InquirySummary(text(row, "inquiry_no"), text(row, "application_no"),
						nullableText(row, "policy_no"), text(row, "inquiry_status"),
						descriptionOf(text(row, "inquiry_status"), inquiryDescriptions), dateTime(row.get("issued_at")),
						text(row, "created_by"), dateTime(row.get("created_at")), text(row, "updated_by"),
						dateTime(row.get("updated_at")), nullableText(row, "reviewer_id"),
						dateTime(row.get("reviewed_at"))))
				.toList();
		return new InquiryPage(items, totalItems, query.page(), query.pageSize(), query.totalPages(totalItems));
	}
	/** 核保決定尚未形成時維持既有業務提示；已有代碼時只採資料庫繁中說明。 */
	private static String decisionDescription(String code, Map<String, String> descriptions) {
		if (code == null)
			return "待補件後重新核保";
		return descriptionOf(code, descriptions);
	}

	/** 找不到動態代碼時保留原始值，避免查詢既有資料時製造不存在的中文定義。 */
	private static String descriptionOf(String code, Map<String, String> descriptions) {
		return descriptions.getOrDefault(code, code);
	}
	private static String text(Map<String, Object> row, String key) {
		return String.valueOf(row.get(key));
	}
	private static String nullableText(Map<String, Object> row, String key) {
		Object value = row.get(key);
		return value == null ? null : String.valueOf(value);
	}
	private static long number(Map<String, Object> row, String key) {
		return ((Number) row.get(key)).longValue();
	}
	private static LocalDateTime dateTime(Object value) {
		return value == null ? null : value instanceof Timestamp t ? t.toLocalDateTime() : (LocalDateTime) value;
	}
	private static LocalDate date(Object value) {
		return value instanceof Date d ? d.toLocalDate() : (LocalDate) value;
	}
	private static BigDecimal decimal(Map<String, Object> row, String key) {
		return (BigDecimal) row.get(key);
	}
	private static String maskReference(String value) {
		if (value == null || value.length() < 9)
			return "****";
		return value.substring(0, 4) + "****" + value.substring(value.length() - 4);
	}
	private static String maskName(String value) {
		if (value == null || value.isBlank())
			return "***";
		if (value.length() == 1)
			return "*";
		if (value.length() == 2)
			return value.substring(0, 1) + "*";
		return value.substring(0, 1) + "*".repeat(Math.min(4, value.length() - 2))
				+ value.substring(value.length() - 1);
	}
}
