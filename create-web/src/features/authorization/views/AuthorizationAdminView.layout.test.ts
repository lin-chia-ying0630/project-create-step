import { describe, expect, it } from 'vitest'
import viewSource from './AuthorizationAdminView.vue?raw'

describe('AuthorizationAdminView single-purpose layout', () => {
  it('主頁只保留使用者授權清單，延伸操作共用彈窗', () => {
    const dialogStart = viewSource.indexOf('<dialog')
    const dialogEnd = viewSource.indexOf('</dialog>', dialogStart)
    const pageTemplate = viewSource.slice(viewSource.indexOf('<template>'), dialogStart)
    const dialogTemplate = viewSource.slice(dialogStart, dialogEnd)

    expect(dialogStart).toBeGreaterThan(-1)
    expect(pageTemplate.match(/<article class="panel/g) ?? []).toHaveLength(1)
    expect(pageTemplate).toContain('使用者授權清單')
    expect(pageTemplate).toContain('新增使用者')
    expect(pageTemplate).toContain('角色畫面權限')
    expect(dialogTemplate).toContain("dialogMode === 'create-user'")
    expect(dialogTemplate).toContain("dialogMode === 'user-roles'")
    expect(dialogTemplate).toContain("dialogMode === 'role-screens'")
  })
})
