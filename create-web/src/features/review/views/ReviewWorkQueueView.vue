<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import PageNavigator from '../../../shared/components/PageNavigator.vue'
import QueryListPanels from '../../../shared/components/QueryListPanels.vue'
import SingleQueryForm from '../../../shared/components/SingleQueryForm.vue'
import SortableTableHeader from '../../../shared/components/SortableTableHeader.vue'
import StatusMessage from '../../../shared/components/StatusMessage.vue'
import { sqlFieldMetadataApi } from '../../../shared/api/sqlFieldMetadataApi'
import { createEmptyPageResult } from '../../../shared/utils/pagination'
import { reviewApi } from '../api/reviewApi'
import ReviewOperationTabs from '../components/ReviewOperationTabs.vue'
import type { ReviewDetail, ReviewPageResult } from '../types/review'

const reviewPage = ref<ReviewPageResult>(createEmptyPageResult())
const selected = ref<ReviewDetail | null>(null)
const detailPanel = ref<HTMLElement | null>(null)
const selectedOperation = ref('')
const queryInput = ref('')
const appliedQuery = ref('')
const comment = ref('')
const loading = ref(false)
const message = ref<string | null>(null)
const error = ref<string | null>(null)
const sortField = ref('reviewId')
const sortDirection = ref<'asc' | 'desc'>('asc')
const fieldLabels = ref<Record<string, string>>({})

/** 客戶修改覆核以逐欄前後快照呈現，不讓覆核人員閱讀原始 JSON。 */
const updateSnapshotRows = computed(() => {
  if (selected.value?.operationType !== 'CUSTOMER_UPDATE') return []
  const before = selected.value.payload.before as Record<string, unknown> | undefined
  const after = selected.value.payload.after as Record<string, unknown> | undefined
  if (!before || !after) return []
  return Array.from(new Set([...Object.keys(before), ...Object.keys(after)])).map((key) => ({
    key,
    before: before[key],
    after: after[key],
  }))
})

/** 客戶建立只呈現實際有值欄位；新版 before／after 與舊版平面快照共用此呈現契約。 */
const createSnapshotRows = computed(() => {
  if (selected.value?.operationType !== 'CUSTOMER_CREATE') return []
  const after = selected.value.payload.after
  const snapshot =
    after && typeof after === 'object' ? (after as Record<string, unknown>) : selected.value.payload
  return Object.entries(snapshot)
    .filter(([, value]) => value !== null && value !== undefined && value !== '')
    .map(([key, value]) => ({ key, value }))
})

/** 客戶刪除顯示送審時完整快照，欄位中文沿用後端 metadata。 */
const deleteSnapshotRows = computed(() => {
  if (selected.value?.operationType !== 'CUSTOMER_DELETE') return []
  const before = selected.value.payload.before
  if (!before || typeof before !== 'object') return []
  return Object.entries(before as Record<string, unknown>)
    .filter(([, value]) => value !== null && value !== undefined && value !== '')
    .map(([key, value]) => ({ key, value }))
})

let refreshSequence = 0
let refreshController: AbortController | null = null

/** 載入待覆核案件並重設已失效的明細選取。 */
async function refresh(page = reviewPage.value.page) {
  const sequence = ++refreshSequence
  refreshController?.abort()
  refreshController = new AbortController()
  loading.value = true
  error.value = null
  try {
    reviewPage.value = await reviewApi.findPending(
      page,
      reviewPage.value.pageSize,
      `${sortField.value},${sortDirection.value}`,
      appliedQuery.value,
      selectedOperation.value,
      refreshController.signal,
    )
    if (sequence !== refreshSequence) return
    if (
      selected.value &&
      !reviewPage.value.items.some((item) => item.reviewId === selected.value?.reviewId)
    ) {
      selected.value = null
    }
  } catch (e) {
    if (sequence !== refreshSequence) return
    error.value = e instanceof Error ? e.message : '覆核待辦載入失敗'
  } finally {
    if (sequence === refreshSequence) loading.value = false
  }
}

/** 切換覆核功能分類時由後端重新計數與分頁，不只過濾目前畫面的一頁。 */
function changeOperation(value: string | number) {
  const nextOperation = String(value)
  if (selectedOperation.value === nextOperation) return
  selectedOperation.value = nextOperation
  selected.value = null
  void refresh(1)
}

/** 套用完整識別值並由第一頁查詢相關待覆核案件。 */
function search() {
  appliedQuery.value = queryInput.value.trim()
  void refresh(1)
}

