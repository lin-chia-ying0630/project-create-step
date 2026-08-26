// @vitest-environment jsdom
import { createApp, nextTick } from 'vue'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App.vue'
import type { CurrentAuthorization } from './features/authorization/api/authorizationApi'

const authorizationMocks = vi.hoisted(() => ({
  authorizationState: { current: null, loading: false },
  loadCurrentAuthorization: vi.fn(),
}))
const authorizationState = authorizationMocks.authorizationState as {
  current: CurrentAuthorization | null
  loading: boolean
}
const loadCurrentAuthorization = authorizationMocks.loadCurrentAuthorization

vi.mock('./features/authorization/authorizationState', () => ({
  authorizationState: authorizationMocks.authorizationState,
  loadCurrentAuthorization: authorizationMocks.loadCurrentAuthorization,
}))

vi.mock('./router', () => ({ navigationItems: [] }))
vi.mock('vue-router', () => ({
  RouterLink: { template: '<a><slot /></a>' },
  RouterView: { template: '<div />' },
}))

afterEach(() => {
  authorizationState.current = null
  document.body.innerHTML = ''
  loadCurrentAuthorization.mockReset()
})

/** 以指定授權資料掛載全站版型。 */
async function mountApp(current: CurrentAuthorization) {
  authorizationState.current = current
  const host = document.createElement('div')
  document.body.appendChild(host)
  const app = createApp(App)
  app.mount(host)
  await nextTick()
  return { app, host }
}

describe('App current user summary', () => {
  it('顯示使用者帳號與後端繁中角色名稱', async () => {
    const { app, host } = await mountApp({
      userId: 'reviewer-01',
      userName: '王覆核',
      roleCodes: ['REVIEWER'],
      roleNamesZhTw: ['覆核人員'],
      screenCodes: [],
      routeNames: [],
    })

    expect(host.querySelector('.current-user-summary')?.textContent).toContain('reviewer-01')
    expect(host.querySelector('.current-user-summary')?.textContent).toContain('覆核人員')
    app.unmount()
  })

  it('滾動更新期間舊 API 未提供中文時仍顯示角色代碼', async () => {
    const { app, host } = await mountApp({
      userId: 'maker-01',
      userName: '王登打',
      roleCodes: ['MAKER'],
      screenCodes: [],
      routeNames: [],
    })

    expect(host.querySelector('.current-user-summary')?.textContent).toContain('MAKER')
    app.unmount()
  })
})
