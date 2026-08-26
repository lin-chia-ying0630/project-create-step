import type { PageResult } from '../types/common'

export const DEFAULT_PAGE_SIZE = 10
export const PAGE_SIZE_OPTIONS = [10, 20, 50, 100] as const

/** 建立所有查詢畫面共用的空分頁狀態。 */
export function createEmptyPageResult<T>(pageSize = DEFAULT_PAGE_SIZE): PageResult<T> {
  return {
    items: [],
    totalItems: 0,
    page: 1,
    pageSize,
    totalPages: 0,
    nextCursor: null,
    hasNext: false,
  }
}
