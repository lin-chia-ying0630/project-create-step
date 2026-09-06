package tw.com.insurance.api.review.service.impl;

import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewDecisionRequest;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewDetail;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewPageResult;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewOperationOption;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewSummary;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReassignReviewRequest;
import static tw.com.insurance.api.review.dto.ReviewDtos.ReviewAssigneeOption;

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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tw.com.insurance.api.authorization.application.AuthorizationGuard;
import tw.com.insurance.api.authorization.application.SystemRole;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.common.util.CursorPageRequest;
import tw.com.insurance.api.common.util.PageSortRequest;
import tw.com.insurance.api.metadata.application.SqlFieldMetadataCatalog;
import tw.com.insurance.api.review.application.ReviewOperationType;
import tw.com.insurance.api.review.application.ReviewSubmissionResult;
import tw.com.insurance.api.review.domain.ReviewErrorCode;
import tw.com.insurance.api.review.domain.ReviewDecisionPolicy;
import tw.com.insurance.api.review.domain.ReviewStatus;
import tw.com.insurance.api.review.persistence.ReviewMapper;
import tw.com.insurance.api.review.service.ReviewService;

/** 以單一交易協調待審鎖、覆核決行、正式異動與成功稽核。 */
@Service
public class ReviewServiceImpl implements ReviewService {
	private static final ReviewOperationOption ALL_OPERATIONS = new ReviewOperationOption("", "全部覆核");
	private final ReviewMapper mapper;
	private final ReviewOperationHandlerRegistry operationHandlers;
	private final AuthorizationGuard authorizationGuard;
	private final SqlFieldMetadataCatalog fieldMetadataCatalog;
	private final ObjectMapper objectMapper;
	private final byte[] encryptionKey;

	public ReviewServiceImpl(ReviewMapper mapper, ReviewOperationHandlerRegistry operationHandlers,
			AuthorizationGuard authorizationGuard, SqlFieldMetadataCatalog fieldMetadataCatalog,
			ObjectMapper objectMapper, @Value("${app.pii-encryption-key}") String keyText) {
		this.mapper = mapper;
		this.operationHandlers = operationHandlers;
		this.authorizationGuard = authorizationGuard;
		this.fieldMetadataCatalog = fieldMetadataCatalog;
		this.objectMapper = objectMapper;
		this.encryptionKey = sha256(keyText);
	}

