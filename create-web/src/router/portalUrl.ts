const LOCAL_NEW_CONTRACT_PORTS = new Set(['5173', '5176'])

function resolveFallbackPortalUrl(currentOrigin: string): string {
  const currentUrl = new URL(currentOrigin)
  const isLocalNewContractOrigin =
    currentUrl.protocol === 'http:' && LOCAL_NEW_CONTRACT_PORTS.has(currentUrl.port)

  if (!isLocalNewContractOrigin) return `${currentUrl.origin}/`

  currentUrl.port = '5174'
  return `${currentUrl.origin}/`
}

/** 解析未登入時的統一入口網址；本機導向 5174，公開站不得導向開發埠。 */
export function resolvePortalUrl(
  configuredPortalUrl: string | undefined,
  currentOrigin: string,
): string {
  const configured = configuredPortalUrl?.trim()
  if (!configured) return resolveFallbackPortalUrl(currentOrigin)

  try {
    const configuredUrl = new URL(configured)
    const currentUrl = new URL(currentOrigin)
    const usesInvalidPublicDevelopmentPort =
      currentUrl.protocol === 'https:' &&
      configuredUrl.hostname === currentUrl.hostname &&
      configuredUrl.port === '5174'
    return usesInvalidPublicDevelopmentPort ? `${currentUrl.origin}/` : configuredUrl.toString()
  } catch {
    return resolveFallbackPortalUrl(currentOrigin)
  }
}

/** 只有明確的未登入或權限不足才導向入口；服務暫時失敗不得形成重新導向迴圈。 */
export function shouldRedirectToPortal(status: number): boolean {
  return status === 401 || status === 403
}
