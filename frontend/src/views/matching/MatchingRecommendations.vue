<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MagicStick, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { matchingApi } from '../../api/matching'
import { session } from '../../stores/session'
import ReportDetail from '../../components/report/ReportDetail.vue'
import ClaimApplyDialog from '../../components/claim/ClaimApplyDialog.vue'
import MatchEvidence from '../../components/matching/MatchEvidence.vue'
import PanelEmpty from '../../components/common/PanelEmpty.vue'

const router = useRouter()
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const refreshing = ref(false)
const detailOpen = ref(false)
const selected = ref(null)
const applying = ref(false)
const selectedMatch = ref(null)
let sequence = 0

async function load() {
  const id = ++sequence
  loading.value = true
  try {
    const result = await matchingApi.list({ page: page.value, size })
    if (id === sequence) {
      rows.value = result.items
      total.value = result.total
    }
  } catch (error) {
    if (id === sequence) ElMessage.error(error.message)
  } finally {
    if (id === sequence) loading.value = false
  }
}
async function refresh() {
  refreshing.value = true
  try {
    await matchingApi.refresh()
    page.value = 1
    await load()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    refreshing.value = false
  }
}
function detail(report) {
  selected.value = report
  detailOpen.value = true
}
function apply(match) {
  selectedMatch.value = match
  applying.value = true
}
function onApplied(claim) {
  router.push({ path: '/claims', query: { id: claim.id } })
}
onMounted(load)
</script>

<template>
  <div>
    <div class="page-heading">
      <div>
        <h1>智能匹配</h1>
        <p>根据物品特征及发生地点、时间，查找可能相关的信息。</p>
      </div>
      <el-button :icon="Refresh" :loading="refreshing" @click="refresh">刷新推荐</el-button>
    </div>
    <div v-loading="loading" class="matches">
      <section
        v-for="match in rows"
        :key="match.id"
        class="surface match-card"
        :class="{ priority: match.level === 'PRIORITY' }"
      >
        <header class="match-heading">
          <div>
            <el-tag type="primary" round
              >匹配度 {{ Number(match.score.total).toFixed(1) }} 分</el-tag
            >
            <el-tag :type="match.level === 'PRIORITY' ? 'success' : 'info'" round>
              {{ match.level === 'PRIORITY' ? '重点候选' : '相似候选' }}
            </el-tag>
            <span class="coverage">有效证据权重 {{ match.score.coverage }}%</span>
          </div>
          <el-button
            v-if="match.lost.ownerId === session.user?.id"
            type="primary"
            @click="apply(match)"
            >申请认领</el-button
          >
        </header>
        <div class="match-pair">
          <button type="button" @click="detail(match.lost)">
            <span>寻物信息</span><strong>{{ match.lost.title }}</strong
            ><small>{{ match.lost.categoryName }} · {{ match.lost.locationName }}</small>
          </button>
          <button type="button" @click="detail(match.found)">
            <span>拾物信息</span><strong>{{ match.found.title }}</strong
            ><small>{{ match.found.categoryName }} · {{ match.found.locationName }}</small>
          </button>
        </div>
        <MatchEvidence :match="match" />
      </section>
      <PanelEmpty
        v-if="!rows.length && !loading"
        class="match-empty"
        :icon="MagicStick"
        title="暂无匹配线索"
        description="发布的信息通过审核后会自动参与匹配，也可以手动刷新推荐。"
      />
    </div>
    <div v-if="total > size" class="pagination-bar">
      <el-pagination
        v-model:current-page="page"
        :total="total"
        :page-size="size"
        layout="total,prev,pager,next"
        @current-change="load"
      />
    </div>
    <ReportDetail v-model="detailOpen" :report="selected" />
    <ClaimApplyDialog
      v-if="selectedMatch"
      v-model="applying"
      :found="selectedMatch.found"
      :lost-id="selectedMatch.lost.id"
      @applied="onApplied"
    />
  </div>
</template>

<style scoped>
.matches {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 14px;
  min-height: 84px;
}
.match-card {
  display: grid;
  align-content: start;
  gap: 12px;
  border-inline-start: 3px solid var(--campus-border);
}
.match-card.priority {
  border-inline-start-color: var(--campus-accent);
}
.match-heading {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}
.coverage {
  font-size: 13px;
  color: var(--campus-muted);
}
.match-heading > div {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.match-pair {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}
.match-pair button {
  display: grid;
  gap: 7px;
  min-width: 0;
  padding: 11px 12px;
  border: 1px solid var(--campus-border);
  border-radius: 8px;
  background: var(--campus-soft);
  text-align: left;
  color: inherit;
  cursor: pointer;
  overflow-wrap: anywhere;
}
.match-pair button:hover {
  border-color: var(--el-color-primary);
}
.match-pair button span,
.match-pair button small {
  font-size: 12px;
  color: var(--campus-muted);
}
@container workspace (min-width: 1020px) {
  .matches {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .match-empty,
  .match-card:last-child:nth-child(odd) {
    grid-column: 1 / -1;
    width: min(100%, 820px);
    justify-self: center;
  }
}
@container workspace (max-width: 600px) {
  .match-heading {
    flex-wrap: wrap;
  }
  .match-pair {
    grid-template-columns: 1fr;
  }
}
</style>
