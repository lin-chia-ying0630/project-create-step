<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import type { Ref } from 'vue'
import { customerApi } from '../api/customerApi'
import { customerCodeDefinitionApi } from '../api/customerCodeDefinitionApi'
import { codeDefinitionApi } from '../../../shared/api/codeDefinitionApi'
import PageNavigator from '../../../shared/components/PageNavigator.vue'
import SortableTableHeader from '../../../shared/components/SortableTableHeader.vue'
import QueryListPanels from '../../../shared/components/QueryListPanels.vue'
import SingleQueryForm from '../../../shared/components/SingleQueryForm.vue'
import CodeDefinitionSelect from '../../../shared/components/CodeDefinitionSelect.vue'
import CodeDefinitionAutocomplete from '../../../shared/components/CodeDefinitionAutocomplete.vue'
import StatusMessage from '../../../shared/components/StatusMessage.vue'
import ReviewAssigneeAutocomplete from '../../../shared/components/ReviewAssigneeAutocomplete.vue'
import { sqlFieldMetadataApi } from '../../../shared/api/sqlFieldMetadataApi'
import type { CodeDefinitionOption } from '../../../shared/types/codeDefinition'
import { createEmptyPageResult } from '../../../shared/utils/pagination'
import type {
  AddressRegionCode,
  CustomerIdentityType,
  CustomerPage,
  CustomerSummary,
  CreateCustomerRequest,
} from '../types/customer'
import { prepareAddressForSubmission } from '../utils/customerAddress'
const props = withDefaults(defineProps<{ mode?: 'create' | 'query' }>(), { mode: 'create' })

type CustomerDialogMode = 'create' | 'view' | 'edit' | 'delete'
type FormFieldKey = keyof CreateCustomerRequest
type FieldControl = 'text' | 'email' | 'date' | 'code' | 'select' | 'autocomplete' | 'derived'

interface CustomerFormField {
  key: FormFieldKey
  section: 'identity' | 'contact' | 'kyc'
  control: FieldControl
  customerType: 'ALL' | 'PERSON' | 'ORGANIZATION'
  optionSource?:
    | 'customerType'
    | 'identityType'
    | 'country'
    | 'postalCode'
    | 'addressRegion'
    | 'organizationType'
    | 'sourceOfFunds'
    | 'insurancePurpose'
  wide?: boolean
}

/** 建立空白客戶資料；新增視窗每次開啟都取得乾淨且可預測的初始值。 */
function createEmptyCustomerForm() {
  return {
    customerTypeCode: '1' as '1' | '2',
    identityTypeCode: 'NATIONAL_ID' as CustomerIdentityType,
    identityNo: '',
    customerName: '',
    genderCode: '',
    birthDate: '',
    establishmentDate: '',
    responsiblePersonName: '',
    industryCode: '',
    organizationTypeCode: 'COMPANY',
    nationalityCode: 'TW',
    residencyCountryCode: 'TW',
    registeredPhone: '',
    contactPhone: '',
    companyPhone: '',
    mobilePhone: '',
    email: '',
    registeredAddressRegionCode: 'TAIWAN' as AddressRegionCode,
    registeredPostalCode: '',
    registeredAddress: '',
    addressRegionCode: 'TAIWAN' as AddressRegionCode,
    postalCode: '',
    contactAddress: '',
    companyAddressRegionCode: 'TAIWAN' as AddressRegionCode,
    companyPostalCode: '',
    companyAddress: '',
    occupationCode: '',
    sourceOfFundsCode: 'SALARY',
    insurancePurposeCode: 'PROTECTION',
    consentVersion: '2026-01',
  }
}

const form = reactive(createEmptyCustomerForm())
const consent = ref(false),
  loading = ref(false),
  codeLoading = ref(false),
  sourceOfFundsOptions = ref<CodeDefinitionOption[]>([]),
  insurancePurposeOptions = ref<CodeDefinitionOption[]>([]),
  countryOptions = ref<CodeDefinitionOption[]>([]),
  postalCodeOptions = ref<CodeDefinitionOption[]>([]),
  customerTypeOptions = ref<CodeDefinitionOption[]>([]),
  identityTypeOptions = ref<CodeDefinitionOption[]>([]),
  message = ref<string | null>(null),
  error = ref<string | null>(null)

const customerPage = ref<CustomerPage>(createEmptyPageResult<CustomerSummary>())
const assignedReviewerId = ref('')
const queryInput = ref('')
const appliedQuery = ref('')
const sortField = ref('customerId')
const sortDirection = ref<'asc' | 'desc'>('asc')
const selectedCustomer = ref<CustomerSummary | null>(null)
const dialogMode = ref<CustomerDialogMode | null>(null)
const editingCustomerId = ref<string | null>(null)
const editingRecordVersion = ref<number | null>(null)
const customerDialog = ref<HTMLDialogElement | null>(null)
const fieldLabels = ref<Record<string, string>>({})

