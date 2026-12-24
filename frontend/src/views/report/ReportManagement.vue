<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search } from '@element-plus/icons-vue'
import { reportsApi, photoUrl } from '../../api/reports'
import { tableSize } from '../../stores/preferences'
import { dateText, reportStatuses, reportTypes } from '../../config/reports'
import ReportStatusTag from '../../components/report/ReportStatusTag.vue'
import ReportDetail from '../../components/report/ReportDetail.vue'

const route = useRoute()
const router = useRouter()
const admin = computed(() => route.path === '/admin/reviews')
const filters = reactive({ query: '', type: '', status: admin.value ? 'PENDING' : '' })
const rows = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)
const loading = ref(false)
const detailOpen = ref(false)
const detailLoading = ref(false)
const selected = ref(null)
const acting = ref(false)
let requestId = 0
let detailRequest = 0

async function load() {
  const sequence = ++requestId
  loading.value = true
  try {
    const params = { ...filters, page: page.value, size: size.value }
    const result = await (admin.value ? reportsApi.adminList(params) : reportsApi.mine(params))
    if (sequence === requestId) {
      rows.value = result.items
      total.value = result.total
    }
  } catch (error) {
    if (sequence === requestId) ElMessage.error(error.message)
  } finally {
    if (sequence === requestId) loading.value = false
  }
}
function search() {
  page.value = 1
  load()
}
function reset() {
  Object.assign(filters, { query: '', type: '', status: admin.value ? 'PENDING' : '' })
  search()
}
async function detail(id) {
  const sequence = ++detailRequest
  detailOpen.value = true
  detailLoading.value = true
  selected.value = null
  try {
    const result = await reportsApi.detail(id)
    if (sequence === detailRequest) selected.value = result
  } catch (error) {
    if (sequence === detailRequest) ElMessage.error(error.message)
  } finally {
    if (sequence === detailRequest) detailLoading.value = false
  }
}
function canEdit(row) {
  return ['PENDING', 'PUBLISHED', 'REJECTED', 'WITHDRAWN'].includes(row.status)
}
function canWithdraw(row) {
  return ['PENDING', 'PUBLISHED'].includes(row.status)
}
function edit(row) {
  router.push({ path: '/publish', query: { id: row.id } })
}
async function withdraw(row) {
  if (acting.value) return
  try {
    await ElMessageBox.confirm('撤回后，该信息将从公开列表中移除。', '撤回信息', {
      type: 'warning',
    })
  } catch {
    return
  }
  acting.value = true
  try {
    await reportsApi.withdraw(row.id)
    ElMessage.success('信息已撤回')
    detailOpen.value = false
    load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    acting.value = false
  }
}
async function review(row, status) {
  if (acting.value) return
  let reason = ''
  try {
    if (status === 'REJECTED') {
      const result = await ElMessageBox.prompt('请输入具体驳回原因，便于发布者修改。', '驳回信息', {
        inputType: 'textarea',
        inputValidator: (value) => (!!value?.trim() && value.length <= 500) || '请填写1至500个字符',
        confirmButtonText: '驳回',
      })
      reason = result.value.trim()
    } else await ElMessageBox.confirm('确认审核通过并公开此信息？', '审核通过', { type: 'info' })
  } catch {
    return
  }
  acting.value = true
  try {
    await reportsApi.review(row.id, status, reason)
    ElMessage.success(status === 'PUBLISHED' ? '审核通过' : '已驳回')
    detailOpen.value = false
    load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    acting.value = false
  }
}
onMounted(load)
</script>

