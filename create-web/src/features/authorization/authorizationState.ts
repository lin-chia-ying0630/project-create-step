import { reactive } from 'vue'
import { authorizationApi } from './api/authorizationApi'
import type { CurrentAuthorization } from './api/authorizationApi'

export const authorizationState = reactive<{
  current: CurrentAuthorization | null
  loading: boolean
}>({ current: null, loading: false })

let loadingRequest: Promise<CurrentAuthorization> | null = null

/** 共用目前登入者授權快取，避免 route guard 與版型重複呼叫 API。 */
export function loadCurrentAuthorization() {
  if (authorizationState.current) return Promise.resolve(authorizationState.current)
  if (loadingRequest) return loadingRequest
  authorizationState.loading = true
  loadingRequest = authorizationApi
    .current()
    .then((value) => (authorizationState.current = value))
    .finally(() => {
      authorizationState.loading = false
      loadingRequest = null
    })
  return loadingRequest
}

/** 判斷目前使用者是否具有指定 route 的畫面授權。 */
export function canUseRoute(routeName: string) {
  return authorizationState.current?.routeNames.includes(routeName) ?? false
}
