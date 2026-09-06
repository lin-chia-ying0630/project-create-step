<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import PageNavigator from '../../../shared/components/PageNavigator.vue'
import QueryListPanels from '../../../shared/components/QueryListPanels.vue'
import SingleQueryForm from '../../../shared/components/SingleQueryForm.vue'
import SortableTableHeader from '../../../shared/components/SortableTableHeader.vue'
import StatusMessage from '../../../shared/components/StatusMessage.vue'
import ReviewAssigneeAutocomplete from '../../../shared/components/ReviewAssigneeAutocomplete.vue'
import { createEmptyPageResult } from '../../../shared/utils/pagination'
import {
  authorizationState,
  loadCurrentAuthorization,
} from '../../authorization/authorizationState'
import { reviewApi } from '../api/reviewApi'
import ReviewOperationTabs from '../components/ReviewOperationTabs.vue'
import ReviewSnapshotDialog from '../components/ReviewSnapshotDialog.vue'
import type { ReviewAssigneeOption, ReviewDetail, ReviewPageResult } from '../types/review'

const reviewPage = ref<ReviewPageResult>(createEmptyPageResult())
const selected = ref<ReviewDetail | null>(null)
const selectedOperation = ref('')
const queryInput = ref('')
const appliedQuery = ref('')
const comment = ref('')
const loading = ref(false)
const message = ref<string | null>(null)
const error = ref<string | null>(null)
const sortField = ref('reviewId')
const sortDirection = ref<'asc' | 'desc'>('asc')
const assignmentManagement = ref(false)
const transferDialog = ref<HTMLDialogElement | null>(null)
const transferReviewId = ref('')
const reassignedReviewerId = ref('')
const canManageAssignments = computed(
  () => authorizationState.current?.roleCodes.includes('ADMIN') ?? false,
)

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
      assignmentManagement.value ? 'all' : 'assigned',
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

/** ADMIN 在本人待辦與獨立轉派管理清單間切換，不改變 Reviewer 的個人待辦契約。 */
function toggleAssignmentManagement() {
  assignmentManagement.value = !assignmentManagement.value
  selected.value = null
  void refresh(1)
}

/** 開啟指定待審案件的轉派視窗。 */
async function openTransfer(reviewId: string) {
  transferReviewId.value = reviewId
  reassignedReviewerId.value = ''
  await nextTick()
  transferDialog.value?.showModal()
}

/** 關閉轉派視窗並清除尚未送出的指派資料。 */
function closeTransfer() {
  transferDialog.value?.close()
  transferReviewId.value = ''
  reassignedReviewerId.value = ''
}

/** 由案件 API 排除原 Maker 後查詢有效轉派候選人。 */
function loadReassignmentCandidates(
  query: string,
  signal: AbortSignal,
): Promise<ReviewAssigneeOption[]> {
  return reviewApi.assigneeOptions(transferReviewId.value, query, signal)
}

/** 送出 ADMIN 轉派並重新載入全部待審指派清單。 */
async function confirmTransfer() {
  if (!transferReviewId.value || !reassignedReviewerId.value) return
  loading.value = true
  error.value = null
  try {
    await reviewApi.reassign(transferReviewId.value, reassignedReviewerId.value)
    message.value = `覆核案件 ${transferReviewId.value} 已轉派。`
    closeTransfer()
    await refresh(1)
  } catch (caught) {
    error.value = caught instanceof Error ? caught.message : '覆核案件轉派失敗'
  } finally {
    loading.value = false
  }
}

/** 取得待覆核 payload 後，由單一共用快照 modal 呈現。 */
async function openDetail(reviewId: string) {
  loading.value = true
  error.value = null
  try {
    selected.value = await reviewApi.findById(reviewId)
    comment.value = ''
  } catch (e) {
    error.value = e instanceof Error ? e.message : '覆核明細載入失敗'
  } finally {
    loading.value = false
  }
}

/** 關閉共用快照 modal 並清除覆核意見。 */
function closeDetail() {
  selected.value = null
  comment.value = ''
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

onMounted(async () => {
  await loadCurrentAuthorization()
  await refresh()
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
          <div class="form-actions">
            <button
              v-if="canManageAssignments"
              class="secondary-button"
              :disabled="loading"
              @click="toggleAssignmentManagement"
            >
              {{ assignmentManagement ? '返回我的待辦' : '轉派管理' }}
            </button>
            <button class="secondary-button" :disabled="loading" @click="refresh()">
              重新整理
            </button>
          </div>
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
                <th>指派覆核人員</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="item in reviewPage.items" :key="item.reviewId">
                <td>
                  <button
                    v-if="assignmentManagement"
                    class="secondary-button"
                    @click="openTransfer(item.reviewId)"
                  >
                    轉派
                  </button>
                  <button v-else class="secondary-button" @click="openDetail(item.reviewId)">
                    覆核
                  </button>
                </td>
                <td>{{ item.reviewId }}</td>
                <td>{{ item.operationDescription }}</td>
                <td>{{ item.businessKey }}</td>
                <td>{{ item.makerId }}</td>
                <td>{{ item.submittedAt }}</td>
                <td>{{ item.assignedReviewerId }}</td>
              </tr>
              <tr v-if="!loading && !reviewPage.items.length">
                <td colspan="7">目前沒有待覆核案件。</td>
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

    <ReviewSnapshotDialog
      v-model:comment="comment"
      :detail="selected"
      :loading="loading"
      @close="closeDetail"
      @approve="approve"
      @reject="reject"
    />
    <dialog ref="transferDialog" class="review-dialog" @cancel.prevent="closeTransfer">
      <article class="dialog-content">
        <header class="dialog-header">
          <div>
            <p class="eyebrow">REASSIGN REVIEW</p>
            <h3>轉派覆核案件</h3>
            <small>{{ transferReviewId }}</small>
          </div>
          <button
            type="button"
            class="dialog-close"
            aria-label="關閉轉派視窗"
            @click="closeTransfer"
          >
            ×
          </button>
        </header>
        <ReviewAssigneeAutocomplete
          v-model="reassignedReviewerId"
          label="新覆核人員 ID"
          :disabled="loading"
          :load-candidates="loadReassignmentCandidates"
        />
        <div class="form-actions">
          <button type="button" class="secondary-button" @click="closeTransfer">取消</button>
          <button
            type="button"
            class="primary-button"
            :disabled="loading || !reassignedReviewerId"
            @click="confirmTransfer"
          >
            確認轉派
          </button>
        </div>
      </article>
    </dialog>
    <StatusMessage :message="message" type="success" />
    <StatusMessage :message="error" type="error" />
  </section>
</template>
