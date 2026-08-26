<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import QueryListPanels from '../../../shared/components/QueryListPanels.vue'
import SingleQueryForm from '../../../shared/components/SingleQueryForm.vue'
import StatusMessage from '../../../shared/components/StatusMessage.vue'
import { authorizationState, loadCurrentAuthorization } from '../authorizationState'
import { authorizationApi } from '../api/authorizationApi'
import type { ReviewerOption, UserAuthorization } from '../api/authorizationApi'

type ReviewerDialogMode = 'create' | 'edit' | 'delete'

const reviewers = ref<ReviewerOption[]>([])
const users = ref<UserAuthorization[]>([])
const query = ref('')
const loading = ref(false)
const dialog = ref<HTMLDialogElement | null>(null)
const dialogMode = ref<ReviewerDialogMode | null>(null)
const form = reactive({ userId: '', userName: '' })
const pageMessage = ref('')
const pageError = ref('')
const dialogError = ref('')

const canManage = computed(() => authorizationState.current?.roleCodes.includes('ADMIN') ?? false)
const availableUsers = computed(() =>
  users.value.filter(
    (user) =>
      user.active &&
      user.userId !== authorizationState.current?.userId &&
      !user.roleCodes.includes('REVIEWER'),
  ),
)
const dialogTitle = computed(() => {
  if (dialogMode.value === 'create') return '新增覆核人員'
  if (dialogMode.value === 'edit') return '修改覆核人員'
  return '刪除覆核人員'
})

/** 依使用者 ID 或姓名查詢覆核人員；後端固定排除目前登入者。 */
async function loadReviewers() {
  loading.value = true
  pageError.value = ''
  try {
    reviewers.value = await authorizationApi.reviewers(query.value)
  } catch (caught) {
    pageError.value = caught instanceof Error ? caught.message : '覆核人員載入失敗'
  } finally {
    loading.value = false
  }
}

/** 載入可加入覆核角色的既有使用者，排除本人及已是覆核人員者。 */
async function loadAvailableUsers() {
  if (!canManage.value) return
  try {
    users.value = await authorizationApi.users()
  } catch (caught) {
    pageError.value = caught instanceof Error ? caught.message : '可選使用者載入失敗'
  }
}

/** 清除查詢條件並重新載入完整清單。 */
async function clearQuery() {
  query.value = ''
  await loadReviewers()
}

/** 開啟新增、修改或刪除共用彈窗，修改與刪除會帶入既有資料。 */
async function openDialog(mode: ReviewerDialogMode, reviewer?: ReviewerOption) {
  dialogMode.value = mode
  form.userId = reviewer?.userId ?? ''
  form.userName = reviewer?.userName ?? ''
  dialogError.value = ''
  await nextTick()
  dialog.value?.showModal()
}

/** 關閉彈窗並清除暫存表單，避免下次操作沿用舊值。 */
function closeDialog() {
  dialog.value?.close()
  dialogMode.value = null
  form.userId = ''
  form.userName = ''
  dialogError.value = ''
}

/** 依彈窗模式新增、修改或刪除覆核人員，成功後刷新清單。 */
async function submitDialog() {
  if (!dialogMode.value) return
  dialogError.value = ''
  pageMessage.value = ''
  try {
    if (dialogMode.value === 'create') {
      await authorizationApi.createReviewer({ userId: form.userId.trim() })
      pageMessage.value = '覆核人員建立成功。'
    } else if (dialogMode.value === 'edit') {
      await authorizationApi.updateReviewer(form.userId, { userName: form.userName.trim() })
      pageMessage.value = '覆核人員修改成功。'
    } else {
      await authorizationApi.deleteReviewer(form.userId)
      pageMessage.value = '覆核人員刪除成功。'
    }
    closeDialog()
    await Promise.all([loadReviewers(), loadAvailableUsers()])
  } catch (caught) {
    dialogError.value = caught instanceof Error ? caught.message : '覆核人員異動失敗'
  }
}

onMounted(async () => {
  await loadCurrentAuthorization()
  await Promise.all([loadReviewers(), loadAvailableUsers()])
})
</script>

