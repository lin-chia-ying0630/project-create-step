// @vitest-environment jsdom
import { createApp, h, nextTick, ref } from 'vue'
import { afterEach, describe, expect, it } from 'vitest'
import CodeDefinitionSelect from './CodeDefinitionSelect.vue'
import type { CodeDefinitionOption } from '../types/codeDefinition'

afterEach(() => {
  document.body.innerHTML = ''
})

describe('CodeDefinitionSelect', () => {
  it('非同步選項尚未載入時顯示狀態，載入後可正常切換', async () => {
    const host = document.createElement('div')
    document.body.appendChild(host)
    const modelValue = ref('1')
    const options = ref<CodeDefinitionOption[]>([])
    const loading = ref(true)
    const app = createApp({
      setup() {
        return () =>
          h(CodeDefinitionSelect, {
            modelValue: modelValue.value,
            label: '客戶類型',
            options: options.value,
            loading: loading.value,
            'onUpdate:modelValue': (value: string) => {
              modelValue.value = value
            },
          })
      },
    })
    app.mount(host)

    const select = host.querySelector('select') as HTMLSelectElement
    expect(select.disabled).toBe(true)
    expect(select.textContent).toContain('選項載入中…')

    options.value = [
      {
        code: '1',
        description: '自然人',
        descriptionEn: 'PERSON',
        classificationCode: null,
        classificationDescription: null,
        breakdownCode: null,
        breakdownDescription: null,
        natureOfWork: null,
        sourceVersion: '1.0',
      },
      {
        code: '2',
        description: '公司',
        descriptionEn: 'ORGANIZATION',
        classificationCode: null,
        classificationDescription: null,
        breakdownCode: null,
        breakdownDescription: null,
        natureOfWork: null,
        sourceVersion: '1.0',
      },
    ]
    loading.value = false
    await nextTick()

    expect(select.disabled).toBe(false)
    expect(select.value).toBe('1')
    expect(Array.from(select.options).map((option) => option.text)).toEqual([
      '1｜自然人',
      '2｜公司',
    ])

    select.value = '2'
    select.dispatchEvent(new Event('change'))
    await nextTick()
    expect(modelValue.value).toBe('2')
    app.unmount()
  })
})
