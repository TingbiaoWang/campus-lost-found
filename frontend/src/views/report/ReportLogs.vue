<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { reportsApi } from '../../api/reports'
import { tableSize } from '../../stores/preferences'
import { dateText } from '../../config/reports'
import ReportStatusTag from '../../components/report/ReportStatusTag.vue'

const query = ref('')
const rows = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)
const loading = ref(false)
let sequence = 0

async function load() {
  const request = ++sequence
  loading.value = true
  try {
    const result = await reportsApi.logs({ query: query.value, page: page.value, size: size.value })
    if (request === sequence) {
      rows.value = result.items
      total.value = result.total
    }
  } catch (error) {
    if (request === sequence) ElMessage.error(error.message)
  } finally {
    if (request === sequence) loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

onMounted(load)
</script>

<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>操作日志</h1>
        <p>查看物品发布、审核、修改及撤回的状态变化。</p>
      </div>
    </div>
    <section class="surface data-surface">
      <el-form inline @submit.prevent="search">
        <el-form-item
          ><el-input
            v-model="query"
            :prefix-icon="Search"
            placeholder="搜索物品或操作人"
            clearable
            @clear="search"
        /></el-form-item>
        <el-form-item><el-button type="primary" native-type="submit">搜索</el-button></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="rows" :size="tableSize" stripe row-key="id">
        <el-table-column prop="title" label="物品" min-width="160" />
        <el-table-column prop="actorName" label="操作人" min-width="110" />
        <el-table-column label="原状态" width="120"
          ><template #default="{ row }"
            ><ReportStatusTag v-if="row.previousStatus" :status="row.previousStatus" /><span v-else
              >—</span
            ></template
          ></el-table-column
        >
        <el-table-column label="新状态" width="120"
          ><template #default="{ row }"><ReportStatusTag :status="row.nextStatus" /></template
        ></el-table-column>
        <el-table-column prop="reason" label="原因" min-width="170" show-overflow-tooltip />
        <el-table-column label="操作时间" min-width="160"
          ><template #default="{ row }">{{ dateText(row.createdAt) }}</template></el-table-column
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
  </div>
</template>