/** 控制項種類與顯示條件屬前端互動 metadata；繁中欄名一律由後端 SQL metadata API 提供。 */
const formFieldDefinitions: CustomerFormField[] = [
  {
    key: 'customerTypeCode',
    section: 'identity',
    control: 'code',
    customerType: 'ALL',
    optionSource: 'customerType',
  },
  {
    key: 'identityTypeCode',
    section: 'identity',
    control: 'code',
    customerType: 'ALL',
    optionSource: 'identityType',
  },
  { key: 'identityNo', section: 'identity', control: 'text', customerType: 'ALL' },
  { key: 'customerName', section: 'identity', control: 'text', customerType: 'ALL' },
  { key: 'genderCode', section: 'identity', control: 'derived', customerType: 'PERSON' },
  { key: 'birthDate', section: 'identity', control: 'date', customerType: 'PERSON' },
  {
    key: 'organizationTypeCode',
    section: 'identity',
    control: 'select',
    customerType: 'ORGANIZATION',
    optionSource: 'organizationType',
  },
  {
    key: 'responsiblePersonName',
    section: 'identity',
    control: 'text',
    customerType: 'ORGANIZATION',
  },
  { key: 'establishmentDate', section: 'identity', control: 'date', customerType: 'ORGANIZATION' },
  { key: 'industryCode', section: 'identity', control: 'text', customerType: 'ORGANIZATION' },
  {
    key: 'nationalityCode',
    section: 'identity',
    control: 'code',
    customerType: 'ALL',
    optionSource: 'country',
  },
  {
    key: 'residencyCountryCode',
    section: 'identity',
    control: 'code',
    customerType: 'ALL',
    optionSource: 'country',
  },
  { key: 'email', section: 'identity', control: 'email', customerType: 'ALL' },
  {
    key: 'registeredAddressRegionCode',
    section: 'contact',
    control: 'select',
    customerType: 'PERSON',
    optionSource: 'addressRegion',
  },
  {
    key: 'registeredPostalCode',
    section: 'contact',
    control: 'code',
    customerType: 'PERSON',
    optionSource: 'postalCode',
  },
  {
    key: 'registeredAddress',
    section: 'contact',
    control: 'text',
    customerType: 'PERSON',
    wide: true,
  },
  {
    key: 'companyAddressRegionCode',
    section: 'contact',
    control: 'select',
    customerType: 'ALL',
    optionSource: 'addressRegion',
  },
  {
    key: 'companyPostalCode',
    section: 'contact',
    control: 'code',
    customerType: 'ALL',
    optionSource: 'postalCode',
  },
  { key: 'companyAddress', section: 'contact', control: 'text', customerType: 'ALL', wide: true },
  { key: 'registeredPhone', section: 'contact', control: 'text', customerType: 'PERSON' },
  { key: 'mobilePhone', section: 'contact', control: 'text', customerType: 'PERSON' },
  { key: 'companyPhone', section: 'contact', control: 'text', customerType: 'ORGANIZATION' },
  { key: 'occupationCode', section: 'kyc', control: 'autocomplete', customerType: 'ALL' },
  {
    key: 'sourceOfFundsCode',
    section: 'kyc',
    control: 'code',
    customerType: 'ALL',
    optionSource: 'sourceOfFunds',
  },
  {
    key: 'insurancePurposeCode',
    section: 'kyc',
    control: 'code',
    customerType: 'ALL',
    optionSource: 'insurancePurpose',
  },
  { key: 'consentVersion', section: 'kyc', control: 'text', customerType: 'ALL' },
]

const selectedRegisteredPostalCode = computed(() =>
  postalCodeOptions.value.find((option) => option.code === form.registeredPostalCode),
)
const selectedCompanyPostalCode = computed(() =>
  postalCodeOptions.value.find((option) => option.code === form.companyPostalCode),
)
const isTaiwanRegisteredAddress = computed(() => form.registeredAddressRegionCode === 'TAIWAN')
const isTaiwanCompanyAddress = computed(() => form.companyAddressRegionCode === 'TAIWAN')

/** 依識別文件提供輸入提示與基本格式；完整檢查碼仍由後端裁決。 */
const identityInput = computed(() => {
  switch (form.identityTypeCode) {
    case 'NATIONAL_ID':
      return { placeholder: '例：A123456789', pattern: '[A-Z][12][0-9]{8}', maxLength: 10 }
    case 'RESIDENT_CERTIFICATE':
      return {
        placeholder: '新式例：A800000014；舊式例：AB12345677',
        pattern: '(?:[A-Z][89][0-9]{8}|[A-Z][A-D][0-9]{8})',
        maxLength: 10,
      }
    case 'PASSPORT':
      return { placeholder: '請依護照輸入英文字母與數字', pattern: '[A-Z0-9]{6,20}', maxLength: 20 }
    default:
      return { placeholder: '請輸入 8 碼統一編號', pattern: '[0-9]{8}', maxLength: 8 }
  }
})

/** 依證件號碼提供性別唯讀預覽；正式寫入仍由後端重新推導。 */
const derivedGenderCode = computed(() => {
  const value = form.identityNo.toUpperCase()
  if (form.customerTypeCode !== '1' || value.length < 2) return ''
  if (form.identityTypeCode === 'NATIONAL_ID')
    return value[1] === '1' ? 'M' : value[1] === '2' ? 'F' : ''
  if (form.identityTypeCode === 'RESIDENT_CERTIFICATE') {
    return ['8', 'A', 'C'].includes(value[1]) ? 'M' : ['9', 'B', 'D'].includes(value[1]) ? 'F' : ''
  }
  return 'X'
})
const derivedGenderLabel = computed(
  () =>
    (({ M: '男性', F: '女性', X: '未指定（證件無法判定）' }) as Record<string, string>)[
      derivedGenderCode.value
    ] ?? '輸入證件號碼後自動帶入',
)

