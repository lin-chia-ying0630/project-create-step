// @vitest-environment jsdom
import { createApp } from 'vue'
import { afterEach, describe, expect, it } from 'vitest'
import StatusMessage from './StatusMessage.vue'

afterEach(() => {
  document.body.innerHTML = ''
})

/** 建立狀態訊息測試元件並回傳掛載容器。 */
function mountStatusMessage(message: string | null, type: 'success' | 'error') {
  const host = document.createElement('div')
  document.body.appendChild(host)
  const app = createApp(StatusMessage, { message, type })
  app.mount(host)
  return { app, host }
}

describe('StatusMessage', () => {
  it('錯誤訊息使用 alert 讓輔助工具即時讀取', () => {
    const { app, host } = mountStatusMessage('資料檢核失敗', 'error')

    expect(host.querySelector('[role="alert"]')?.textContent).toContain('資料檢核失敗')
    app.unmount()
  })

  it('沒有訊息時不產生空白節點', () => {
    const { app, host } = mountStatusMessage(null, 'success')

    expect(host.querySelector('p')).toBeNull()
    app.unmount()
  })
})