/** 清除查詢條件並回復全部待覆核案件。 */
function clearSearch() {
  queryInput.value = ''
  appliedQuery.value = ''
  void refresh(1)
}

/** 變更共用每頁筆數後回到第一頁，避免頁碼落在新範圍之外。 */
function changePageSize(pageSize: number) {
  reviewPage.value.pageSize = pageSize
  void refresh(1)
}

/** 共用排序表頭切換前三欄後，重新向後端取得排序完成的待覆核清單。 */
function changeSort(field: string, direction: 'asc' | 'desc') {
  sortField.value = field
  sortDirection.value = direction
  void refresh(1)
}

/** 取得待覆核 payload，畫面以一格一欄呈現。 */
async function openDetail(reviewId: string) {
  loading.value = true
  error.value = null
  try {
    selected.value = await reviewApi.findById(reviewId)
    comment.value = ''
    await nextTick()
    detailPanel.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  } catch (e) {
    error.value = e instanceof Error ? e.message : '覆核明細載入失敗'
  } finally {
    loading.value = false
  }
}

/** 使用後端設定對照顯示代碼中文；巢狀快照亦使用相同契約遞迴轉換。 */
function displayValue(value: unknown, fieldName = ''): string {
  if (value === null || value === undefined || value === '') return '—'
  if (Array.isArray(value))
    return JSON.stringify(
      value.map((item) => localizedValue(item)),
      null,
      2,
    )
  if (typeof value === 'object') return JSON.stringify(localizedValue(value), null, 2)
  const description = selected.value?.fieldValueLabels?.[fieldName]?.[String(value)]
  if (description) return `${String(value)}｜${description}`
  return String(value)
}

/** 遞迴套用後端設定值對照，避免 before／after JSON 退回顯示技術代碼。 */
function localizedValue(value: unknown, fieldName = ''): unknown {
  if (value === null || value === undefined) return value
  if (Array.isArray(value)) return value.map((item) => localizedValue(item))
  if (typeof value === 'object') {
    return Object.fromEntries(
      Object.entries(value as Record<string, unknown>).map(([key, item]) => [
        key,
        localizedValue(item, key),
      ]),
    )
  }
  const description = selected.value?.fieldValueLabels?.[fieldName]?.[String(value)]
  return description ? `${String(value)}｜${description}` : value
}

/** 以後端資料字典將 API 欄位名轉成中文；缺漏時保留原名以便追查。 */
function displayFieldName(key: string): string {
  if (selected.value?.operationType === 'CUSTOMER_CREATE' && key === 'contactAddress')
    return '歷史地址快照（舊欄位）'
  if (selected.value?.operationType === 'CUSTOMER_CREATE' && key === 'postalCode')
    return '歷史地址郵遞區號（舊欄位）'
  return selected.value?.fieldLabels?.[key] ?? fieldLabels.value[key] ?? key
}

/** 載入全系統欄位中文名稱，不在前端建立欄位對照常數。 */
async function loadFieldMetadata() {
  try {
    const metadata = await sqlFieldMetadataApi.findAll()
    fieldLabels.value = Object.fromEntries(
      metadata.map((field) => [field.apiFieldName, field.description]),
    )
  } catch (e) {
    error.value = e instanceof Error ? e.message : '欄位中文名稱載入失敗'
  }
}

/** 核准案件後重新讀取待辦，正式異動只由後端交易執行。 */
async function approve() {
  if (!selected.value) return
  loading.value = true
  error.value = null
  try {
    await reviewApi.approve(selected.value.reviewId, comment.value.trim())
    message.value = `覆核案件 ${selected.value.reviewId} 已核准並套用。`
    selected.value = null
    await refresh()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '覆核核准失敗'
  } finally {
    loading.value = false
  }
}

/** 退回案件後釋放待審鎖，正式資料維持不變。 */
async function reject() {
  if (!selected.value || !comment.value.trim()) return
  loading.value = true
  error.value = null
  try {
    await reviewApi.reject(selected.value.reviewId, comment.value.trim())
    message.value = `覆核案件 ${selected.value.reviewId} 已退回。`
    selected.value = null
    await refresh()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '覆核退回失敗'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  void Promise.all([refresh(), loadFieldMetadata()])
})
</script>