/** 由資料庫代碼定義顯示客戶類型，避免前端另建中文對照表。 */
function customerTypeLabel(code: string) {
  const option = customerTypeOptions.value.find((item) => item.code === code)
  return option ? `${option.code}｜${option.description}` : code
}

/** 依目前客戶類型與區段取得欄位，template 只使用 v-for 呈現單一欄位契約。 */
function fieldsFor(section: CustomerFormField['section']): CustomerFormField[] {
  const customerType = form.customerTypeCode === '2' ? 'ORGANIZATION' : 'PERSON'
  return formFieldDefinitions.filter(
    (field) =>
      field.section === section &&
      (field.customerType === 'ALL' || field.customerType === customerType),
  )
}

/** 欄位名稱只讀取後端 SQL metadata；缺漏時顯示繁中錯誤，不洩漏技術欄位名稱。 */
function fieldLabel(key: FormFieldKey): string {
  return fieldLabels.value[key] ?? '欄位名稱載入失敗'
}

/** 依欄位控制項取得後端代碼選項；前端不維護代碼中文副本。 */
function fieldCodeOptions(field: CustomerFormField): CodeDefinitionOption[] {
  switch (field.optionSource) {
    case 'customerType':
      return customerTypeOptions.value
    case 'identityType':
      return identityTypeOptions.value
    case 'country':
      return countryOptions.value
    case 'postalCode':
      return postalCodeOptions.value
    case 'sourceOfFunds':
      return sourceOfFundsOptions.value
    case 'insurancePurpose':
      return insurancePurposeOptions.value
    default:
      return []
  }
}

/** 地址地區與組織類型是封閉 UI 選擇，欄位中文仍由後端 metadata 決定。 */
function fieldNativeOptions(field: CustomerFormField) {
  if (field.optionSource === 'addressRegion')
    return [
      { code: 'TAIWAN', description: '臺灣' },
      { code: 'FOREIGN', description: '國外' },
    ]
  if (field.optionSource === 'organizationType')
    return [
      { code: 'COMPANY', description: '公司' },
      { code: 'BUSINESS', description: '商號／行號' },
      { code: 'NONPROFIT', description: '非營利組織' },
    ]
  return []
}

/** 依建立契約決定 HTML 必填提示；後端仍負責正式驗證。 */
function isFieldRequired(key: FormFieldKey): boolean {
  if (
    [
      'customerTypeCode',
      'identityTypeCode',
      'identityNo',
      'customerName',
      'nationalityCode',
      'residencyCountryCode',
      'email',
      'occupationCode',
      'sourceOfFundsCode',
      'insurancePurposeCode',
      'consentVersion',
    ].includes(key)
  )
    return true
  if (form.customerTypeCode === '1') return key === 'birthDate'
  return [
    'organizationTypeCode',
    'responsiblePersonName',
    'industryCode',
    'companyAddressRegionCode',
    'companyPostalCode',
    'companyAddress',
    'companyPhone',
  ].includes(key)
}

/** 查詢與刪除模式全欄唯讀；修改模式另外鎖定客戶類型與身分識別。 */
function isFieldDisabled(key: FormFieldKey): boolean {
  if (dialogMode.value === 'view' || dialogMode.value === 'delete') return true
  return (
    dialogMode.value === 'edit' &&
    ['customerTypeCode', 'identityTypeCode', 'identityNo'].includes(key)
  )
}

/** 由 v-for 控制項更新單一欄位，並集中處理會使其他欄位失效的選擇。 */
function setFormField(key: FormFieldKey, value: string) {
  Object.assign(form, { [key]: value })
  if (key === 'customerTypeCode') switchType()
  if (key === 'identityTypeCode') changeIdentityType()
  if (key === 'registeredAddressRegionCode') changeAddressRegion('registeredPostalCode')
  if (key === 'companyAddressRegionCode') changeAddressRegion('companyPostalCode')
}

/** 將原生 input 事件轉成 metadata 欄位更新，證件號碼另做大寫英數正規化。 */
function updateInputField(field: CustomerFormField, event: Event) {
  const input = event.target
  if (!(input instanceof HTMLInputElement)) return
  const value =
    field.key === 'identityNo'
      ? input.value.replace(/[^A-Za-z0-9]/g, '').toUpperCase()
      : input.value
  setFormField(field.key, value)
}

/** 將原生 select 事件轉成 metadata 欄位更新。 */
function updateSelectField(field: CustomerFormField, event: Event) {
  const select = event.target
  if (!(select instanceof HTMLSelectElement)) return
  setFormField(field.key, select.value)
}

/** 國外地址使用自由文字郵遞區號；臺灣地址才使用後端郵遞區號代碼選單。 */
function usesCodeSelect(field: CustomerFormField): boolean {
  if (field.control !== 'code') return false
  if (field.key === 'registeredPostalCode') return isTaiwanRegisteredAddress.value
  if (field.key === 'companyPostalCode') return isTaiwanCompanyAddress.value
  return true
}

/** 將欄位 metadata 控制項轉成原生 input type。 */
function inputType(field: CustomerFormField): string {
  if (field.control === 'date') return 'date'
  if (field.control === 'email') return 'email'
  return 'text'
}