	/** 建立加密覆核案件與唯一待審鎖，不直接異動正式業務資料。 */
	@Override
	@Transactional
	public ReviewSubmissionResult submit(ReviewOperationType operationType, String businessKey, Object payload,
			String makerId, String assignedReviewerId) {
		authorizationGuard.requireAssignableReviewer(makerId, assignedReviewerId);
		String reviewId = UUID.randomUUID().toString();
		try {
			mapper.insertPendingLock(operationType.functionCode(), businessKey, reviewId);
			mapper.insertCase(reviewId, operationType.name(), operationType.functionCode(), businessKey,
					encrypt(writeBytes(payload)), makerId, assignedReviewerId);
			mapper.insertPendingAssignment(reviewId, assignedReviewerId, makerId);
			mapper.insertAudit(UUID.randomUUID().toString(), reviewId, "SUBMIT", makerId, reviewId, "SUCCESS", null,
					assignedReviewerId);
		} catch (DuplicateKeyException exception) {
			throw new BusinessException(ReviewErrorCode.DUPLICATE_PENDING);
		} catch (DataIntegrityViolationException exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_ASSIGNEE);
		}
		return new ReviewSubmissionResult(reviewId, operationType.name(), operationType.description(), businessKey,
				ReviewStatus.PENDING.code(), assignedReviewerId, LocalDateTime.now());
	}

	/** 依覆核狀態分頁查詢待辦，排序固定為最早送審優先。 */
	@Override
	@Transactional(readOnly = true)
	public ReviewPageResult findPage(String reviewerId, String status, int page, int pageSize, String sort,
			String query, String operationType, String cursor, String assignmentScope) {
		String assignedReviewerFilter = normalizeAssignmentScope(reviewerId, assignmentScope);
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
			return findCursorPage(reviewerId, assignedReviewerFilter, assignmentScope, statusCode, pageSize, sort,
					exactQuery, operationTypeCode, cursor);
		long total = mapper.countByStatus(statusCode, exactQuery, operationTypeCode, assignedReviewerFilter);
		if (total == 0) {
			return new ReviewPageResult(List.of(), 0, pageQuery.page(), pageQuery.pageSize(), 0, null, false);
		}
		List<ReviewSummary> items = mapper
				.findPage(statusCode, pageQuery.offset(), pageQuery.pageSize(), pageQuery.sortField(),
						pageQuery.sortDirection(), exactQuery, operationTypeCode, assignedReviewerFilter)
				.stream().map(this::toSummary).toList();
		int totalPages = pageQuery.totalPages(total);
		return new ReviewPageResult(items, total, pageQuery.page(), pageQuery.pageSize(), totalPages, null,
				pageQuery.page() < totalPages);
	}

	/** 以 review_id keyset 查詢 cursor 頁，cursor 同時綁定狀態、查詢值及功能分類。 */
	private ReviewPageResult findCursorPage(String reviewerId, String assignedReviewerFilter, String assignmentScope,
			String status, int pageSize, String sort, String query, String operationType, String cursor) {
		String filterMaterial = cursorFilter(reviewerId, assignmentScope, status, query, operationType);
		CursorPageRequest cursorQuery = CursorPageRequest.of(cursor, pageSize, sort, "reviewId", filterMaterial);
		long total = mapper.countByStatus(status, query, operationType, assignedReviewerFilter);
		if (total == 0)
			return new ReviewPageResult(List.of(), 0, cursorQuery.page(), cursorQuery.pageSize(), 0, null, false);
		List<Map<String, Object>> rows = mapper.findCursor(status, cursorQuery.lastId(), cursorQuery.pageSize() + 1,
				cursorQuery.sortDirection(), query, operationType, assignedReviewerFilter);
		boolean hasNext = rows.size() > cursorQuery.pageSize();
		List<ReviewSummary> items = rows.stream().limit(cursorQuery.pageSize()).map(this::toSummary).toList();
		String nextCursor = hasNext ? cursorQuery.nextCursor(items.get(items.size() - 1).reviewId()) : null;
		int totalPages = (int) Math.ceil((double) total / cursorQuery.pageSize());
		return new ReviewPageResult(items, total, cursorQuery.page(), cursorQuery.pageSize(), totalPages, nextCursor,
				hasNext);
	}

	/** 以長度前綴建立無歧義條件材料，原始值只供記憶體內雜湊，不寫入 cursor。 */
	private static String cursorFilter(String reviewerId, String assignmentScope, String status, String query,
			String operationType) {
		String normalizedQuery = query == null ? "" : query;
		String normalizedOperation = operationType == null ? "" : operationType;
		return reviewerId.length() + ":" + reviewerId + assignmentScope.length() + ":" + assignmentScope
				+ status.length() + ":" + status + normalizedQuery.length() + ":" + normalizedQuery
				+ normalizedOperation.length() + ":" + normalizedOperation;
	}

	/** 一般覆核人只查本人指派；all 僅供 ADMIN 進入獨立轉派管理範圍。 */
	private String normalizeAssignmentScope(String operatorId, String assignmentScope) {
		if ("assigned".equals(assignmentScope)) {
			authorizationGuard.requireRole(operatorId, SystemRole.REVIEWER);
			return operatorId;
		}
		if ("all".equals(assignmentScope)) {
			authorizationGuard.requireRole(operatorId, SystemRole.ADMIN);
			return null;
		}
		throw new BusinessException(ReviewErrorCode.INVALID_ASSIGNMENT_SCOPE);
	}

	/** 由後端領域 enum 產生英文代碼與繁中名稱，供前端以單一資料字典呈現。 */
	@Override
	public List<ReviewOperationOption> findOperationOptions(String reviewerId) {
		authorizationGuard.requireRole(reviewerId, SystemRole.REVIEWER);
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
	public ReviewDetail findById(String reviewId, String reviewerId) {
		authorizationGuard.requireRole(reviewerId, SystemRole.REVIEWER);
		Map<String, Object> row = mapper.findById(reviewId);
		if (row == null) {
			throw new BusinessException(ReviewErrorCode.NOT_FOUND);
		}
		requireAssignedReviewer(text(row, "assigned_reviewer_id"), reviewerId);
		return toDetail(row);
	}

	/** 由已完成授權的 use case 載入覆核明細，避免內部流程重複執行授權查詢。 */
	private ReviewDetail loadDetail(String reviewId) {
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
		authorizationGuard.requireRole(reviewerId, SystemRole.REVIEWER);
		Map<String, Object> row = lockPending(reviewId, reviewerId);
		ReviewOperationType operationType = ReviewOperationType.valueOf(text(row, "operation_type"));
		JsonNode result = execute(operationType, decrypt((byte[]) row.get("payload_ciphertext")), reviewerId,
				requestId);
		if (mapper.approve(reviewId, reviewerId, request.comment(), writeJson(result),
				longNumber(row, "record_version")) != 1) {
			throw new BusinessException(ReviewErrorCode.ALREADY_DECIDED);
		}
		mapper.deletePendingAssignment(reviewId);
		mapper.deletePendingLock(reviewId);
		mapper.insertAudit(UUID.randomUUID().toString(), reviewId, "APPROVE", reviewerId, requestId, "SUCCESS", null,
				null);
		return loadDetail(reviewId);
	}

	/** 退回待審案件並釋放防重鎖，不觸碰正式業務資料。 */
	@Override
	@Transactional
	public ReviewDetail reject(String reviewId, ReviewDecisionRequest request, String reviewerId, String requestId) {
		authorizationGuard.requireRole(reviewerId, SystemRole.REVIEWER);
		Map<String, Object> row = lockPending(reviewId, reviewerId);
		if (mapper.reject(reviewId, reviewerId, request.comment(), longNumber(row, "record_version")) != 1) {
			throw new BusinessException(ReviewErrorCode.ALREADY_DECIDED);
		}
		mapper.deletePendingAssignment(reviewId);
		mapper.deletePendingLock(reviewId);
		mapper.insertAudit(UUID.randomUUID().toString(), reviewId, "REJECT", reviewerId, requestId, "SUCCESS", null,
				null);
		return loadDetail(reviewId);
	}

	/** 驗證案件仍待審且符合職務分離後回傳鎖定資料。 */
	private Map<String, Object> lockPending(String reviewId, String reviewerId) {
		Map<String, Object> row = mapper.findByIdForUpdate(reviewId);
		if (row == null) {
			throw new BusinessException(ReviewErrorCode.NOT_FOUND);
		}
		ReviewDecisionPolicy.validate(text(row, "review_status"), text(row, "maker_id"), reviewerId);
		requireAssignedReviewer(text(row, "assigned_reviewer_id"), reviewerId);
		return row;
	}

	/** 僅允許授權管理員查詢排除原送審人的轉派候選人。 */
	@Override
	@Transactional(readOnly = true)
	public List<ReviewAssigneeOption> findAssigneeOptions(String reviewId, String operatorId, String query) {
		authorizationGuard.requireRole(operatorId, SystemRole.ADMIN);
		Map<String, Object> row = mapper.findById(reviewId);
		if (row == null) {
			throw new BusinessException(ReviewErrorCode.NOT_FOUND);
		}
		if (!ReviewStatus.PENDING.code().equals(text(row, "review_status"))) {
			throw new BusinessException(ReviewErrorCode.ALREADY_DECIDED);
		}
		return authorizationGuard.findAssignableReviewersExcluding(text(row, "maker_id"), query).stream()
				.filter(candidate -> !candidate.userId().equals(text(row, "assigned_reviewer_id")))
				.map(candidate -> new ReviewAssigneeOption(candidate.userId(), candidate.userName())).toList();
	}

	/** 以單一交易更新案件與待審角色關聯，並留下指派前後人員稽核。 */
	@Override
	@Transactional
	public ReviewDetail reassign(String reviewId, ReassignReviewRequest request, String operatorId, String requestId) {
		authorizationGuard.requireRole(operatorId, SystemRole.ADMIN);
		Map<String, Object> row = mapper.findByIdForUpdate(reviewId);
		if (row == null) {
			throw new BusinessException(ReviewErrorCode.NOT_FOUND);
		}
		if (!ReviewStatus.PENDING.code().equals(text(row, "review_status"))) {
			throw new BusinessException(ReviewErrorCode.ALREADY_DECIDED);
		}
		String nextReviewerId = request.assignedReviewerId().trim();
		String currentReviewerId = text(row, "assigned_reviewer_id");
		if (currentReviewerId.equals(nextReviewerId)) {
			throw new BusinessException(ReviewErrorCode.ASSIGNEE_UNCHANGED);
		}
		authorizationGuard.requireAssignableReviewer(text(row, "maker_id"), nextReviewerId);
		try {
			if (mapper.updatePendingAssignment(reviewId, nextReviewerId, operatorId) != 1 || mapper
					.updateAssignment(reviewId, nextReviewerId, operatorId, longNumber(row, "record_version")) != 1) {
				throw new BusinessException(ReviewErrorCode.ALREADY_DECIDED);
			}
		} catch (DataIntegrityViolationException exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_ASSIGNEE);
		}
		mapper.insertAudit(UUID.randomUUID().toString(), reviewId, "REASSIGN", operatorId, requestId, "SUCCESS",
				currentReviewerId, nextReviewerId);
		return loadDetail(reviewId);
	}

	/** 阻擋未被指派的人員透過清單外的直接網址讀取或決行案件。 */
	private void requireAssignedReviewer(String assignedReviewerId, String reviewerId) {
		if (!reviewerId.equals(assignedReviewerId)) {
			throw new BusinessException(ReviewErrorCode.NOT_ASSIGNED);
		}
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
				text(row, "assigned_reviewer_id"), localDateTime(row.get("assigned_at")), text(row, "reviewer_id"),
				localDateTime(row.get("reviewed_at")));
	}

	/** 將 persistence row 轉為覆核明細，payload 僅在此解密。 */
	private ReviewDetail toDetail(Map<String, Object> row) {
		ReviewOperationType type = ReviewOperationType.valueOf(text(row, "operation_type"));
		byte[] decryptedPayload = decrypt((byte[]) row.get("payload_ciphertext"));
		JsonNode payload = readTree(decryptedPayload);
		return new ReviewDetail(text(row, "review_id"), type.name(), type.description(), text(row, "business_key"),
				text(row, "review_status"), text(row, "maker_id"), localDateTime(row.get("submitted_at")),
				text(row, "assigned_reviewer_id"), localDateTime(row.get("assigned_at")), text(row, "reviewer_id"),
				text(row, "review_comment"), localDateTime(row.get("reviewed_at")), payload, fieldLabels(payload),
				fieldValueLabels(type, decryptedPayload), readTreeNullable(row.get("result_content")));
	}

	/** 將動態代碼中文查詢交回 payload 所屬業務模組，review 不依賴其 DTO 或 Service。 */
	private Map<String, Map<String, String>> fieldValueLabels(ReviewOperationType type, byte[] payload) {
		try {
			return operationHandlers.fieldValueLabels(type, payload);
		} catch (BusinessException exception) {
			throw exception;
		} catch (Exception exception) {
			throw new BusinessException(ReviewErrorCode.INVALID_PAYLOAD);
		}
	}

	/** 只回傳本次 payload 實際使用的資料庫中文欄位名稱，避免把完整字典重複塞入覆核明細。 */
	private Map<String, String> fieldLabels(JsonNode payload) {
		Map<String, String> labels = new LinkedHashMap<>();
		collectFieldLabels(payload, labels);
		return labels;
	}

	/** 遞迴收集修改快照中的巢狀欄位，before／after 共用同一份資料庫欄位定義。 */
	private void collectFieldLabels(JsonNode node, Map<String, String> labels) {
		if (!node.isObject())
			return;
		node.fields().forEachRemaining(field -> {
			fieldMetadataCatalog.findDescriptionByApiField(field.getKey())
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
