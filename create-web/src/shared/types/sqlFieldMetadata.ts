/** 後端資料字典提供的 SQL 表／欄位中文名稱。 */
export interface SqlFieldMetadata {
  tableName: string
  columnName: string
  apiFieldName: string
  description: string
}