/** 統一套用既有後端欄位容量，避免 v-for 控制項各自散落長度。 */
function inputMaxLength(field: CustomerFormField): number | undefined {
  if (field.key === 'identityNo') return identityInput.value.maxLength
  if (field.key === 'customerName' || field.key === 'responsiblePersonName') return 100
  if (field.key === 'email') return 254
  if (field.key.includes('Address')) return 300
  if (field.key.includes('Phone')) return 30
  if (field.key.includes('PostalCode')) return 10
  if (field.key === 'industryCode' || field.key === 'consentVersion') return 32
  return undefined
}

/** 地址欄位失焦時依對應地區執行既有基本格式提示。 */
function validateConfiguredAddress(field: CustomerFormField, event: Event) {
  if (field.key === 'registeredAddress')
    validateAddressInput(event, form.registeredAddressRegionCode)
  if (field.key === 'companyAddress') validateAddressInput(event, form.companyAddressRegionCode)
}

/** 共用視窗依模式顯示一致標題，避免新增、查詢、修改、刪除各建一套 modal。 */
const dialogTitle = computed(() => {
  if (dialogMode.value === 'create') return '新增客戶資料'
  if (dialogMode.value === 'edit') return `修改客戶 ${editingCustomerId.value ?? ''}`
  if (dialogMode.value === 'delete') return `刪除客戶 ${editingCustomerId.value ?? ''}`
  return `查詢客戶 ${editingCustomerId.value ?? ''}`
})

/** 每次新增前清空所有欄位，避免沿用上一次查詢或修改的客戶資料。 */
function resetForm() {
  Object.assign(form, createEmptyCustomerForm())
  consent.value = false
  assignedReviewerId.value = ''
}

/** 從完整明細回填共用視窗，將 nullable API 欄位正規化為可顯示字串。 */
function applyCustomerDetail(detail: Awaited<ReturnType<typeof customerApi.findDetail>>) {
  Object.assign(form, createEmptyCustomerForm(), detail.customer, {
    genderCode: detail.customer.genderCode ?? '',
    birthDate: detail.customer.birthDate ?? '',
    establishmentDate: detail.customer.establishmentDate ?? '',
    responsiblePersonName: detail.customer.responsiblePersonName ?? '',
    industryCode: detail.customer.industryCode ?? '',
    organizationTypeCode: detail.customer.organizationTypeCode ?? 'COMPANY',
    registeredPhone: detail.customer.registeredPhone ?? '',
    contactPhone: '',
    companyPhone: detail.customer.companyPhone ?? '',
    mobilePhone: detail.customer.mobilePhone ?? '',
    registeredAddressRegionCode: detail.customer.registeredAddressRegionCode ?? 'TAIWAN',
    registeredPostalCode: detail.customer.registeredPostalCode ?? '',
    registeredAddress: detail.customer.registeredAddress ?? '',
    addressRegionCode: 'TAIWAN',
    postalCode: '',
    contactAddress: '',
    companyAddressRegionCode: detail.customer.companyAddressRegionCode ?? 'TAIWAN',
    companyPostalCode: detail.customer.companyPostalCode ?? '',
    companyAddress: detail.customer.companyAddress ?? '',
  })
  editingCustomerId.value = detail.customerId
  editingRecordVersion.value = detail.recordVersion
  consent.value = true
}

/** 載入 API 欄位對應的繁中名稱，供同一彈窗所有模式使用。 */
async function loadFieldMetadata() {
  const metadata = await sqlFieldMetadataApi.findAll()
  fieldLabels.value = Object.fromEntries(
    metadata.map((field) => [field.apiFieldName, field.description]),
  )
}

/** 個別載入一組權威代碼；單組失敗不得清空其他已成功的下拉選項。 */
async function loadCodeOptions(
  label: string,
  loader: () => Promise<CodeDefinitionOption[]>,
  target: Ref<CodeDefinitionOption[]>,
): Promise<string | null> {
  try {
    target.value = await loader()
    return null
  } catch (e) {
    target.value = []
    const reason = e instanceof Error ? e.message : '載入失敗'
    return `${label}：${reason}`
  }
}

/** 平行載入客戶建檔使用的 KYC、國家與郵遞區號，並保留各組獨立成功結果。 */
async function loadKycCodeDefinitions() {
  codeLoading.value = true
  error.value = null
  const failures = await Promise.all([
    loadCodeOptions(
      '資金來源',
      () => customerCodeDefinitionApi.findSourcesOfFunds(),
      sourceOfFundsOptions,
    ),
    loadCodeOptions(
      '投保目的',
      () => customerCodeDefinitionApi.findInsurancePurposes(),
      insurancePurposeOptions,
    ),
    loadCodeOptions(
      '國籍／居住國家',
      () => codeDefinitionApi.findActiveOptions('common', 'country_code'),
      countryOptions,
    ),
    loadCodeOptions(
      '郵遞區號',
      () => codeDefinitionApi.findActiveOptions('customer-contact', 'postal_code3'),
      postalCodeOptions,
    ),
    loadCodeOptions(
      '客戶類型',
      () => codeDefinitionApi.findActiveOptions('customer-master', 'customer_type_code'),
      customerTypeOptions,
    ),
    loadCodeOptions(
      '身分文件類型',
      () => codeDefinitionApi.findActiveOptions('customer-master', 'identity_type_code'),
      identityTypeOptions,
    ),
  ])
  const failureMessages = failures.filter((failure): failure is string => failure !== null)
  if (failureMessages.length > 0) error.value = `部分代碼載入失敗：${failureMessages.join('；')}`
  codeLoading.value = false
}
function switchType() {
  form.identityNo = ''
  if (form.customerTypeCode === '2') {
    form.identityTypeCode = 'BUSINESS_REGISTRATION_NO'
    form.genderCode = ''
    form.birthDate = ''
    form.occupationCode = ''
  } else {
    form.identityTypeCode = 'NATIONAL_ID'
    form.organizationTypeCode = 'COMPANY'
    form.responsiblePersonName = ''
    form.industryCode = ''
    form.establishmentDate = ''
    form.occupationCode = ''
  }
}

