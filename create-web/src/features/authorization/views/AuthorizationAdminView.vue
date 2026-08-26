<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import StatusMessage from '../../../shared/components/StatusMessage.vue'
import { authorizationApi } from '../api/authorizationApi'
import type { RoleAuthorization, ScreenOption, UserAuthorization } from '../api/authorizationApi'

type AuthorizationDialogMode = 'create-user' | 'user-roles' | 'role-screens'

const users = ref<UserAuthorization[]>([])
const roles = ref<RoleAuthorization[]>([])
const screens = ref<ScreenOption[]>([])
const dialog = ref<HTMLDialogElement | null>(null)
const dialogMode = ref<AuthorizationDialogMode | null>(null)
const selectedUser = ref<UserAuthorization | null>(null)
const selectedRoleCode = ref('')
const draftRoleCodes = ref<string[]>([])
const draftScreenCodes = ref<string[]>([])
const newUser = reactive({ userId: '', userName: '' })
const message = ref('')
const pageError = ref('')
const dialogError = ref('')

const selectedRole = computed(() =>
  roles.value.find((role) => role.roleCode === selectedRoleCode.value),
)
const dialogTitle = computed(() => {
  if (dialogMode.value === 'create-user') return '新增使用者'
  if (dialogMode.value === 'user-roles') return `設定角色：${selectedUser.value?.userName ?? ''}`
  return '角色畫面權限'
})

/** 載入授權管理清單及彈窗選項，所有顯示名稱沿用後端契約。 */
async function load() {
  pageError.value = ''
  try {
    ;[users.value, roles.value, screens.value] = await Promise.all([
      authorizationApi.users(),
      authorizationApi.roles(),
      authorizationApi.screens(),
    ])
  } catch (caught) {
    pageError.value = caught instanceof Error ? caught.message : '授權資料載入失敗'
  }
}

/** 開啟新增使用者彈窗並清除上次輸入。 */
async function openCreateUser() {
  dialogMode.value = 'create-user'
  newUser.userId = ''
  newUser.userName = ''
  await showDialog()
}

/** 開啟使用者角色彈窗，以副本編輯避免取消時污染清單。 */
async function openUserRoles(user: UserAuthorization) {
  dialogMode.value = 'user-roles'
  selectedUser.value = user
  draftRoleCodes.value = [...user.roleCodes]
  await showDialog()
}

/** 開啟角色畫面權限彈窗，預設帶入第一個角色。 */
async function openRoleScreens() {
  dialogMode.value = 'role-screens'
  selectedRoleCode.value = roles.value[0]?.roleCode ?? ''
  syncDraftScreens()
  await showDialog()
}

/** 顯示共用授權彈窗並清除彈窗內錯誤。 */
async function showDialog() {
  dialogError.value = ''
  await nextTick()
  dialog.value?.showModal()
}

/** 依目前角色重新建立畫面權限副本。 */
function syncDraftScreens() {
  draftScreenCodes.value = [...(selectedRole.value?.screenCodes ?? [])]
}

/** 關閉共用彈窗並清除暫存目標。 */
function closeDialog() {
  dialog.value?.close()
  dialogMode.value = null
  selectedUser.value = null
  dialogError.value = ''
}

/** 依彈窗模式儲存新增使用者、使用者角色或角色畫面權限。 */
async function submitDialog() {
  dialogError.value = ''
  message.value = ''
  try {
    if (dialogMode.value === 'create-user') {
      await authorizationApi.createUser(newUser.userId.trim(), newUser.userName.trim())
      message.value = '使用者建立成功。'
    } else if (dialogMode.value === 'user-roles' && selectedUser.value) {
      await authorizationApi.assignRoles(selectedUser.value.userId, draftRoleCodes.value)
      message.value = '使用者角色更新成功。'
    } else if (dialogMode.value === 'role-screens' && selectedRole.value) {
      await authorizationApi.assignScreens(selectedRole.value.roleCode, draftScreenCodes.value)
      message.value = '角色畫面權限更新成功。'
    }
    closeDialog()
    await load()
  } catch (caught) {
    dialogError.value = caught instanceof Error ? caught.message : '授權資料儲存失敗'
  }
}

onMounted(load)
</script>

