import { describe, expect, it } from 'vitest'
import { createEmptyPageResult, DEFAULT_PAGE_SIZE, PAGE_SIZE_OPTIONS } from './pagination'

describe('pagination', () => {
  it('建立共用空分頁契約且每次回傳獨立 items', () => {
    const first = createEmptyPageResult<string>()
    const second = createEmptyPageResult<string>()

    first.items.push('A')

    expect(first.pageSize).toBe(DEFAULT_PAGE_SIZE)
    expect(second).toEqual({
      items: [],
      totalItems: 0,
      page: 1,
      pageSize: 10,
      totalPages: 0,
      nextCursor: null,
      hasNext: false,
    })
    expect(PAGE_SIZE_OPTIONS).toEqual([10, 20, 50, 100])
  })

  it('允許畫面用相同契約指定其他初始筆數', () => {
    expect(createEmptyPageResult(20).pageSize).toBe(20)
  })
})
