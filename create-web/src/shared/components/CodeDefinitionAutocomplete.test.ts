// @vitest-environment jsdom
import { createApp, nextTick } from 'vue'
import { afterEach, describe, expect, it, vi } from 'vitest'
import CodeDefinitionAutocomplete from './CodeDefinitionAutocomplete.vue'

const { findActiveOptionPage } = vi.hoisted(() => ({ findActiveOptionPage: vi.fn() }))

vi.mock('../api/codeDefinitionApi', () => ({
  codeDefinitionApi: { findActiveOptionPage },
}))

afterEach(() => {
  document.body.innerHTML = ''
  findActiveOptionPage.mockReset()
})

/** 以一致的職業代碼欄位 props 建立測試元件。 */
function mountAutocomplete(modelValue = '') {
  const host = document.createElement('div')
  document.body.appendChild(host)
  const app = createApp(CodeDefinitionAutocomplete, {
    modelValue,
    codeGroup: 'customer-kyc',
    codeField: 'occupation_code',
    label: '職業',
  })
  app.mount(host)
  return { app, host }
}

describe('CodeDefinitionAutocomplete', () => {
  /** 點入空白欄位即查詢第一頁，使用者不需猜測必須先輸入兩個字。 */
  it('loads the first option page when focused', async () => {
    findActiveOptionPage.mockResolvedValue({
      items: [{ code: '00010010', description: '內勤人員' }],
      totalItems: 1324,
      page: 1,
      pageSize: 20,
      totalPages: 67,
    })
    const { app, host } = mountAutocomplete()

    host.querySelector('input')?.dispatchEvent(new FocusEvent('focus'))
    await nextTick()
    await Promise.resolve()
    await nextTick()

    expect(findActiveOptionPage.mock.calls[0]?.slice(0, 5)).toEqual([
      'customer-kyc',
      'occupation_code',
      1,
      20,
      '',
    ])
    expect(findActiveOptionPage.mock.calls[0]?.[5]).toBeInstanceOf(AbortSignal)
    expect(host.textContent).toContain('00010010｜內勤人員')
    app.unmount()
  })

  it('清除搜尋欄後會收回已選代碼並關閉候選清單', async () => {
    const { app, host } = mountAutocomplete('00010010')

    const input = host.querySelector('input') as HTMLInputElement
    input.value = ''
    input.dispatchEvent(new Event('search'))
    await nextTick()

    expect(input.value).toBe('')
    expect(host.querySelector('[role="listbox"]')).toBeNull()
    app.unmount()
  })

  it('選取候選代碼後會關閉候選清單', async () => {
    findActiveOptionPage.mockResolvedValue({
      items: [{ code: '00010010', description: '內勤人員' }],
      totalItems: 1,
      page: 1,
      pageSize: 20,
      totalPages: 1,
    })
    const { app, host } = mountAutocomplete()

    host.querySelector('input')?.dispatchEvent(new FocusEvent('focus'))
    await nextTick()
    await Promise.resolve()
    await nextTick()
    const option = host.querySelector('[role="option"]') as HTMLButtonElement
    option.click()
    await nextTick()

    expect(host.querySelector('[role="listbox"]')).toBeNull()
    expect((host.querySelector('input') as HTMLInputElement).value).toBe('00010010｜內勤人員')
    app.unmount()
  })
})
