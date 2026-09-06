package tw.com.insurance.api.codedefinition.application;

import java.util.Map;

/** 提供其他業務功能驗證動態代碼及取得繁中說明的唯讀契約。 */
public interface CodeDefinitionCatalog {
	/**
	 * 驗證指定資料庫代碼是否存在且目前有效。
	 *
	 * @param codeGroup
	 *            代碼群組
	 * @param codeField
	 *            代碼欄位
	 * @param code
	 *            代碼值
	 * @return 代碼目前可使用時為 {@code true}
	 * @throws tw.com.insurance.api.common.BusinessException
	 *             對應群組與欄位尚未建立時拋出統一設定錯誤
	 */
	boolean isActiveCode(String codeGroup, String codeField, String code);

	/**
	 * 一次驗證業務操作涉及的所有動態代碼；缺少對照表與無效代碼使用統一錯誤契約。
	 *
	 * @param values
	 *            待驗證的群組、欄位與代碼
	 */
	void requireActiveCodes(CodeDefinitionValue... values);

	/**
	 * 取得指定代碼欄位目前有效的代碼與繁中說明。
	 *
	 * @param codeGroup
	 *            代碼群組
	 * @param codeField
	 *            代碼欄位
	 * @return 不可變的代碼與繁中說明
	 */
	Map<String, String> findActiveDescriptions(String codeGroup, String codeField);
}
