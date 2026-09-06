package tw.com.insurance.api.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import tw.com.insurance.api.common.BusinessException;
import tw.com.insurance.api.common.error.CommonErrorCode;

/** 經過格式、排序、頁量與查詢條件指紋驗證的 keyset cursor。 */
public record CursorPageRequest(int page, int pageSize, String sortDirection, String lastId, String filterHash) {
	private static final String VERSION = "1";
	private static final String SEPARATOR = "\n";

	/**
	 * 建立第一頁 cursor 或解碼下一頁 cursor，並拒絕跨查詢條件及跨頁量重用。
	 *
	 * @param cursor
	 *            空字串代表 cursor 第一頁，非空字串為前一頁回傳的 token
	 * @param pageSize
	 *            每頁筆數，上限 100
	 * @param sort
	 *            cursor 模式只接受指定 ID 欄位的 asc 或 desc
	 * @param requiredSortField
	 *            cursor 唯一穩定排序欄位
	 * @param filterMaterial
	 *            不會寫入 token 的正規化查詢條件
	 * @return 可交給 Service 與 Mapper 使用的 cursor 位置
	 * @throws BusinessException
	 *             cursor 格式、排序、頁量或查詢條件不一致時拋出
	 */
	public static CursorPageRequest of(String cursor, int pageSize, String sort, String requiredSortField,
			String filterMaterial) {
		int safePageSize = Math.min(Math.max(pageSize, 1), 100);
		String direction = validateSort(sort, requiredSortField);
		String expectedFilterHash = hash(filterMaterial == null ? "" : filterMaterial);
		if (cursor == null || cursor.isBlank())
			return new CursorPageRequest(1, safePageSize, direction, null, expectedFilterHash);
		try {
			String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
			String[] parts = decoded.split(SEPARATOR, 6);
			if (parts.length != 6 || !VERSION.equals(parts[0]))
				throw invalidCursor();
			int nextPage = Integer.parseInt(parts[1]);
			int tokenPageSize = Integer.parseInt(parts[2]);
			String tokenDirection = parts[3];
			String tokenFilterHash = parts[4];
			String tokenLastId = parts[5];
			if (nextPage < 2 || tokenPageSize != safePageSize || !direction.equals(tokenDirection)
					|| !expectedFilterHash.equals(tokenFilterHash) || tokenLastId.isBlank()
					|| tokenLastId.length() > 100)
				throw invalidCursor();
			return new CursorPageRequest(nextPage, safePageSize, direction, tokenLastId, tokenFilterHash);
		} catch (IllegalArgumentException exception) {
			throw invalidCursor();
		}
	}

	/** 將本頁最後一筆 ID 編碼為下一頁 token，不包含原始查詢條件。 */
	public String nextCursor(String nextLastId) {
		if (nextLastId == null || nextLastId.isBlank() || nextLastId.length() > 100)
			throw invalidCursor();
		String payload = String.join(SEPARATOR, VERSION, Integer.toString(page + 1), Integer.toString(pageSize),
				sortDirection, filterHash, nextLastId);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
	}

	/** cursor 模式只接受唯一 ID 排序，避免非唯一欄位造成漏列或重複。 */
	private static String validateSort(String sort, String requiredSortField) {
		String[] parts = sort == null ? new String[0] : sort.split(",", 2);
		if (parts.length == 0 || !requiredSortField.equals(parts[0]))
			throw invalidCursor();
		String direction = parts.length == 2 ? parts[1].toLowerCase(java.util.Locale.ROOT) : "asc";
		if (!"asc".equals(direction) && !"desc".equals(direction))
			throw invalidCursor();
		return direction;
	}

	/** 只把查詢條件的不可逆摘要放入 token，避免 cursor 洩漏識別值。 */
	private static String hash(String value) {
		try {
			return HexFormat.of()
					.formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("JVM 不支援 SHA-256", exception);
		}
	}

	/** 將所有不可信 cursor 解析失敗收斂為固定 400 錯誤。 */
	private static BusinessException invalidCursor() {
		return new BusinessException(CommonErrorCode.INVALID_CURSOR);
	}
}
