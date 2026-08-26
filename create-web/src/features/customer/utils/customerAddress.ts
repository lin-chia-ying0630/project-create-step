import type { AddressRegionCode } from '../types/customer'

/** 保留使用者輸入的地址文字；臺灣郵遞區號只負責驗證，不再重複前綴行政區。 */
export function prepareAddressForSubmission(
  value: string,
  region: AddressRegionCode,
  hasSelectedTaiwanPostalCode: boolean,
): string {
  const address = value.trim()
  if (!address) return ''
  if (region === 'TAIWAN' && !hasSelectedTaiwanPostalCode)
    throw new Error('已填寫的臺灣地址須選擇有效郵遞區號')
  return address
}
