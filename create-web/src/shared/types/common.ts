/** 所有 feature 共用的 API transport wrapper。 */
export interface ResponseBodyDto<T> {
  success: boolean
  successCode: string | null
  message: string | null
  errorCode: string | null
  errorMessage: string | null
  data: T | null
}

export interface PageResult<T> {
  items: T[]
  totalItems: number
  page: number
  pageSize: number
  totalPages: number
  /** Cursor API 的下一頁 token；既有 page API 可省略或回傳 null。 */
  nextCursor?: string | null
  /** Cursor 或 page 模式是否仍有下一頁。 */
  hasNext?: boolean
}

/** 兩個以上 feature 共用的 cursor 查詢控制欄位。 */
export interface CursorPageOptions {
  cursor?: string
  pageSize?: number
  sortDirection?: 'asc' | 'desc'
}