/** 識別文件變更時清除舊號碼，避免沿用不相容格式。 */
function changeIdentityType() {
  form.identityNo = ''
  message.value = null
  error.value = null
}

/** 日期選取完成後收回輸入焦點，讓瀏覽器原生日期面板立即收合。 */
function collapseDatePicker(event: Event) {
  const input = event.target as HTMLInputElement
  input.blur()
}

/** 地址失焦時先提示臺灣路街／巷弄／村里與門牌格式，後端仍會再次驗證。 */
function validateAddressInput(event: Event, regionCode: AddressRegionCode) {
  const input = event.target as HTMLInputElement
  const normalized = input.value.trim()
  const taiwan = regionCode === 'TAIWAN'
  const valid = taiwan
    ? /[路街巷弄村里鄰庄]/.test(normalized) && /[0-9０-９]+之?[0-9０-９]*號/.test(normalized)
    : normalized.length >= 5
  input.setCustomValidity(
    valid
      ? ''
      : taiwan
        ? '請輸入臺灣地區路街／巷弄／村里及門牌號碼，例如：忠孝東路一段1號'
        : '請輸入完整國外地址，至少 5 個字元',
  )
}

/** 切換地址地區時清除不適用的臺灣郵遞區號與行政區選擇。 */
function changeAddressRegion(
  postalField: 'registeredPostalCode' | 'postalCode' | 'companyPostalCode',
) {
  form[postalField] = ''
  message.value = null
  error.value = null
}
async function submit() {
  loading.value = true
  message.value = null
  error.value = null
  try {
    const naturalPerson = form.customerTypeCode === '1'
    if (naturalPerson) {
      if (![form.registeredPhone, form.mobilePhone].some((phone) => phone.trim()))
        throw new Error('戶籍電話或手機至少填寫一項')
      if (![form.registeredAddress, form.companyAddress].some((address) => address.trim()))
        throw new Error('戶籍地址或公司地址至少填寫一項')
    } else {
      if (!form.companyPhone.trim()) throw new Error('公司行號須填寫公司電話')
      if (!form.companyAddress.trim()) throw new Error('公司行號須填寫公司地址')
    }
    const payload = {
      ...form,
      registeredAddress: naturalPerson
        ? prepareAddressForSubmission(
            form.registeredAddress,
            form.registeredAddressRegionCode,
            Boolean(selectedRegisteredPostalCode.value),
          )
        : '',
      contactAddress: '',
      companyAddress: prepareAddressForSubmission(
        form.companyAddress,
        form.companyAddressRegionCode,
        Boolean(selectedCompanyPostalCode.value),
      ),
      registeredPhone: naturalPerson ? form.registeredPhone : '',
      contactPhone: '',
      companyPhone: naturalPerson ? '' : form.companyPhone,
      mobilePhone: naturalPerson ? form.mobilePhone : '',
      genderCode: form.customerTypeCode === '1' ? derivedGenderCode.value : null,
      birthDate: form.customerTypeCode === '1' ? form.birthDate : null,
      establishmentDate:
        form.customerTypeCode === '2' && form.establishmentDate ? form.establishmentDate : null,
      responsiblePersonName: form.customerTypeCode === '2' ? form.responsiblePersonName : null,
      industryCode: form.customerTypeCode === '2' ? form.industryCode : null,
      organizationTypeCode: form.customerTypeCode === '2' ? form.organizationTypeCode : null,
    }
    const result = editingCustomerId.value
      ? await customerApi.update(
          editingCustomerId.value,
          {
            recordVersion: editingRecordVersion.value ?? 0,
            customer: payload,
          },
          assignedReviewerId.value,
        )
      : await customerApi.create(payload, assignedReviewerId.value)
    message.value = `客戶${editingCustomerId.value ? '修改' : '建立'}已送覆核，覆核編號：${result.reviewId}`
    closeCustomer()
    await loadCustomers(1)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '客戶資料送審失敗'
  } finally {
    loading.value = false
  }
}

/** 從同一視窗送出邏輯刪除覆核，核准前清單狀態不變。 */
async function submitDelete() {
  if (!editingCustomerId.value || editingRecordVersion.value === null) return
  loading.value = true
  error.value = null
  try {
    const result = await customerApi.delete(
      editingCustomerId.value,
      {
        recordVersion: editingRecordVersion.value,
      },
      assignedReviewerId.value,
    )
    message.value = `客戶刪除已送覆核，覆核編號：${result.reviewId}`
    closeCustomer()
    await loadCustomers(1)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '客戶刪除送審失敗'
  } finally {
    loading.value = false
  }
}