<template>
  <section class="content-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">AUTHORIZATION</p>
        <h2>使用者角色與畫面授權</h2>
        <p>主頁集中管理使用者清單，角色及畫面權限由彈跳視窗設定。</p>
      </div>
    </header>

    <article class="panel">
      <div class="panel-title authorization-list-title">
        <div>
          <h3>使用者授權清單</h3>
          <p>共 {{ users.length }} 筆</p>
        </div>
        <div class="header-actions">
          <button type="button" class="secondary-button" @click="openRoleScreens">
            角色畫面權限
          </button>
          <button type="button" class="primary-button" @click="openCreateUser">新增使用者</button>
        </div>
      </div>
      <div class="data-table-scope">
        <table class="data-table">
          <thead>
            <tr>
              <th>操作</th>
              <th>SSO 使用者 ID</th>
              <th>使用者姓名</th>
              <th>狀態</th>
              <th>目前角色</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="user in users" :key="user.userId">
              <td>
                <button type="button" class="secondary-button" @click="openUserRoles(user)">
                  設定角色
                </button>
              </td>
              <td>{{ user.userId }}</td>
              <td>{{ user.userName }}</td>
              <td>{{ user.active ? '啟用' : '停用' }}</td>
              <td>
                {{
                  user.roleCodes
                    .map(
                      (code) => roles.find((role) => role.roleCode === code)?.roleNameZhTw ?? code,
                    )
                    .join('、') || '尚未指派'
                }}
              </td>
            </tr>
            <tr v-if="!users.length">
              <td colspan="5">目前沒有使用者授權資料。</td>
            </tr>
          </tbody>
        </table>
      </div>
    </article>

    <dialog ref="dialog" class="review-dialog authorization-dialog" @cancel="closeDialog">
      <article v-if="dialogMode" class="dialog-content">
        <header class="dialog-header">
          <div>
            <p class="eyebrow">AUTHORIZATION</p>
            <h3>{{ dialogTitle }}</h3>
          </div>
          <button type="button" class="dialog-close" aria-label="關閉" @click="closeDialog">
            ×
          </button>
        </header>
        <form class="authorization-form" @submit.prevent="submitDialog">
          <template v-if="dialogMode === 'create-user'">
            <label>SSO 使用者 ID<input v-model="newUser.userId" maxlength="100" required /></label>
            <label>使用者姓名<input v-model="newUser.userName" maxlength="100" required /></label>
          </template>

          <fieldset v-else-if="dialogMode === 'user-roles'" class="option-fieldset">
            <legend>選擇使用者角色</legend>
            <label v-for="role in roles" :key="role.roleCode" class="option-card">
              <input v-model="draftRoleCodes" type="checkbox" :value="role.roleCode" />
              <span>{{ role.roleNameZhTw }}</span>
            </label>
          </fieldset>

          <template v-else-if="dialogMode === 'role-screens'">
            <label>
              角色
              <select v-model="selectedRoleCode" @change="syncDraftScreens">
                <option v-for="role in roles" :key="role.roleCode" :value="role.roleCode">
                  {{ role.roleNameZhTw }}
                </option>
              </select>
            </label>
            <fieldset class="option-fieldset">
              <legend>選擇可使用畫面</legend>
              <label v-for="screen in screens" :key="screen.screenCode" class="option-card">
                <input v-model="draftScreenCodes" type="checkbox" :value="screen.screenCode" />
                <span>{{ screen.screenNameZhTw }}</span>
              </label>
            </fieldset>
          </template>

          <StatusMessage :message="dialogError" type="error" />
          <div class="form-actions">
            <button type="button" class="secondary-button" @click="closeDialog">取消</button>
            <button type="submit" class="primary-button">儲存</button>
          </div>
        </form>
      </article>
    </dialog>

    <StatusMessage :message="message" type="success" />
    <StatusMessage :message="pageError" type="error" />
  </section>
</template>

<style scoped>
.authorization-list-title,
.authorization-list-title > div,
.header-actions,
.form-actions {
  display: flex;
  align-items: center;
  gap: 0.75rem;
}
.authorization-list-title {
  justify-content: space-between;
}
.authorization-list-title > div {
  align-items: baseline;
}
.authorization-list-title p {
  margin: 0;
}
.authorization-form {
  display: grid;
  gap: 1rem;
}
.option-fieldset {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0.75rem;
  margin: 0;
  padding: 0;
  border: 0;
}
.option-fieldset legend {
  grid-column: 1 / -1;
  margin-bottom: 0.5rem;
  font-weight: 700;
}
.option-card {
  display: flex;
  align-items: center;
  gap: 0.625rem;
  min-height: 48px;
  padding: 0.75rem;
  border: 1px solid var(--border-color, #d5dee8);
  border-radius: 6px;
}
.form-actions {
  justify-content: flex-end;
}
@media (max-width: 640px) {
  .authorization-list-title,
  .header-actions {
    align-items: stretch;
    flex-direction: column;
  }
  .option-fieldset {
    grid-template-columns: 1fr;
  }
}
</style>
