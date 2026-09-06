package tw.com.insurance.api.metadata.persistence;

/** MySQL information_schema.columns 回傳的欄位 metadata。 */
public record SqlFieldMetadataRow(String tableSchema, String tableName, String columnName, String description) {
	/**
	 * 組合 schema、table 與 column，供 API 欄位別名定位唯一實體欄位。
	 *
	 * @return 完整 SQL 欄位名稱
	 */
	public String qualifiedColumnName() {
		return tableSchema + "." + tableName + "." + columnName;
	}

	/**
	 * 組合 schema 與 table，供 metadata API 回傳欄位來源。
	 *
	 * @return 完整 SQL table 名稱
	 */
	public String qualifiedTableName() {
		return tableSchema + "." + tableName;
	}
}