<template>
  <section class="content-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">REVIEWER DIRECTORY</p>
        <h2>覆核人員清單</h2>
        <p>查詢及維護其他覆核人員；目前登入者不會出現在清單，也不能異動自己。</p>
      </div>
    </header>

    <QueryListPanels>
      <template #query>
        <SingleQueryForm
          v-model="query"
          button-label="查詢覆核人員"
          field-label="使用者 ID 或人員姓名"
          description="可輸入完整或部分使用者 ID、姓名；留白查詢全部其他覆核人員。"
          :loading="loading"
          @submit="loadReviewers"
          @clear="clearQuery"
        />
      </template>
      <template #list>
        <div class="panel-title reviewer-list-title">
          <div>
            <h3>覆核人員查詢結果</h3>
            <p>共 {{ reviewers.length }} 筆</p>
          </div>
          <button
            v-if="canManage"
            type="button"
            class="primary-button"
            @click="openDialog('create')"
          >
            新增覆核人員
          </button>
        </div>
        <div class="data-table-scope">
          <table class="data-table">
            <thead>
              <tr>
                <th v-if="canManage">操作</th>
                <th>使用者 ID</th>
                <th>人員姓名</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in reviewers" :key="item.userId">
                <td v-if="canManage" class="table-actions">
                  <button type="button" class="secondary-button" @click="openDialog('edit', item)">
                    修改
                  </button>
                  <button
                    type="button"
                    class="secondary-button danger-button"
                    @click="openDialog('delete', item)"
                  >
                    刪除
                  </button>
                </td>
                <td>{{ item.userId }}</td>
                <td>{{ item.userName }}</td>
              </tr>
              <tr v-if="!reviewers.length">
                <td :colspan="canManage ? 3 : 2">目前沒有符合條件的其他覆核人員。</td>
              </tr>
            </tbody>
          </table>
        </div>
      </template>
    </QueryListPanels>

    <dialog ref="dialog" class="review-dialog reviewer-dialog" @cancel="closeDialog">
      <article v-if="dialogMode" class="dialog-content">
        <header class="dialog-header">
          <div>
            <p class="eyebrow">REVIEWER DIRECTORY</p>
            <h3>{{ dialogTitle }}</h3>
          </div>
          <button type="button" class="dialog-close" aria-label="關閉" @click="closeDialog">
            ×
          </button>
        </header>
        <form class="reviewer-form" @submit.prevent="submitDialog">
          <fieldset :disabled="dialogMode === 'delete'">
            <label v-if="dialogMode === 'create'">
              SSO 使用者 ID
              <select
                v-model="form.userId"
                required
                @change="
                  form.userName =
                    availableUsers.find((user) => user.userId === form.userId)?.userName ?? ''
                "
              >
                <option value="" disabled>請選擇既有使用者</option>
                <option v-for="user in availableUsers" :key="user.userId" :value="user.userId">
                  {{ user.userId }}｜{{ user.userName }}
                </option>
              </select>
            </label>
            <label v-else>SSO 使用者 ID<input v-model="form.userId" readonly /></label>
            <label>
              人員姓名
              <input
                v-model="form.userName"
                maxlength="100"
                required
                :readonly="dialogMode === 'create'"
              />
            </label>
          </fieldset>
          <p v-if="dialogMode === 'delete'" class="field-hint">
            刪除後只會移除「覆核人員」角色，使用者帳號及其他角色仍會保留。
          </p>
          <StatusMessage :message="dialogError" type="error" />
          <div class="form-actions">
            <button type="button" class="secondary-button" @click="closeDialog">取消</button>
            <button type="submit" class="primary-button">
              {{ dialogMode === 'delete' ? '確認刪除' : '儲存' }}
            </button>
          </div>
        </form>
      </article>
    </dialog>

    <StatusMessage :message="pageMessage" type="success" />
    <StatusMessage :message="pageError" type="error" />
  </section>
</template>

<style scoped>
.reviewer-list-title,
.reviewer-list-title > div,
.table-actions,
.form-actions {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}
.reviewer-list-title {
  justify-content: space-between;
}
.reviewer-list-title > div {
  align-items: baseline;
}
.reviewer-list-title p {
  margin: 0;
}
.table-actions {
  white-space: nowrap;
}
.reviewer-form fieldset {
  display: grid;
  gap: 1rem;
  margin: 0;
  padding: 0;
  border: 0;
}
.form-actions {
  justify-content: flex-end;
  margin-top: 1rem;
}
@media (max-width: 640px) {
  .reviewer-list-title {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
