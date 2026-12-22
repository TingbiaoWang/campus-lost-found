<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { dictionariesApi } from '../../api/dictionaries'
import { reportsApi } from '../../api/reports'
import { locationOptions } from '../../config/reports'
import ReportCard from '../../components/report/ReportCard.vue'
import ReportDetail from '../../components/report/ReportDetail.vue'
import ClaimApplyDialog from '../../components/claim/ClaimApplyDialog.vue'
import { session } from '../../stores/session'

const route = useRoute()
const router = useRouter()
const type = computed(() => (route.path === '/lost' ? 'LOST' : 'FOUND'))
const title = computed(() => (type.value === 'LOST' ? '寻物信息' : '拾物信息'))
const filters = reactive({ query: '', categoryId: '', locationId: '', range: [] })
const categories = ref([])
const locations = ref([])
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(false)
const detailOpen = ref(false)
const detailLoading = ref(false)
const selected = ref(null)
const applying = ref(false)
let listRequest = 0
let detailRequest = 0

async function load() {
  const sequence = ++listRequest
  loading.value = true
  try {
    const result = await reportsApi.list({
      type: type.value,
      query: filters.query,
      categoryId: filters.categoryId,
      locationId: filters.locationId,
      start: filters.range?.[0],
      end: filters.range?.[1],
      page: page.value,
      size,
    })
    if (sequence === listRequest) {
      rows.value = result.items
      total.value = result.total
    }
  } catch (error) {
    if (sequence === listRequest) ElMessage.error(error.message)
  } finally {
    if (sequence === listRequest) loading.value = false
  }
}
function search() {
  page.value = 1
  load()
}
function reset() {
  Object.assign(filters, { query: '', categoryId: '', locationId: '', range: [] })
  search()
}
async function openDetail(id) {
  const sequence = ++detailRequest
  selected.value = null
  detailOpen.value = true
  detailLoading.value = true
  try {
    const report = await reportsApi.detail(id)
    if (sequence === detailRequest) selected.value = report
  } catch (error) {
    if (sequence === detailRequest) ElMessage.error(error.message)
  } finally {
    if (sequence === detailRequest) detailLoading.value = false
  }
}
onMounted(async () => {
  try {
    const [categoryResult, locationResult] = await Promise.all([
      dictionariesApi.list('CATEGORY'),
      dictionariesApi.list('LOCATION'),
    ])
    categories.value = categoryResult
    locations.value = locationOptions(locationResult)
  } catch (error) {
    ElMessage.error(error.message)
  }
  load()
})
watch(type, () => {
  rows.value = []
  reset()
  detailOpen.value = false
})
</script>

<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>{{ title }}</h1>
        <p>查询已通过审核的公开物品信息。</p>
      </div>
      <el-button
        type="primary"
        :icon="Plus"
        class="primary-gradient"
        @click="router.push({ path: '/publish', query: { type } })"
        >发布{{ type === 'LOST' ? '寻物' : '拾物' }}信息</el-button
      >
    </div>
    <section class="surface filter-panel">
      <el-form inline @submit.prevent="search">
        <el-form-item
          ><el-input
            v-model="filters.query"
            placeholder="物品名称、品牌、描述"
            :prefix-icon="Search"
            clearable
            @clear="search"
        /></el-form-item>
        <el-form-item
          ><el-select v-model="filters.categoryId" placeholder="全部类别" clearable
            ><el-option
              v-for="item in categories"
              :key="item.id"
              :value="item.id"
              :label="item.name" /></el-select
        ></el-form-item>
        <el-form-item
          ><el-select v-model="filters.locationId" placeholder="全部地点" clearable filterable
            ><el-option
              v-for="item in locations"
              :key="item.id"
              :value="item.id"
              :label="item.label" /></el-select
        ></el-form-item>
        <el-form-item
          ><el-date-picker
            v-model="filters.range"
            type="datetimerange"
            value-format="YYYY-MM-DDTHH:mm:ss"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
        /></el-form-item>
        <el-form-item
          ><el-button type="primary" native-type="submit">搜索</el-button
          ><el-button @click="reset">重置</el-button></el-form-item
        >
      </el-form>
    </section>
    <div class="results-header">共 {{ total }} 条{{ title }}</div>
    <div v-loading="loading" class="report-results">
      <div v-if="rows.length" class="report-grid">
        <ReportCard v-for="report in rows" :key="report.id" :report="report" @open="openDetail" />
      </div>
      <section v-else class="surface"><el-empty description="暂无符合条件的物品信息" /></section>
    </div>
    <div class="pagination-bar">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="load"
      />
    </div>
    <ReportDetail v-model="detailOpen" :report="selected" :loading="detailLoading">
      <template #actions="{ report }">
        <el-button
          v-if="
            report?.type === 'FOUND' &&
            report.status === 'PUBLISHED' &&
            report.ownerId !== session.user?.id
          "
          type="primary"
          @click="applying = true"
          >申请认领</el-button
        >
      </template>
    </ReportDetail>
    <ClaimApplyDialog
      v-if="selected"
      v-model="applying"
      :found="selected"
      @applied="(claim) => router.push({ path: '/claims', query: { id: claim.id } })"
    />
  </div>
</template>

<style scoped>
.filter-panel {
  padding-bottom: 4px;
}
.filter-panel :deep(.el-select) {
  width: 176px;
}
.filter-panel :deep(.el-form-item) {
  margin-right: 12px;
}
.results-header {
  margin: 20px 0 12px;
  font-size: 14px;
  color: #69778f;
}
.report-results {
  min-height: 160px;
}
.report-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(230px, 1fr));
  gap: 18px;
}
</style>
