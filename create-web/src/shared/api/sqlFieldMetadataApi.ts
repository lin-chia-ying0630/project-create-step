import { get } from './apiClient'
import type { SqlFieldMetadata } from '../types/sqlFieldMetadata'

const path = '/api/v1/metadata/sql-fields'
let cache: SqlFieldMetadata[] | null = null
let pending: Promise<SqlFieldMetadata[]> | null = null

/** 載入全系統 SQL 欄位中文名稱；前端不維護第二份欄位對照表。 */
export const sqlFieldMetadataApi = {
  findAll(): Promise<SqlFieldMetadata[]> {
    if (cache) return Promise.resolve(cache)
    if (!pending) {
      pending = get<SqlFieldMetadata[]>(path)
        .then((result) => {
          cache = result
          return result
        })
        .finally(() => {
          pending = null
        })
    }
    return pending
  },
  clearCache(): void {
    cache = null
  },
}
