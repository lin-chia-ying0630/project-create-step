import { describe, expect, it } from 'vitest'
import viewSource from './ReviewerDirectoryView.vue?raw'

describe('ReviewerDirectoryView CRUD dialog layout', () => {
  it('覆核人員以查詢清單為主頁，新增修改刪除共用彈窗', () => {
    const dialogStart = viewSource.indexOf('<dialog')
    const dialogEnd = viewSource.indexOf('</dialog>', dialogStart)
    const pageTemplate = viewSource.slice(viewSource.indexOf('<template>'), dialogStart)
    const dialogTemplate = viewSource.slice(dialogStart, dialogEnd)

    expect(dialogStart).toBeGreaterThan(-1)
    expect(pageTemplate).toContain('覆核人員查詢結果')
    expect(pageTemplate).toContain("openDialog('create')")
    expect(pageTemplate).toContain("openDialog('edit', item)")
    expect(pageTemplate).toContain("openDialog('delete', item)")
    expect(dialogTemplate).toContain("dialogMode === 'delete'")
    expect(dialogTemplate).toContain('<StatusMessage :message="dialogError" type="error" />')
  })
})
