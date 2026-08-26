package tw.com.insurance.api.metadata.dto;

/** 前端顯示 SQL 欄位中文名稱所需的唯一資料字典契約。 */
public record SqlFieldMetadataDto(String tableName, String columnName, String apiFieldName, String description) {
}
