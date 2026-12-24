<script setup>
import { computed, onMounted, ref } from 'vue'
import { CircleCheck, Histogram, Timer, Warning } from '@element-plus/icons-vue'
import { statisticsApi } from '../../api/statistics'
import PanelEmpty from '../../components/common/PanelEmpty.vue'
import ActivityChart from '../../components/statistics/ActivityChart.vue'

const days = ref(7)
const data = ref(null)
const loading = ref(false)
const error = ref('')
let sequence = 0
const workload = computed(() => [
  { title: '当前待审核', value: data.value?.pendingReviews, icon: Timer, to: '/admin/reviews' },
  {
    title: '当前待处理争议',
    value: data.value?.openDisputes,
    icon: Warning,
    to: '/admin/complaints',
  },
  { title: '期间审核通过', value: data.value?.approvedReports, icon: CircleCheck },
  { title: '期间完成归还', value: data.value?.completedClaims, icon: Histogram },
])
const averageDuration = computed(() => {
  const minutes = data.value?.averageHandoverMinutes
  if (minutes == null) return '暂无可计算耗时'
  if (minutes < 1) return '不足 1 分钟'
  if (minutes < 60) return `${Math.round(minutes)} 分钟`
  return `${(minutes / 60).toFixed(1)} 小时`
})

async function load() {
  const request = ++sequence
  loading.value = true
  error.value = ''
  try {
    const result = await statisticsApi.summary(days.value)
    if (request === sequence) data.value = result
  } catch (e) {
    if (request === sequence) {
      data.value = null
      error.value = e.message
    }
  } finally {
    if (request === sequence) loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <header class="page-heading">
      <div>
        <h1>数据统计</h1>
        <p>查看审核积压、归还趋势和交接耗时。</p>
      </div>
      <el-radio-group v-model="days" aria-label="统计周期" @change="load">
        <el-radio-button :value="7">近 7 天</el-radio-button>
        <el-radio-button :value="30">近 30 天</el-radio-button>
        <el-radio-button :value="90">近 90 天</el-radio-button>
      </el-radio-group>
    </header>

    <div v-loading="loading" class="statistics">
      <PanelEmpty v-if="error" title="暂未获取到统计数据" :description="error">
        <el-button type="primary" link @click="load">重试</el-button>
      </PanelEmpty>
      <template v-else-if="data">
        <p class="muted">统计日期：{{ data.startDate }} 至 {{ data.endDate }}（含当天）</p>
        <div class="metric-grid">
          <component
            :is="item.to ? 'router-link' : 'article'"
            v-for="item in workload"
            :key="item.title"
            :to="item.to"
            class="surface metric"
          >
            <span class="metric-icon"
              ><el-icon><component :is="item.icon" /></el-icon
            ></span>
            <div>
              <span>{{ item.title }}</span
              ><strong>{{ item.value }}</strong>
            </div>
          </component>
        </div>

        <div class="insight-grid">
          <section class="surface">
            <header class="section-heading"><h2>每日业务趋势</h2></header>
            <ActivityChart :activity="data.activity" />
          </section>
          <section class="surface">
            <header class="section-heading"><h2>归还概况</h2></header>
            <div class="duration">
              <span>平均交接耗时</span><strong>{{ averageDuration }}</strong>
              <small>从认领通过到归还完成，按完成日期计入所选周期。</small>
            </div>
            <h3>按物品类别</h3>
            <ul v-if="data.completedByCategory.length" class="category-list">
              <li v-for="category in data.completedByCategory" :key="category.categoryId">
                <span>{{ category.categoryName }}</span
                ><strong>{{ category.completions }} 件</strong>
              </li>
            </ul>
            <p v-else class="muted">所选周期内暂无归还记录。</p>
          </section>
        </div>
      </template>
    </div>
  </div>
</template>

<style scoped>
.statistics,
.metric-grid,
.insight-grid {
  display: grid;
  gap: 14px;
}
.statistics {
  min-height: 100px;
}
.metric-grid {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}
.insight-grid {
  grid-template-columns: minmax(0, 1.55fr) minmax(0, 1fr);
  align-items: start;
}
.metric {
  display: flex;
  align-items: center;
  gap: 10px;
}
a.metric:hover {
  border-color: var(--campus-accent);
}
.metric-icon {
  display: grid;
  place-items: center;
  flex: 0 0 38px;
  height: 38px;
  border-radius: 10px;
  color: var(--campus-accent);
  background: var(--campus-tint);
  font-size: 20px;
}
.metric span,
.duration > span {
  color: var(--campus-muted);
  font-size: 13px;
}
.metric strong,
.duration strong {
  display: block;
  margin-top: 5px;
  font-size: 23px;
}
.duration {
  padding: 12px;
  border-radius: 10px;
  background: var(--campus-soft);
}
.duration small {
  display: block;
  margin-top: 5px;
  color: var(--campus-muted);
}
h3 {
  margin: 16px 0 8px;
  font-size: 14px;
}
.category-list {
  margin: 0;
  padding: 0;
  list-style: none;
}
.category-list li {
  display: flex;
  justify-content: space-between;
  gap: 9px;
  padding: 8px 0;
  border-bottom: 1px solid var(--campus-border);
  font-size: 13px;
}
@container workspace (max-width: 740px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .insight-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
@container workspace (max-width: 400px) {
  .metric-icon {
    display: none;
  }
}
</style>