/** 以共用後端分頁規格取得客戶摘要，不載入證件、聯絡方式或地址。 */
async function loadCustomers(page = customerPage.value.page) {
  try {
    customerPage.value = await customerApi.findPage(
      appliedQuery.value,
      page,
      customerPage.value.pageSize,
      `${sortField.value},${sortDirection.value}`,
    )
  } catch (e) {
    error.value = e instanceof Error ? e.message : '客戶清單載入失敗'
  }
}

/** 套用完整客戶 ID 或姓名查詢值並回到第一頁。 */
function searchCustomers() {
  appliedQuery.value = queryInput.value.trim()
  void loadCustomers(1)
}

/** 清除客戶查詢值並回復完整客戶清單。 */
function clearCustomerSearch() {
  queryInput.value = ''
  appliedQuery.value = ''
  void loadCustomers(1)
}

/** 切換前三個資料欄位排序後回到第一頁。 */
function changeSort(field: string, direction: 'asc' | 'desc') {
  sortField.value = field
  sortDirection.value = direction
  void loadCustomers(1)
}

/** 變更共用每頁筆數後回到第一頁。 */
function changePageSize(pageSize: number) {
  customerPage.value.pageSize = pageSize
  void loadCustomers(1)
}

/** 以空白內容開啟新增模式，與查詢、修改、刪除共用同一視窗。 */
async function openCreate() {
  resetForm()
  selectedCustomer.value = null
  editingCustomerId.value = null
  editingRecordVersion.value = null
  dialogMode.value = 'create'
  await nextTick()
  customerDialog.value?.showModal()
}

/** 查詢完整明細後，以指定模式開啟同一視窗；修改只允許目前既有的自然人契約。 */
async function openCustomer(item: CustomerSummary, mode: 'view' | 'edit' | 'delete') {
  if (mode === 'edit' && item.customerTypeCode !== '1') return
  loading.value = true
  error.value = null
  try {
    const detail =
      mode === 'edit'
        ? await customerApi.findEditDetail(item.customerId)
        : await customerApi.findDetail(item.customerId)
    applyCustomerDetail(detail)
    selectedCustomer.value = item
    dialogMode.value = mode
    await nextTick()
    customerDialog.value?.showModal()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '客戶完整資料載入失敗'
  } finally {
    loading.value = false
  }
}

/** 離開修改模式並清除識別欄位，避免誤將既有客戶當成新建資料送出。 */
function cancelEdit() {
  closeCustomer()
}

/** 關閉客戶摘要明細視窗。 */
function closeCustomer() {
  customerDialog.value?.close()
  selectedCustomer.value = null
  dialogMode.value = null
  editingCustomerId.value = null
  editingRecordVersion.value = null
  resetForm()
}

