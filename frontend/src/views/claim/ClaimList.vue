<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { claimsApi } from '../../api/claims'
import { claimStatuses } from '../../config/claims'
import { dateText } from '../../config/reports'
import { session } from '../../stores/session'
import { tableSize } from '../../stores/preferences'
import ClaimDetail from '../../components/claim/ClaimDetail.vue'

const route = useRoute()
const admin = computed(() => route.meta.admin)
const rows = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)
const queryStatus = route.query.status
const status = ref(
  typeof queryStatus === 'string' && Object.hasOwn(claimStatuses, queryStatus) ? queryStatus : '',
)
const loading = ref(false)
const detailOpen = ref(false)
const claimId = ref(null)
let sequence = 0

async function load() {
  const request = ++sequence
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (status.value) params.status = status.value
    const result = await (admin.value ? claimsApi.disputes(params) : claimsApi.list(params))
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
function open(id) {
  claimId.value = id
  detailOpen.value = true
}
onMounted(() => {
  load()
  const id = Number(route.query.id)
  if (Number.isSafeInteger(id) && id > 0) open(id)
})
</script>

<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>{{ admin ? '认领争议' : '认领与交接' }}</h1>
        <p>
          {{
            admin
              ? '查看交接双方提交的争议并记录处理结果。'
              : '在此审核收到的认领申请，并查看交接安排。'
          }}
        </p>
      </div>
    </div>
    <section class="surface data-surface">
      <el-form v-if="!admin" inline class="data-filters">
        <el-form-item label="申请状态"
          ><el-select
            v-model="status"
            clearable
            placeholder="全部状态"
            class="status-filter"
            @change="search"
            ><el-option
              v-for="(item, key) in claimStatuses"
              :key="key"
              :label="item.label"
              :value="key" /></el-select
        ></el-form-item>
      </el-form>
      <el-table v-loading="loading" :data="rows" :size="tableSize" stripe row-key="id">
        <el-table-column prop="foundTitle" label="物品" min-width="160" />
        <el-table-column v-if="!admin" label="我的角色" width="110"
          ><template #default="{ row }">{{
            row.claimantId === session.user?.id ? '申请人' : '拾获者'
          }}</template></el-table-column
        >
        <el-table-column prop="claimantName" label="申请人" min-width="105" />
        <el-table-column prop="finderName" label="拾获者" min-width="105" />
        <el-table-column label="状态" width="135"
          ><template #default="{ row }"
            ><el-tag :type="claimStatuses[row.status]?.color">{{
              claimStatuses[row.status]?.label
            }}</el-tag></template
          ></el-table-column
        >
        <el-table-column label="更新时间" min-width="150"
          ><template #default="{ row }">{{ dateText(row.updatedAt) }}</template></el-table-column
        >
        <el-table-column label="操作" width="90" fixed="right"
          ><template #default="{ row }"
            ><el-button link type="primary" @click="open(row.id)">详情</el-button></template
          ></el-table-column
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
    <ClaimDetail
      v-if="claimId"
      v-model="detailOpen"
      :claim-id="claimId"
      :admin="admin"
      @changed="load"
    />
  </div>
</template>

<style scoped>
.status-filter {
  width: 160px;
}
</style>
