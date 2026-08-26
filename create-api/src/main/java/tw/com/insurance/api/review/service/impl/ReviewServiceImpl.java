package tw.com.insurance.api.review.service.impl;

import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewDecisionRequest;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewDetail;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewPageResult;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewOperationOption;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewSubmissionResult;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewSummary;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.common.util.CursorPageRequest;
import tw.com.insurance.api.common.util.PageSortRequest;
import tw.com.insurance.api.newcontract.codedefinition.dto.CodeDefinitionDto;
import tw.com.insurance.api.newcontract.codedefinition.service.CodeDefinitionService;
import tw.com.insurance.api.review.service.handler.ReviewOperationHandlerRegistry;
import tw.com.insurance.api.review.domain.ReviewErrorCode;
import tw.com.insurance.api.review.domain.ReviewDecisionPolicy;
import tw.com.insurance.api.review.domain.ReviewOperationType;
import tw.com.insurance.api.review.domain.ReviewStatus;
import tw.com.insurance.api.review.persistence.ReviewMapper;
import tw.com.insurance.api.review.service.ReviewService;
import tw.com.insurance.api.metadata.domain.SqlFieldName;

/** 以單一交易協調待審鎖、覆核決行、正式異動與成功稽核。 */
@Service
public class ReviewServiceImpl implements ReviewService {
	private static final ReviewOperationOption ALL_OPERATIONS = new ReviewOperationOption("", "全部覆核");
	private final ReviewMapper mapper;
	private final ReviewOperationHandlerRegistry operationHandlers;
	private final ObjectMapper objectMapper;
	private final CodeDefinitionService codeDefinitionService;
	private final byte[] encryptionKey;

	public ReviewServiceImpl(ReviewMapper mapper, ReviewOperationHandlerRegistry operationHandlers,
			ObjectMapper objectMapper, CodeDefinitionService codeDefinitionService,
			@Value("${app.pii-encryption-key}") String keyText) {
		this.mapper = mapper;
		this.operationHandlers = operationHandlers;
		this.objectMapper = objectMapper;
		this.codeDefinitionService = codeDefinitionService;
		this.encryptionKey = sha256(keyText);
	}

	/** 建立加密覆核案件與唯一待審鎖，不直接異動正式業務資料。 */
	@Override
	@Transactional
	public ReviewSubmissionResult submit(ReviewOperationType operationType, String businessKey, Object payload,
			String makerId) {
		String reviewId = UUID.randomUUID().toString();
		try {
			mapper.insertPendingLock(operationType.functionCode(), businessKey, reviewId);
			mapper.insertCase(reviewId, operationType.name(), operationType.functionCode(), businessKey,
					encrypt(writeBytes(payload)), makerId);
			mapper.insertAudit(UUID.randomUUID().toString(), reviewId, "SUBMIT", makerId, reviewId, "SUCCESS");
		} catch (DuplicateKeyException exception) {
			throw new BusinessException(ReviewErrorCode.DUPLICATE_PENDING);
		}
		return new ReviewSubmissionResult(reviewId, operationType.name(), operationType.description(), businessKey,
				ReviewStatus.PENDING.code(), LocalDateTime.now());
	}

