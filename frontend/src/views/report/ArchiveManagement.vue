<script setup>
import { onMounted, ref } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { archiveApi } from '../../api/archive'
import { reportsApi } from '../../api/reports'
import PanelEmpty from '../../components/common/PanelEmpty.vue'
import ReportDetail from '../../components/report/ReportDetail.vue'
import ReportStatusTag from '../../components/report/ReportStatusTag.vue'
import { dateText, reportTypes } from '../../config/reports'
import { tableSize } from '../../stores/preferences'

const tab = ref('available')
const query = ref('')
const appliedQuery = ref('')
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const detailOpen = ref(false)
const detailLoading = ref(false)
const selected = ref(null)
let sequence = 0
let detailSequence = 0

async function load() {
  const request = ++sequence
  loading.value = true
  error.value = ''
  try {
    const result = await archiveApi.list({
      archived: tab.value === 'archived',
      query: appliedQuery.value,
      page: page.value,
      size,
    })
    if (request === sequence) {
      rows.value = result.items
      total.value = result.total
    }
  } catch (e) {
    if (request === sequence) {
      rows.value = []
      total.value = 0
      error.value = e.message
    }
  } finally {
    if (request === sequence) loading.value = false
  }
}

function search() {
  appliedQuery.value = query.value.trim()
  page.value = 1
  load()
}

async function openDetail(id) {
  const request = ++detailSequence
  detailOpen.value = true
  selected.value = null
  detailLoading.value = true
  try {
    const report = await reportsApi.detail(id)
    if (request === detailSequence) selected.value = report
  } catch (e) {
    if (request === detailSequence) ElMessage.error(e.message)
  } finally {
    if (request === detailSequence) detailLoading.value = false
  }
}

async function changeStatus(row) {
  if (saving.value) return
  const restore = row.status === 'ARCHIVED'
  const title = restore ? '恢复归档' : '归档记录'
  let reason
  try {
    const result = await ElMessageBox.prompt(
      restore ? '恢复后回到归档前的已结束状态。' : '归档会保留记录和操作日志。',
      title,
      {
        inputType: 'textarea',
        inputPlaceholder: '填写操作原因',
        inputValidator: (value) =>
          (!!value?.trim() && value.trim().length <= 500) || '请填写 1 至 500 个字符',
        confirmButtonText: restore ? '确认恢复' : '确认归档',
      },
    )
    reason = result.value.trim()
  } catch {
    return
  }
  saving.value = true
  try {
    if (restore) await archiveApi.restore(row.id, reason)
    else await archiveApi.archive(row.id, reason)
    ElMessage.success(restore ? '已恢复归档前状态' : '已归档')
    if (rows.value.length === 1 && page.value > 1) page.value--
    await load()
  } catch (e) {
    ElMessage.error(e.message)
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <header class="page-heading">
      <div>
        <h1>归档管理</h1>
        <p>归档已归还、已驳回或已撤回的记录，保留原始信息和操作历史。</p>
      </div>
    </header>
    <section class="surface data-surface" v-loading="loading">
      <el-tabs v-model="tab" @tab-change="search">
        <el-tab-pane label="可归档" name="available" />
        <el-tab-pane label="已归档" name="archived" />
      </el-tabs>
      <el-form class="data-filters" @submit.prevent="search">
        <el-form-item>
          <el-input
            v-model="query"
            :prefix-icon="Search"
            clearable
            placeholder="搜索物品名称或描述"
            @clear="search"
          />
        </el-form-item>
        <el-form-item><el-button type="primary" native-type="submit">搜索</el-button></el-form-item>
      </el-form>

      <PanelEmpty v-if="error" title="暂未获取到归档记录" :description="error">
        <el-button type="primary" link @click="load">重试</el-button>
      </PanelEmpty>
      <el-table
        v-else
        :data="rows"
        :size="tableSize"
        stripe
        row-key="id"
        :empty-text="tab === 'archived' ? '暂无已归档记录' : '暂无符合条件的可归档记录'"
      >
        <el-table-column label="物品" min-width="185">
          <template #default="{ row }"
            ><strong>{{ row.title }}</strong>
            <p class="archive-item-meta">{{ reportTypes[row.type] }} · {{ row.categoryName }}</p>
          </template>
        </el-table-column>
        <el-table-column prop="locationName" label="地点" min-width="110" />
        <el-table-column :label="tab === 'archived' ? '归档前状态' : '状态'" min-width="110">
          <template #default="{ row }"
            ><ReportStatusTag :status="row.previousStatus || row.status"
          /></template>
        </el-table-column>
        <el-table-column
          v-if="tab === 'archived'"
          prop="archiveReason"
          label="归档原因"
          min-width="145"
          show-overflow-tooltip
        />
        <el-table-column label="更新时间" min-width="158">
          <template #default="{ row }">{{ dateText(row.updatedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="138" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.id)">详情</el-button>
            <el-button link :disabled="saving" @click="changeStatus(row)">
              {{ row.status === 'ARCHIVED' ? '恢复' : '归档' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div v-if="total > size" class="pagination-bar">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          layout="total,prev,pager,next"
          @current-change="load"
        />
      </div>
    </section>
    <ReportDetail v-model="detailOpen" :report="selected" :loading="detailLoading" />
  </div>
</template>

<style scoped>
.archive-item-meta {
  color: var(--campus-muted);
  font-size: 12px;
  margin-top: 3px;
}
</style>
