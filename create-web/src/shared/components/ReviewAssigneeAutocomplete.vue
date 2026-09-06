<script setup lang="ts">
import { onBeforeUnmount, ref, watch } from 'vue'
import { reviewerDirectoryApi, type ReviewerOption } from '../api/reviewerDirectoryApi'
import FormField from './FormField.vue'

const props = withDefaults(
  defineProps<{
    modelValue: string
    disabled?: boolean
    label?: string
    loadCandidates?: (query: string, signal: AbortSignal) => Promise<ReviewerOption[]>
  }>(),
  { disabled: false, label: '覆核人員 ID', loadCandidates: undefined },
)

const emit = defineEmits<{ 'update:modelValue': [value: string] }>()
const inputText = ref('')
const options = ref<ReviewerOption[]>([])
const loading = ref(false)
const error = ref<string | null>(null)
const open = ref(false)
const inputElement = ref<HTMLInputElement | null>(null)
let debounceTimer: ReturnType<typeof setTimeout> | null = null
let controller: AbortController | null = null

/** 父層清除指派時同步清除可見文字；有效選取仍保留「ID｜姓名」。 */
watch(
  () => props.modelValue,
  (value) => {
    if (!value) inputText.value = ''
  },
)

/** 任意輸入只作搜尋，不會成為正式指派 ID，必須從有效候選清單選取。 */
function updateQuery(event: Event) {
  const target = event.target as HTMLInputElement
  inputText.value = target.value
  emit('update:modelValue', '')
  target.setCustomValidity('請從搜尋結果選擇有效覆核人員')
  options.value = []
  error.value = null
  if (debounceTimer) clearTimeout(debounceTimer)
  controller?.abort()
  debounceTimer = setTimeout(() => void search(inputText.value.trim()), 250)
}

/** 點入欄位即列出目前登入者以外的有效覆核人員。 */
function openOptions() {
  if (props.disabled) return
  open.value = true
  error.value = null
  if (!options.value.length) void search('')
}

/** 查詢由後端依啟用狀態、REVIEWER 角色與本人排除規則決定候選人。 */
async function search(query: string) {
  const requestController = new AbortController()
  controller = requestController
  loading.value = true
  open.value = true
  try {
    options.value = props.loadCandidates
      ? await props.loadCandidates(query, requestController.signal)
      : await reviewerDirectoryApi.findCandidates(query, requestController.signal)
  } catch (caught) {
    if (requestController.signal.aborted) return
    error.value = caught instanceof Error ? caught.message : '覆核人員搜尋失敗'
  } finally {
    if (!requestController.signal.aborted) loading.value = false
  }
}

/** 選取候選後只向父層回傳使用者 ID。 */
function selectOption(option: ReviewerOption) {
  emit('update:modelValue', option.userId)
  inputText.value = `${option.userId}｜${option.userName}`
  inputElement.value?.setCustomValidity('')
  options.value = []
  open.value = false
}

/** 原生搜尋清除動作同步清除正式指派值。 */
function clearSelection() {
  inputText.value = ''
  emit('update:modelValue', '')
  options.value = []
  open.value = false
  inputElement.value?.setCustomValidity('')
}

onBeforeUnmount(() => {
  if (debounceTimer) clearTimeout(debounceTimer)
  controller?.abort()
})
</script>

<template>
  <FormField :label="label" required>
    <div class="autocomplete-field">
      <input
        ref="inputElement"
        :value="inputText"
        type="search"
        autocomplete="off"
        required
        :disabled="disabled"
        placeholder="請輸入使用者 ID 或姓名"
        :aria-expanded="open"
        @focus="openOptions"
        @input="updateQuery"
        @search="clearSelection"
      />
      <div v-if="open" class="autocomplete-results" role="listbox">
        <p v-if="loading" class="autocomplete-state">搜尋中…</p>
        <button
          v-for="option in options"
          v-else
          :key="option.userId"
          type="button"
          role="option"
          @mousedown.prevent
          @click="selectOption(option)"
        >
          {{ option.userId }}｜{{ option.userName }}
        </button>
        <p v-if="!loading && !error && !options.length" class="autocomplete-state">
          查無可指派覆核人員
        </p>
        <p v-if="error" class="autocomplete-state error" role="alert">{{ error }}</p>
      </div>
    </div>
  </FormField>
</template>

<style scoped lang="scss">
.autocomplete-field {
  position: relative;
}

.autocomplete-results {
  position: absolute;
  z-index: 30;
  top: calc(100% + 4px);
  right: 0;
  left: 0;
  max-height: 280px;
  overflow-y: auto;
  border: 1px solid var(--border-color, #ccd8df);
  border-radius: 8px;
  background: #fff;
  box-shadow: 0 8px 24px rgb(25 55 70 / 16%);
}

.autocomplete-results button {
  display: block;
  width: 100%;
  min-height: 44px;
  padding: 8px 12px;
  border: 0;
  border-bottom: 1px solid #e5ecef;
  background: transparent;
  text-align: left;
}

.autocomplete-results button:hover,
.autocomplete-results button:focus-visible {
  background: #eef9f7;
}

.autocomplete-state {
  margin: 0;
  padding: 10px 12px;
}
</style>
