<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import type { ReviewDetail } from '../types/review'

const props = defineProps<{
  detail: ReviewDetail | null
  comment: string
  loading: boolean
}>()

const emit = defineEmits<{
  close: []
  approve: []
  reject: []
  'update:comment': [value: string]
}>()

const dialog = ref<HTMLDialogElement | null>(null)

/** 將快照節點限制為可逐欄比較的 JSON object。 */
function asObject(value: unknown): Record<string, unknown> | null {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return null
  return value as Record<string, unknown>
}

/** 比較前先統一空值與物件鍵順序，避免把無實質差異標成異動。 */
function comparableValue(value: unknown): unknown {
  if (value === null || value === undefined || value === '') return null
  if (Array.isArray(value)) return value.map((item) => comparableValue(item))
  if (typeof value === 'object') {
    return Object.fromEntries(
      Object.entries(value as Record<string, unknown>)
        .sort(([left], [right]) => left.localeCompare(right))
        .map(([key, item]) => [key, comparableValue(item)]),
    )
  }
  return value
}

/** 判斷覆核欄位是否有實質差異，供表格以較深樣式標示。 */
function isChanged(before: unknown, after: unknown): boolean {
  return JSON.stringify(comparableValue(before)) !== JSON.stringify(comparableValue(after))
}

/** 所有覆核功能共用 before／after；舊平面 payload 視為異動後快照。 */
const snapshotRows = computed(() => {
  if (!props.detail) return []
  const payload = props.detail.payload
  const before = asObject(payload.before)
  const after = asObject(payload.after)
  const hasSnapshotEnvelope = before !== null || after !== null
  const beforeSnapshot = before ?? {}
  const afterSnapshot = after ?? (hasSnapshotEnvelope ? {} : payload)
  return Array.from(new Set([...Object.keys(beforeSnapshot), ...Object.keys(afterSnapshot)])).map(
    (key) => ({
      key,
      before: beforeSnapshot[key],
      after: afterSnapshot[key],
      changed: isChanged(beforeSnapshot[key], afterSnapshot[key]),
    }),
  )
})

/** 欄位中文只採用後端依資料庫欄位與所屬業務類型產生的 metadata。 */
function displayFieldName(key: string): string {
  return props.detail?.fieldLabels?.[key] ?? key
}

/** 遞迴套用後端欄位名稱及資料庫代碼中文，巢狀快照也不維護前端對照。 */
function localizedValue(value: unknown, fieldName = ''): unknown {
  if (value === null || value === undefined) return value
  if (Array.isArray(value)) return value.map((item) => localizedValue(item))
  if (typeof value === 'object') {
    return Object.fromEntries(
      Object.entries(value as Record<string, unknown>).map(([key, item]) => [
        displayFieldName(key),
        localizedValue(item, key),
      ]),
    )
  }
  const description = props.detail?.fieldValueLabels?.[fieldName]?.[String(value)]
  return description ? `${String(value)}｜${description}` : value
}

/** 將空值、物件及動態代碼轉為覆核人可閱讀的內容。 */
function displayValue(value: unknown, fieldName: string): string {
  if (value === null || value === undefined || value === '') return '—'
  const localized = localizedValue(value, fieldName)
  return typeof localized === 'object' ? JSON.stringify(localized, null, 2) : String(localized)
}

/** 明細載入完成後開啟同一個原生 modal；清除選取時同步關閉。 */
watch(
  () => props.detail,
  async (detail) => {
    await nextTick()
    if (detail && dialog.value && !dialog.value.open) {
      if (typeof dialog.value.showModal === 'function') dialog.value.showModal()
      else dialog.value.setAttribute('open', '')
    } else if (!detail && dialog.value?.open) {
      dialog.value.close()
    }
  },
  { immediate: true },
)

/** 關閉視窗並由工作台清除目前案件。 */
function closeDialog() {
  if (dialog.value?.open && typeof dialog.value.close === 'function') dialog.value.close()
  else dialog.value?.removeAttribute('open')
  emit('close')
}
</script>

<template>
  <dialog
    ref="dialog"
    class="review-dialog review-snapshot-dialog"
    aria-labelledby="review-snapshot-dialog-title"
    @cancel.prevent="closeDialog"
  >
    <div v-if="detail" class="dialog-content">
      <header class="dialog-header">
        <div>
          <p class="eyebrow">覆核內容</p>
          <h3 id="review-snapshot-dialog-title">{{ detail.operationDescription }}</h3>
          <small>{{ detail.reviewId }}</small>
        </div>
        <button type="button" class="dialog-close" aria-label="關閉覆核視窗" @click="closeDialog">
          ×
        </button>
      </header>

      <div class="data-table-scope review-snapshot-table-scope">
        <table class="data-table review-snapshot-table">
          <thead>
            <tr>
              <th>欄位</th>
              <th>異動前</th>
              <th>異動後</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in snapshotRows" :key="row.key">
              <th scope="row">{{ displayFieldName(row.key) }}</th>
              <td :class="{ 'review-value-changed': row.changed }">
                <pre>{{ displayValue(row.before, row.key) }}</pre>
              </td>
              <td :class="{ 'review-value-changed': row.changed }">
                <pre>{{ displayValue(row.after, row.key) }}</pre>
              </td>
            </tr>
            <tr v-if="!snapshotRows.length">
              <td colspan="3">此案件沒有可顯示的快照欄位。</td>
            </tr>
          </tbody>
        </table>
      </div>

      <label class="section-gap"
        >覆核意見<textarea
          :value="comment"
          maxlength="500"
          rows="4"
          @input="emit('update:comment', ($event.target as HTMLTextAreaElement).value)"
        />
      </label>
      <div class="form-actions review-actions">
        <button
          type="button"
          class="secondary-button reject-button"
          :disabled="loading || !comment.trim()"
          @click="emit('reject')"
        >
          退回
        </button>
        <button type="button" class="primary-button" :disabled="loading" @click="emit('approve')">
          核准並套用
        </button>
      </div>
    </div>
  </dialog>
</template>