	/** 依覆核狀態分頁查詢待辦，排序固定為最早送審優先。 */
	@Override
	@Transactional(readOnly = true)
	public ReviewPageResult findPage(String status, int page, int pageSize, String sort, String query,
			String operationType, String cursor) {
		String statusCode;
		try {
			statusCode = ReviewStatus.fromCode(status).code();
		} catch (IllegalArgumentException exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_STATUS);
		}
		PageSortRequest pageQuery = PageSortRequest.of(page, pageSize, sort,
				Set.of("reviewId", "operationType", "businessKey"), "reviewId");
		String exactQuery = query == null || query.isBlank() ? null : query.trim();
		String operationTypeCode = normalizeOperationType(operationType);
		if (cursor != null)
			return findCursorPage(statusCode, pageSize, sort, exactQuery, operationTypeCode, cursor);
		long total = mapper.countByStatus(statusCode, exactQuery, operationTypeCode);
		if (total == 0) {
			return new ReviewPageResult(List.of(), 0, pageQuery.page(), pageQuery.pageSize(), 0, null, false);
		}
		List<ReviewSummary> items = mapper
				.findPage(statusCode, pageQuery.offset(), pageQuery.pageSize(), pageQuery.sortField(),
						pageQuery.sortDirection(), exactQuery, operationTypeCode)
				.stream().map(this::toSummary).toList();
		int totalPages = pageQuery.totalPages(total);
		return new ReviewPageResult(items, total, pageQuery.page(), pageQuery.pageSize(), totalPages, null,
				pageQuery.page() < totalPages);
	}

	/** 以 review_id keyset 查詢 cursor 頁，cursor 同時綁定狀態、查詢值及功能分類。 */
	private ReviewPageResult findCursorPage(String status, int pageSize, String sort, String query,
			String operationType, String cursor) {
		String filterMaterial = cursorFilter(status, query, operationType);
		CursorPageRequest cursorQuery = CursorPageRequest.of(cursor, pageSize, sort, "reviewId", filterMaterial);
		long total = mapper.countByStatus(status, query, operationType);
		if (total == 0)
			return new ReviewPageResult(List.of(), 0, cursorQuery.page(), cursorQuery.pageSize(), 0, null, false);
		List<Map<String, Object>> rows = mapper.findCursor(status, cursorQuery.lastId(), cursorQuery.pageSize() + 1,
				cursorQuery.sortDirection(), query, operationType);
		boolean hasNext = rows.size() > cursorQuery.pageSize();
		List<ReviewSummary> items = rows.stream().limit(cursorQuery.pageSize()).map(this::toSummary).toList();
		String nextCursor = hasNext
				? cursorQuery.nextCursor(items.get(items.size() - 1).reviewId())
				: null;
		int totalPages = (int) Math.ceil((double) total / cursorQuery.pageSize());
		return new ReviewPageResult(items, total, cursorQuery.page(), cursorQuery.pageSize(), totalPages, nextCursor,
				hasNext);
	}

	/** 以長度前綴建立無歧義條件材料，原始值只供記憶體內雜湊，不寫入 cursor。 */
	private static String cursorFilter(String status, String query, String operationType) {
		String normalizedQuery = query == null ? "" : query;
		String normalizedOperation = operationType == null ? "" : operationType;
		return status.length() + ":" + status + normalizedQuery.length() + ":" + normalizedQuery
				+ normalizedOperation.length() + ":" + normalizedOperation;
	}

	/** 由後端領域 enum 產生英文代碼與繁中名稱，供前端以單一資料字典呈現。 */
	@Override
	public List<ReviewOperationOption> findOperationOptions() {
		List<ReviewOperationOption> options = new java.util.ArrayList<>();
		options.add(ALL_OPERATIONS);
		Arrays.stream(ReviewOperationType.values()).filter(type -> type != ReviewOperationType.POLICY_NUMBER_RESERVE)
				.map(type -> new ReviewOperationOption(type.name(), type.description())).forEach(options::add);
		return List.copyOf(options);
	}

	/** 將空白分類轉為查詢全部，並拒絕不存在的覆核功能代碼。 */
	private String normalizeOperationType(String operationType) {
		if (operationType == null || operationType.isBlank()) {
			return null;
		}
		try {
			return ReviewOperationType.valueOf(operationType.trim()).name();
		} catch (IllegalArgumentException exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_OPERATION_TYPE);
		}
	}

	/** 取得覆核明細並只在授權後解密 payload。 */
	@Override
	@Transactional(readOnly = true)
	public ReviewDetail findById(String reviewId) {
		Map<String, Object> row = mapper.findById(reviewId);
		if (row == null) {
			throw new BusinessException(ReviewErrorCode.NOT_FOUND);
		}
		return toDetail(row);
	}

	/** 核准待審案件；正式異動與覆核狀態、稽核及解鎖同成同敗。 */
	@Override
	@Transactional
	public ReviewDetail approve(String reviewId, ReviewDecisionRequest request, String reviewerId, String requestId) {
		Map<String, Object> row = lockPending(reviewId, reviewerId);
		ReviewOperationType operationType = ReviewOperationType.valueOf(text(row, "operation_type"));
		JsonNode result = execute(operationType, decrypt((byte[]) row.get("payload_ciphertext")), reviewerId,
				requestId);
		if (mapper.approve(reviewId, reviewerId, request.comment(), writeJson(result),
				longNumber(row, "record_version")) != 1) {
			throw new BusinessException(ReviewErrorCode.ALREADY_DECIDED);
		}
		mapper.deletePendingLock(reviewId);
		mapper.insertAudit(UUID.randomUUID().toString(), reviewId, "APPROVE", reviewerId, requestId, "SUCCESS");
		return findById(reviewId);
	}

	/** 退回待審案件並釋放防重鎖，不觸碰正式業務資料。 */
	@Override
	@Transactional
	public ReviewDetail reject(String reviewId, ReviewDecisionRequest request, String reviewerId, String requestId) {
		Map<String, Object> row = lockPending(reviewId, reviewerId);
		if (mapper.reject(reviewId, reviewerId, request.comment(), longNumber(row, "record_version")) != 1) {
			throw new BusinessException(ReviewErrorCode.ALREADY_DECIDED);
		}
		mapper.deletePendingLock(reviewId);
		mapper.insertAudit(UUID.randomUUID().toString(), reviewId, "REJECT", reviewerId, requestId, "SUCCESS");
		return findById(reviewId);
	}

	/** 驗證案件仍待審且符合職務分離後回傳鎖定資料。 */
	private Map<String, Object> lockPending(String reviewId, String reviewerId) {
		Map<String, Object> row = mapper.findByIdForUpdate(reviewId);
		if (row == null) {
			throw new BusinessException(ReviewErrorCode.NOT_FOUND);
		}
		ReviewDecisionPolicy.validate(text(row, "review_status"), text(row, "maker_id"), reviewerId);
		return row;
	}

	/** 依固定 operation type 將核准案件交由唯一 handler 派送至既有業務 use case。 */
	private JsonNode execute(ReviewOperationType operationType, byte[] payload, String reviewerId, String requestId) {
		try {
			Object result = operationHandlers.execute(operationType, payload, reviewerId, requestId);
			return objectMapper.valueToTree(result);
		} catch (BusinessException exception) {
			throw exception;
		} catch (Exception exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_PAYLOAD);
		}
	}

	/** 將 persistence row 轉為不含 payload 的清單摘要。 */
	private ReviewSummary toSummary(Map<String, Object> row) {
		ReviewOperationType type = ReviewOperationType.valueOf(text(row, "operation_type"));
		return new ReviewSummary(text(row, "review_id"), type.name(), type.description(), text(row, "business_key"),
				text(row, "review_status"), text(row, "maker_id"), localDateTime(row.get("submitted_at")),
				text(row, "reviewer_id"), localDateTime(row.get("reviewed_at")));
	}

	/** 將 persistence row 轉為覆核明細，payload 僅在此解密。 */
	private ReviewDetail toDetail(Map<String, Object> row) {
		ReviewOperationType type = ReviewOperationType.valueOf(text(row, "operation_type"));
		JsonNode payload = readTree(decrypt((byte[]) row.get("payload_ciphertext")));
		return new ReviewDetail(text(row, "review_id"), type.name(), type.description(), text(row, "business_key"),
				text(row, "review_status"), text(row, "maker_id"), localDateTime(row.get("submitted_at")),
				text(row, "reviewer_id"), text(row, "review_comment"), localDateTime(row.get("reviewed_at")), payload,
				fieldLabels(payload), fieldValueLabels(payload), readTreeNullable(row.get("result_content")));
	}

	/** 只回傳覆核內容實際使用的設定代碼中文，避免前端另建代碼翻譯。 */
	private Map<String, Map<String, String>> fieldValueLabels(JsonNode payload) {
		if (!containsField(payload, "identityTypeCode"))
			return Map.of();
		Map<String, String> identityTypes = new LinkedHashMap<>();
		for (CodeDefinitionDto option : codeDefinitionService.findActiveOptions("customer-master",
				"identity_type_code"))
			identityTypes.put(option.code(), option.description());
		return identityTypes.isEmpty() ? Map.of() : Map.of("identityTypeCode", Map.copyOf(identityTypes));
	}

	/** 遞迴判斷 before／after 快照是否包含指定欄位。 */
	private static boolean containsField(JsonNode node, String fieldName) {
		if (!node.isObject())
			return false;
		if (node.has(fieldName))
			return true;
		var fields = node.fields();
		while (fields.hasNext()) {
			if (containsField(fields.next().getValue(), fieldName))
				return true;
		}
		return false;
	}

	/** 只回傳本次 payload 實際使用的 enum 中文欄位名稱，避免把完整字典重複塞入覆核明細。 */
	private static Map<String, String> fieldLabels(JsonNode payload) {
		Map<String, String> labels = new LinkedHashMap<>();
		collectFieldLabels(payload, labels);
		return labels;
	}

	/** 遞迴收集修改快照中的巢狀欄位，before／after 仍共用同一份 SQL enum 中文名稱。 */
	private static void collectFieldLabels(JsonNode node, Map<String, String> labels) {
		if (!node.isObject())
			return;
		node.fields().forEachRemaining(field -> {
			SqlFieldName.findDescriptionByApiField(field.getKey())
					.ifPresent(description -> labels.putIfAbsent(field.getKey(), description));
			collectFieldLabels(field.getValue(), labels);
		});
	}

	private byte[] writeBytes(Object value) {
		try {
			return objectMapper.writeValueAsBytes(value);
		} catch (Exception exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_PAYLOAD);
		}
	}
	private String writeJson(JsonNode value) {
		try {
			return objectMapper.writeValueAsString(value);
		} catch (Exception exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_PAYLOAD);
		}
	}
	private JsonNode readTree(byte[] value) {
		try {
			return objectMapper.readTree(value);
		} catch (Exception exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_PAYLOAD);
		}
	}
	private JsonNode readTreeNullable(Object value) {
		if (value == null)
			return null;
		try {
			return objectMapper.readTree(String.valueOf(value));
		} catch (Exception exception) {
			return objectMapper.valueToTree(value);
		}
	}
	private byte[] encrypt(byte[] value) {
		try {
			byte[] iv = new byte[12];
			new SecureRandom().nextBytes(iv);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"), new GCMParameterSpec(128, iv));
			byte[] encrypted = cipher.doFinal(value);
			byte[] result = Arrays.copyOf(iv, iv.length + encrypted.length);
			System.arraycopy(encrypted, 0, result, iv.length, encrypted.length);
			return result;
		} catch (Exception exception) {
			throw new IllegalStateException("覆核資料加密失敗", exception);
		}
	}
	private byte[] decrypt(byte[] value) {
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(encryptionKey, "AES"),
					new GCMParameterSpec(128, Arrays.copyOfRange(value, 0, 12)));
			return cipher.doFinal(Arrays.copyOfRange(value, 12, value.length));
		} catch (Exception exception) {
			throw new IllegalStateException("覆核資料解密失敗", exception);
		}
	}
	private static byte[] sha256(String value) {
		try {
			return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
		} catch (Exception exception) {
			throw new IllegalStateException(exception);
		}
	}
	private static String text(Map<String, Object> row, String key) {
		Object value = row.get(key);
		return value == null ? null : String.valueOf(value);
	}
	private static long longNumber(Map<String, Object> row, String key) {
		return ((Number) row.get(key)).longValue();
	}
	private static LocalDateTime localDateTime(Object value) {
		if (value == null) {
			return null;
		}
		return value instanceof LocalDateTime localDateTime
				? localDateTime
				: ((java.sql.Timestamp) value).toLocalDateTime();
	}
}
