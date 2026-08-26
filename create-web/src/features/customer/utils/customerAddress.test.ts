import { describe, expect, it } from 'vitest'
import { prepareAddressForSubmission } from './customerAddress'

describe('prepareAddressForSubmission', () => {
  it('臺灣地址保留使用者輸入文字，不再前綴郵遞區號行政區', () => {
    expect(prepareAddressForSubmission(' 永福路100號 ', 'TAIWAN', true)).toBe('永福路100號')
  })

  it('已填臺灣地址但未選有效郵遞區號時拒絕送出', () => {
    expect(() => prepareAddressForSubmission('永福路100號', 'TAIWAN', false)).toThrow(
      '已填寫的臺灣地址須選擇有效郵遞區號',
    )
  })
})