/** 依目前 route 模式只載入畫面實際使用的資料，避免查詢與建立互相預載。 */
onMounted(() => Promise.all([loadKycCodeDefinitions(), loadFieldMetadata(), loadCustomers(1)]))
</script>
<template>
  <section class="content-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">{{ props.mode === 'query' ? 'CUSTOMER LOOKUP' : 'CUSTOMER 360' }}</p>
        <h2 v-if="props.mode === 'query'">客戶資料查詢</h2>
        <h2 v-else>
          {{ form.customerTypeCode === '1' ? '自然人客戶調整' : '公司／行號客戶建立' }}
        </h2>
        <p>
          {{
            props.mode === 'query'
              ? '查詢客戶主檔摘要、狀態與新增、修改、覆核紀錄。'
              : form.customerTypeCode === '1'
                ? '建立自然人身分、聯絡方式與個人 KYC 資料。'
                : '建立法人或商號的統一編號、負責人、聯絡方式與法人 KYC 資料。'
          }}
        </p>
      </div>
      <span v-if="props.mode === 'create'" class="status-chip">{{
        form.customerTypeCode === '1' ? '自然人' : '公司／行號'
      }}</span>
    </header>
    <div v-if="props.mode === 'create'" class="form-actions customer-create-action">
      <button type="button" class="primary-button" @click="openCreate">新增客戶資料</button>
    </div>
    <QueryListPanels v-if="props.mode === 'query' || props.mode === 'create'">
      <template #query>
        <SingleQueryForm
          v-model="queryInput"
          button-label="查詢客戶資料"
          :description="
            props.mode === 'create'
              ? '先查詢既有自然人客戶並帶入修改；留白顯示全部客戶'
              : '可輸入完整客戶 ID 或客戶姓名／名稱；留白查詢全部客戶'
          "
          :loading="loading"
          @submit="searchCustomers"
          @clear="clearCustomerSearch"
        />
      </template>
      <template #list>
        <div class="panel-title responsive-split-row">
          <h3>客戶資料清單</h3>
          <span>共 {{ customerPage.totalItems }} 筆</span>
        </div>
        <div class="data-table-scope">
          <table class="data-table">
            <thead>
              <tr>
                <th>操作</th>
                <SortableTableHeader
                  field="customerId"
                  label="客戶 ID"
                  :active-field="sortField"
                  :direction="sortDirection"
                  @sort="changeSort"
                />
                <SortableTableHeader
                  field="customerTypeCode"
                  label="客戶類型"
                  :active-field="sortField"
                  :direction="sortDirection"
                  @sort="changeSort"
                />
                <SortableTableHeader
                  field="customerName"
                  label="姓名／名稱"
                  :active-field="sortField"
                  :direction="sortDirection"
                  @sort="changeSort"
                />
                <th>國籍</th>
                <th>狀態</th>
                <th>新增人員</th>
                <th>建立時間</th>
                <th>修改人員</th>
                <th>修改時間</th>
                <th>覆核人員</th>
                <th>覆核時間</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in customerPage.items" :key="item.customerId">
                <td>
                  <button
                    v-if="props.mode === 'query'"
                    type="button"
                    class="secondary-button"
                    @click="openCustomer(item, 'view')"
                  >
                    查看
                  </button>
                  <template v-else>
                    <button
                      type="button"
                      class="secondary-button"
                      :disabled="item.customerTypeCode !== '1' || item.recordStatus !== 'ACTIVE'"
                      @click="openCustomer(item, 'edit')"
                    >
                      修改
                    </button>
                    <button
                      type="button"
                      class="secondary-button reject-button"
                      :disabled="item.recordStatus !== 'ACTIVE'"
                      @click="openCustomer(item, 'delete')"
                    >
                      刪除
                    </button>
                  </template>
                </td>
                <td>{{ item.customerId }}</td>
                <td>{{ customerTypeLabel(item.customerTypeCode) }}</td>
                <td>{{ item.customerName }}</td>
                <td>{{ item.nationalityCode }}</td>
                <td>{{ item.recordStatus }}</td>
                <td>{{ item.createdBy }}</td>
                <td>{{ item.createdAt }}</td>
                <td>{{ item.updatedBy }}</td>
                <td>{{ item.updatedAt }}</td>
                <td>{{ item.reviewerId || '尚未覆核' }}</td>
                <td>{{ item.reviewedAt || '尚未覆核' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <PageNavigator
          v-if="customerPage.totalPages > 0"
          :model-value="customerPage.page - 1"
          :total="customerPage.totalPages"
          :page-size="customerPage.pageSize"
          prefix="客戶資料清單"
          @update:model-value="loadCustomers($event + 1)"
          @update:page-size="changePageSize"
        />
      </template>
    </QueryListPanels>
    <dialog ref="customerDialog" class="review-dialog customer-data-dialog" @cancel="closeCustomer">
      <article v-if="dialogMode" class="dialog-content">
        <header class="dialog-header">
          <div>
            <p class="eyebrow">CUSTOMER DATA</p>
            <h3>{{ dialogTitle }}</h3>
            <small v-if="selectedCustomer">
              {{ selectedCustomer.recordStatus }}／版本 {{ editingRecordVersion }}
            </small>
          </div>
          <button
            type="button"
            class="dialog-close"
            aria-label="關閉客戶資料視窗"
            @click="closeCustomer"
          >
            ×
          </button>
        </header>
        <form
          class="customer-dialog-form"
          @submit.prevent="dialogMode === 'delete' ? submitDelete() : submit()"
        >
          <fieldset :disabled="dialogMode === 'view' || dialogMode === 'delete'">
            <div class="panel-title">
              <h4>身分與基本資料</h4>
              <small>＊為必填欄位</small>
            </div>
            <div class="field-grid">
              <template v-for="field in fieldsFor('identity')" :key="field.key">
                <CodeDefinitionSelect
                  v-if="usesCodeSelect(field)"
                  :model-value="String(form[field.key] ?? '')"
                  :label="fieldLabel(field.key)"
                  :options="fieldCodeOptions(field)"
                  :loading="codeLoading"
                  :disabled="isFieldDisabled(field.key)"
                  :required="isFieldRequired(field.key)"
                  @update:model-value="setFormField(field.key, String($event))"
                />
                <label v-else-if="field.control === 'select'" :class="{ 'wide-field': field.wide }">
                  {{ fieldLabel(field.key) }}{{ isFieldRequired(field.key) ? '＊' : '' }}
                  <select
                    :value="String(form[field.key] ?? '')"
                    :disabled="isFieldDisabled(field.key)"
                    :required="isFieldRequired(field.key)"
                    @change="updateSelectField(field, $event)"
                  >
                    <option
                      v-for="option in fieldNativeOptions(field)"
                      :key="option.code"
                      :value="option.code"
                    >
                      {{ option.code }}｜{{ option.description }}
                    </option>
                  </select>
                </label>
                <label v-else :class="{ 'wide-field': field.wide }">
                  {{ fieldLabel(field.key) }}{{ isFieldRequired(field.key) ? '＊' : '' }}
                  <input
                    :value="
                      field.control === 'derived'
                        ? derivedGenderLabel
                        : String(form[field.key] ?? '')
                    "
                    :type="inputType(field)"
                    :maxlength="inputMaxLength(field)"
                    :pattern="field.key === 'identityNo' ? identityInput.pattern : undefined"
                    :placeholder="
                      field.key === 'identityNo' ? identityInput.placeholder : undefined
                    "
                    :readonly="field.control === 'derived' || isFieldDisabled(field.key)"
                    :required="isFieldRequired(field.key)"
                    autocomplete="off"
                    @input="updateInputField(field, $event)"
                    @change="field.control === 'date' && collapseDatePicker($event)"
                  />
                </label>
              </template>
            </div>
            <div class="panel-title section-gap"><h4>地址與聯絡方式</h4></div>
            <div class="field-grid">
              <template v-for="field in fieldsFor('contact')" :key="field.key">
                <CodeDefinitionSelect
                  v-if="usesCodeSelect(field)"
                  :model-value="String(form[field.key] ?? '')"
                  :label="fieldLabel(field.key)"
                  :options="fieldCodeOptions(field)"
                  :loading="codeLoading"
                  :disabled="isFieldDisabled(field.key)"
                  :required="isFieldRequired(field.key)"
                  @update:model-value="setFormField(field.key, String($event))"
                />
                <label v-else-if="field.control === 'select'" :class="{ 'wide-field': field.wide }">
                  {{ fieldLabel(field.key) }}{{ isFieldRequired(field.key) ? '＊' : '' }}
                  <select
                    :value="String(form[field.key] ?? '')"
                    :disabled="isFieldDisabled(field.key)"
                    :required="isFieldRequired(field.key)"
                    @change="updateSelectField(field, $event)"
                  >
                    <option
                      v-for="option in fieldNativeOptions(field)"
                      :key="option.code"
                      :value="option.code"
                    >
                      {{ option.code }}｜{{ option.description }}
                    </option>
                  </select>
                </label>
                <label v-else :class="{ 'wide-field': field.wide }">
                  {{ fieldLabel(field.key) }}{{ isFieldRequired(field.key) ? '＊' : '' }}
                  <input
                    :value="String(form[field.key] ?? '')"
                    :type="inputType(field)"
                    :maxlength="inputMaxLength(field)"
                    :readonly="isFieldDisabled(field.key)"
                    :required="isFieldRequired(field.key)"
                    autocomplete="off"
                    @input="updateInputField(field, $event)"
                    @blur="validateConfiguredAddress(field, $event)"
                  />
                </label>
              </template>
            </div>
            <p v-if="form.customerTypeCode === '1'" class="field-hint">
              戶籍電話或手機至少填寫一項；戶籍地址或公司地址至少填寫一項。
            </p>
            <div class="panel-title section-gap"><h4>KYC 基本資料</h4></div>
            <div class="field-grid">
              <template v-for="field in fieldsFor('kyc')" :key="field.key">
                <CodeDefinitionAutocomplete
                  v-if="field.control === 'autocomplete'"
                  :model-value="String(form[field.key] ?? '')"
                  code-group="customer-kyc"
                  code-field="occupation_code"
                  :label="fieldLabel(field.key)"
                  :disabled="codeLoading || isFieldDisabled(field.key)"
                  placeholder="輸入職業代碼或中文關鍵字"
                  :required="isFieldRequired(field.key)"
                  @update:model-value="setFormField(field.key, String($event))"
                />
                <CodeDefinitionSelect
                  v-else-if="usesCodeSelect(field)"
                  :model-value="String(form[field.key] ?? '')"
                  :label="fieldLabel(field.key)"
                  :options="fieldCodeOptions(field)"
                  :loading="codeLoading"
                  :disabled="isFieldDisabled(field.key)"
                  :required="isFieldRequired(field.key)"
                  @update:model-value="setFormField(field.key, String($event))"
                />
                <label v-else>
                  {{ fieldLabel(field.key) }}{{ isFieldRequired(field.key) ? '＊' : '' }}
                  <input
                    :value="String(form[field.key] ?? '')"
                    :readonly="isFieldDisabled(field.key)"
                    :required="isFieldRequired(field.key)"
                    :maxlength="inputMaxLength(field)"
                    @input="updateInputField(field, $event)"
                  />
                </label>
              </template>
            </div>
            <label v-if="dialogMode === 'create' || dialogMode === 'edit'" class="consent-row">
              <input
                v-model="consent"
                type="checkbox"
                required
              />已取得客戶個人資料蒐集、處理及利用同意
            </label>
          </fieldset>
          <p v-if="dialogMode === 'delete'" class="field-hint delete-confirmation">
            核准後客戶狀態將改為 INACTIVE；客戶資料與稽核紀錄不會被物理刪除。
          </p>
          <ReviewAssigneeAutocomplete
            v-if="dialogMode === 'create' || dialogMode === 'edit' || dialogMode === 'delete'"
            v-model="assignedReviewerId"
            :disabled="loading"
          />
          <StatusMessage :message="error" type="error" />
          <div class="form-actions">
            <button type="button" class="secondary-button" @click="cancelEdit">關閉</button>
            <button
              v-if="dialogMode === 'create' || dialogMode === 'edit'"
              class="primary-button"
              :disabled="loading || !consent || !assignedReviewerId"
            >
              {{
                loading
                  ? '處理中…'
                  : dialogMode === 'edit'
                    ? '送出客戶修改覆核'
                    : '送出客戶新增覆核'
              }}
            </button>
            <button
              v-if="dialogMode === 'delete'"
              class="secondary-button reject-button"
              :disabled="loading || !assignedReviewerId"
            >
              {{ loading ? '處理中…' : '送出客戶刪除覆核' }}
            </button>
          </div>
        </form>
      </article>
    </dialog>
    <StatusMessage :message="message" type="success" />
    <StatusMessage :message="dialogMode ? null : error" type="error" />
  </section>
</template>
