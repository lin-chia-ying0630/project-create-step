// @vitest-environment jsdom
import { createApp, nextTick } from 'vue'
import { afterEach, describe, expect, it, vi } from 'vitest'
import ReviewAssigneeAutocomplete from './ReviewAssigneeAutocomplete.vue'

const { findCandidates } = vi.hoisted(() => ({ findCandidates: vi.fn() }))

vi.mock('../api/reviewerDirectoryApi', () => ({
  reviewerDirectoryApi: { findCandidates },
}))

afterEach(() => {
  document.body.innerHTML = ''
  findCandidates.mockReset()
})

/** 掛載覆核人員選擇元件並記錄正式 ID 更新。 */
function mountAssignee() {
  const updates: string[] = []
  const host = document.createElement('div')
  document.body.appendChild(host)
  const app = createApp(ReviewAssigneeAutocomplete, {
    modelValue: '',
    'onUpdate:modelValue': (value: string) => updates.push(value),
  })
  app.mount(host)
  return { app, host, updates }
}

describe('ReviewAssigneeAutocomplete', () => {
  it('任意文字只作搜尋，選取後才回傳有效覆核人員 ID', async () => {
    findCandidates.mockResolvedValue([{ userId: 'reviewer-001', userName: '王覆核' }])
    const { app, host, updates } = mountAssignee()
    const input = host.querySelector('input') as HTMLInputElement

    input.dispatchEvent(new FocusEvent('focus'))
    await nextTick()
    await Promise.resolve()
    await nextTick()
    input.value = '王'
    input.dispatchEvent(new Event('input'))

    expect(updates.at(-1)).toBe('')
    ;(host.querySelector('[role="option"]') as HTMLButtonElement).click()
    await nextTick()

    expect(updates.at(-1)).toBe('reviewer-001')
    expect(input.value).toBe('reviewer-001｜王覆核')
    app.unmount()
  })
})
