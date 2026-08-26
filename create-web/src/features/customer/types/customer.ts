import type { PageResult } from '../../../shared/types/common'

/** 客戶建檔 feature 的 transport contract。 */
export type CustomerIdentityType =
  | 'NATIONAL_ID'
  | 'RESIDENT_CERTIFICATE'
  | 'PASSPORT'
  | 'BUSINESS_REGISTRATION_NO'

export type AddressRegionCode = 'TAIWAN' | 'FOREIGN'

export interface CreateCustomerRequest {
  customerTypeCode: '1' | '2'
  identityTypeCode: CustomerIdentityType
  identityNo: string
  customerName: string
  genderCode: string | null
  birthDate: string | null
  establishmentDate: string | null
  responsiblePersonName: string | null
  industryCode: string | null
  organizationTypeCode: string | null
  nationalityCode: string
  residencyCountryCode: string
  registeredPhone: string
  contactPhone: string
  companyPhone: string
  mobilePhone: string
  email: string
  registeredAddressRegionCode: AddressRegionCode
  registeredPostalCode: string
  registeredAddress: string
  addressRegionCode: AddressRegionCode
  postalCode: string
  contactAddress: string
  companyAddressRegionCode: AddressRegionCode
  companyPostalCode: string
  companyAddress: string
  occupationCode: string
  sourceOfFundsCode: string
  insurancePurposeCode: string
  consentVersion: string
}
export interface CustomerResult {
  customerId: string
  customerTypeCode: string
  identityTypeCode: string
  maskedIdentityNo: string
  customerName: string
  genderCode: string | null
  birthDate: string | null
  maskedRegisteredPhone: string | null
  maskedContactPhone: string | null
  maskedCompanyPhone: string | null
  maskedMobilePhone: string | null
  maskedEmail: string
  recordStatus: string
  recordVersion: number
}
export interface CustomerSummary {
  customerId: string
  customerTypeCode: string
  customerName: string
  nationalityCode: string
  recordStatus: string
  createdBy: string
  createdAt: string
  updatedBy: string
  updatedAt: string
  reviewerId: string | null
  reviewedAt: string | null
}
export type CustomerPage = PageResult<CustomerSummary>
export interface CustomerEditDetail {
  customerId: string
  recordVersion: number
  customer: CreateCustomerRequest
}
export interface UpdateCustomerRequest {
  recordVersion: number
  customer: CreateCustomerRequest
}
export interface DeleteCustomerRequest {
  recordVersion: number
}
