import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  test: {
    // Playwright e2e 使用獨立 runner；Vitest 只載入 src 內的單元測試。
    include: ['src/**/*.test.ts'],
  },
})