<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>{{ admin ? '信息审核' : '我的发布' }}</h1>
        <p>
          {{ admin ? '审核用户提交的寻物和拾物信息。' : '查看发布记录、审核结果以及物品状态。' }}
        </p>
      </div>
      <el-button
        v-if="!admin"
        :icon="Plus"
        type="primary"
        class="primary-gradient"
        @click="router.push('/publish')"
        >发布信息</el-button
      >
    </div>
    <section class="surface data-surface">
      <el-form class="data-filters" @submit.prevent="search">
        <el-form-item
          ><el-input
            v-model="filters.query"
            clearable
            :prefix-icon="Search"
            placeholder="搜索物品信息"
            @clear="search"
        /></el-form-item>
        <el-form-item
          ><el-select v-model="filters.type" placeholder="全部类型" clearable
            ><el-option
              v-for="(label, key) in reportTypes"
              :key="key"
              :label="label"
              :value="key" /></el-select
        ></el-form-item>
        <el-form-item
          ><el-select v-model="filters.status" placeholder="全部状态" clearable
            ><el-option
              v-for="(item, key) in reportStatuses"
              :key="key"
              :label="item.label"
              :value="key" /></el-select
        ></el-form-item>
        <el-form-item class="data-filter-actions"
          ><el-button type="primary" native-type="submit">搜索</el-button
          ><el-button @click="reset">重置</el-button></el-form-item
        >
      </el-form>
      <el-table v-loading="loading" :data="rows" :size="tableSize" stripe row-key="id">
        <el-table-column label="物品" min-width="220"
          ><template #default="{ row }"
            ><div class="item-cell">
              <img v-if="row.photoIds.length" :src="photoUrl(row.photoIds[0])" alt="" />
              <div v-else class="item-no-photo">暂无图</div>
              <div>
                <strong>{{ row.title }}</strong
                ><small>{{ row.categoryName }} · {{ reportTypes[row.type] }}</small>
              </div>
            </div></template
          ></el-table-column
        >
        <el-table-column v-if="admin" prop="ownerName" label="发布者" min-width="110" />
        <el-table-column prop="locationName" label="地点" min-width="110" />
        <el-table-column label="状态" width="110"
          ><template #default="{ row }"><ReportStatusTag :status="row.status" /></template
        ></el-table-column>
        <el-table-column label="更新时间" min-width="150"
          ><template #default="{ row }">{{ dateText(row.updatedAt) }}</template></el-table-column
        >
        <el-table-column label="操作" min-width="195" fixed="right"
          ><template #default="{ row }">
            <el-button link type="primary" @click="detail(row.id)">详情</el-button>
            <template v-if="admin && row.status === 'PENDING'"
              ><el-button link type="success" :disabled="acting" @click="review(row, 'PUBLISHED')"
                >通过</el-button
              ><el-button link type="danger" :disabled="acting" @click="review(row, 'REJECTED')"
                >驳回</el-button
              ></template
            >
            <template v-else-if="!admin"
              ><el-button v-if="canEdit(row)" link type="primary" @click="edit(row)">修改</el-button
              ><el-button
                v-if="canWithdraw(row)"
                link
                type="danger"
                :disabled="acting"
                @click="withdraw(row)"
                >撤回</el-button
              ></template
            >
          </template></el-table-column
        >
      </el-table>
      <div class="pagination-bar">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total,sizes,prev,pager,next"
          @current-change="load"
          @size-change="search"
        />
      </div>
    </section>
    <ReportDetail v-model="detailOpen" :report="selected" :loading="detailLoading">
      <template #actions="{ report }"
        ><template v-if="admin && report?.status === 'PENDING'"
          ><el-button type="danger" plain :disabled="acting" @click="review(report, 'REJECTED')"
            >驳回</el-button
          ><el-button type="success" :disabled="acting" @click="review(report, 'PUBLISHED')"
            >审核通过</el-button
          ></template
        ></template
      >
    </ReportDetail>
  </div>
</template>

<style scoped>
.item-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}
.item-cell img,
.item-no-photo {
  width: 48px;
  height: 48px;
  flex-shrink: 0;
  border-radius: 7px;
  object-fit: cover;
  background: #f0f2f8;
}
.el-table--small .item-cell img,
.el-table--small .item-no-photo {
  width: 32px;
  height: 32px;
}
.item-no-photo {
  display: grid;
  place-items: center;
  color: #8793ab;
  font-size: 11px;
}
.item-cell strong,
.item-cell small {
  display: block;
  overflow-wrap: anywhere;
}
.item-cell small {
  font-size: 12px;
  color: #8995ac;
  margin-top: 3px;
}
</style>