<template>
  <section class="content-page review-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">MAKER-CHECKER</p>
        <h2>新契約覆核工作台</h2>
        <p>所有資料異動須由不同人員核准後才寫入正式資料。</p>
      </div>
      <span class="status-chip">待覆核 {{ reviewPage.totalItems }} 件</span>
    </header>

    <ReviewOperationTabs :model-value="selectedOperation" @update:model-value="changeOperation" />

    <QueryListPanels>
      <template #query>
        <SingleQueryForm
          v-model="queryInput"
          button-label="查詢覆核案件"
          description="可輸入完整客戶 ID、要保書號碼或正式保單號碼；留白查詢全部待覆核案件"
          :loading="loading"
          @submit="search"
          @clear="clearSearch"
        />
      </template>

      <template #list>
        <div class="panel-title responsive-split-row">
          <h3>待覆核案件</h3>
          <button class="secondary-button" :disabled="loading" @click="refresh()">重新整理</button>
        </div>
        <div class="data-table-scope">
          <table class="data-table">
            <thead>
              <tr>
                <th>操作</th>
                <SortableTableHeader
                  field="reviewId"
                  label="覆核編號"
                  :active-field="sortField"
                  :direction="sortDirection"
                  @sort="changeSort"
                />
                <SortableTableHeader
                  field="operationType"
                  label="功能"
                  :active-field="sortField"
                  :direction="sortDirection"
                  @sort="changeSort"
                />
                <SortableTableHeader
                  field="businessKey"
                  label="業務鍵"
                  :active-field="sortField"
                  :direction="sortDirection"
                  @sort="changeSort"
                />
                <th>送審人</th>
                <th>送審時間</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in reviewPage.items" :key="item.reviewId">
                <td>
                  <button class="secondary-button" @click="openDetail(item.reviewId)">覆核</button>
                </td>
                <td>{{ item.reviewId }}</td>
                <td>{{ item.operationDescription }}</td>
                <td>{{ item.businessKey }}</td>
                <td>{{ item.makerId }}</td>
                <td>{{ item.submittedAt }}</td>
              </tr>
              <tr v-if="!loading && !reviewPage.items.length">
                <td colspan="6">目前沒有待覆核案件。</td>
              </tr>
            </tbody>
          </table>
        </div>
        <PageNavigator
          v-if="reviewPage.totalPages > 0"
          :model-value="reviewPage.page - 1"
          :total="reviewPage.totalPages"
          :page-size="reviewPage.pageSize"
          prefix="待覆核案件"
          @update:model-value="refresh($event + 1)"
          @update:page-size="changePageSize"
        />
      </template>
    </QueryListPanels>

    <article v-if="selected" ref="detailPanel" class="panel section-gap review-detail-panel">
      <div class="panel-title">
        <div>
          <p class="eyebrow">覆核內容</p>
          <h3>{{ selected.operationDescription }}</h3>
        </div>
        <small>{{ selected.reviewId }}</small>
      </div>
      <div v-if="selected.operationType === 'CUSTOMER_UPDATE'" class="data-table-scope">
        <table class="data-table">
          <thead>
            <tr>
              <th>欄位</th>
              <th>異動前</th>
              <th>異動後</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in updateSnapshotRows" :key="row.key">
              <th scope="row">{{ displayFieldName(row.key) }}</th>
              <td>{{ displayValue(row.before, row.key) }}</td>
              <td>{{ displayValue(row.after, row.key) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <dl v-else-if="selected.operationType === 'CUSTOMER_CREATE'" class="review-field-grid">
        <div v-for="row in createSnapshotRows" :key="row.key">
          <dt>{{ displayFieldName(row.key) }}</dt>
          <dd>
            <pre>{{ displayValue(row.value, row.key) }}</pre>
          </dd>
        </div>
      </dl>
      <dl v-else-if="selected.operationType === 'CUSTOMER_DELETE'" class="review-field-grid">
        <div v-for="row in deleteSnapshotRows" :key="row.key">
          <dt>{{ displayFieldName(row.key) }}</dt>
          <dd>
            <pre>{{ displayValue(row.value, row.key) }}</pre>
          </dd>
        </div>
      </dl>
      <dl v-else class="review-field-grid">
        <div v-for="(value, key) in selected.payload" :key="key">
          <dt>{{ displayFieldName(String(key)) }}</dt>
          <dd>
            <pre>{{ displayValue(value, String(key)) }}</pre>
          </dd>
        </div>
      </dl>
      <label class="section-gap"
        >覆核意見<textarea v-model.trim="comment" maxlength="500" rows="4" />
      </label>
      <div class="form-actions review-actions">
        <button
          class="secondary-button reject-button"
          :disabled="loading || !comment"
          @click="reject"
        >
          退回
        </button>
        <button class="primary-button" :disabled="loading" @click="approve">核准並套用</button>
      </div>
    </article>
    <StatusMessage :message="message" type="success" />
    <StatusMessage :message="error" type="error" />
  </section>
</template>
