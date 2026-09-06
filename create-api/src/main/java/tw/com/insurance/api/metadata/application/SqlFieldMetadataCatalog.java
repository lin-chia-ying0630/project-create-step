package tw.com.insurance.api.metadata.application;

import java.util.Optional;

/** 提供其他業務功能查詢資料庫欄位繁中名稱的唯讀契約。 */
public interface SqlFieldMetadataCatalog {
	/**
	 * 依 API payload 欄位名稱查詢其對應 SQL schema COMMENT。
	 *
	 * @param apiFieldName
	 *            API payload 欄位名稱
	 * @return 找到欄位映射時回傳資料庫繁中名稱
	 */
	Optional<String> findDescriptionByApiField(String apiFieldName);
}
