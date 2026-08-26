<script setup lang="ts">
import type { CodeDefinitionOption } from '../types/codeDefinition'
import FormField from './FormField.vue'

withDefaults(
  defineProps<{
    modelValue: string
    label: string
    options: CodeDefinitionOption[]
    required?: boolean
    disabled?: boolean
    loading?: boolean
    placeholder?: string
    emptyPlaceholder?: string
  }>(),
  {
    required: false,
    disabled: false,
    loading: false,
    placeholder: '請選擇',
    emptyPlaceholder: '目前沒有可用選項',
  },
)

const emit = defineEmits<{ 'update:modelValue': [value: string] }>()

/** 回傳資料庫代碼值；中文只用於顯示，不另外保存到表單資料。 */
function updateValue(event: Event) {
  emit('update:modelValue', (event.target as HTMLSelectElement).value)
}
</script>

<template>
  <FormField :label="label" :required="required">
    <select
      :value="modelValue"
      :required="required"
      :disabled="disabled || loading || options.length === 0"
      :aria-busy="loading"
      @change="updateValue"
    >
      <option v-if="options.length === 0" value="" disabled>
        {{ loading ? '選項載入中…' : emptyPlaceholder }}
      </option>
      <option v-else-if="!modelValue" value="" disabled>{{ placeholder }}</option>
      <option v-for="option in options" :key="option.code" :value="option.code">
        {{ option.code }}｜{{ option.description }}
      </option>
    </select>
  </FormField>
</template>
