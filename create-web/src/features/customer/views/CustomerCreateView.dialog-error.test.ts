import { describe, expect, it } from 'vitest'
import viewSource from './CustomerCreateView.vue?raw'

describe('CustomerCreateView dialog error placement', () => {
  it('將送審錯誤顯示在共用客戶彈窗內', () => {
    const dialogStart = viewSource.indexOf('<dialog')
    const dialogEnd = viewSource.indexOf('</dialog>', dialogStart)
    const dialogTemplate = viewSource.slice(dialogStart, dialogEnd)

    expect(dialogStart).toBeGreaterThan(-1)
    expect(dialogEnd).toBeGreaterThan(dialogStart)
    expect(dialogTemplate).toContain('<StatusMessage :message="error" type="error" />')
  })
})
