package tw.com.insurance.api.codedefinition.application;

/** 描述一個待驗證的資料庫動態代碼及其權威群組與欄位。 */
public record CodeDefinitionValue(String codeGroup, String codeField, String code) {
	/** 建立待驗證代碼，讓業務 Service 以宣告式清單一次送驗。 */
	public static CodeDefinitionValue codeDefinition(String codeGroup, String codeField, String code) {
		return new CodeDefinitionValue(codeGroup, codeField, code);
	}
}
