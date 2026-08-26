import { afterEach, describe, expect, it, vi } from 'vitest'
import { get, jsonRequest } from './apiClient'

describe('apiClient', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('後端回傳非 JSON 錯誤頁時顯示繁中服務訊息', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response('<html>Bad Gateway</html>', {
          status: 502,
          headers: { 'Content-Type': 'text/html' },
        }),
      ),
    )

    await expect(get('/api/example')).rejects.toMatchObject({
      errorCode: 'SYS-9001',
      message: '服務暫時無法使用，請稍後重試',
      status: 502,
    })
  })

  it('瀏覽器拒絕建立請求時不洩漏底層英文例外', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('The string did not match')))

    await expect(get('/api/example')).rejects.toMatchObject({
      errorCode: 'SYS-9001',
      message: '服務暫時無法使用，請稍後重試',
      status: 0,
    })
  })

  it('後端業務錯誤維持 ResponseBodyDto 的錯誤契約', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        Response.json(
          {
            success: false,
            message: null,
            errorCode: 'TEST-0001',
            errorMessage: '測試錯誤',
            data: null,
          },
          { status: 422 },
        ),
      ),
    )

    await expect(get('/api/example')).rejects.toMatchObject({
      errorCode: 'TEST-0001',
      message: '測試錯誤',
      status: 422,
    })
  })

  it('JSON request 統一序列化 body 並保留額外追蹤 header', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      Response.json({
        success: true,
        successCode: 'TEST-2001',
        message: '成功',
        errorCode: null,
        errorMessage: null,
        data: { id: 'result-01' },
      }),
    )
    vi.stubGlobal('fetch', fetchMock)

    await expect(
      jsonRequest('/api/example', 'POST', { name: '測試' }, { 'X-Request-ID': 'request-01' }),
    ).resolves.toEqual({ id: 'result-01' })

    expect(fetchMock).toHaveBeenCalledWith(
      '/api/example',
      expect.objectContaining({
        method: 'POST',
        credentials: 'same-origin',
        headers: {
          'Content-Type': 'application/json',
          'X-Request-ID': 'request-01',
        },
        body: JSON.stringify({ name: '測試' }),
      }),
    )
  })
})
