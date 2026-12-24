<script setup>
import { computed, onMounted, ref } from 'vue'
import {
  ArrowRight,
  Box,
  CircleCheck,
  EditPen,
  MagicStick,
  Search,
  Warning,
} from '@element-plus/icons-vue'
import { claimsApi } from '../api/claims'
import { matchingApi } from '../api/matching'
import { reportsApi } from '../api/reports'
import { systemApi } from '../api/system'
import BrandLogo from '../components/common/BrandLogo.vue'
import PanelEmpty from '../components/common/PanelEmpty.vue'
import { reportTimeText, reportTypes } from '../config/reports'
import { session } from '../stores/session'

const admin = computed(() => session.user?.role === 'ADMIN')
const loading = ref(true)
const summary = ref(null)
const matchPage = ref(null)
const primaryTotal = ref(null)
const secondaryTotal = ref(null)
const health = ref(null)
const counts = computed(() => [
  { title: '公开寻物', value: summary.value?.lostCount, to: '/lost', icon: Search },
  { title: '公开拾物', value: summary.value?.foundCount, to: '/found', icon: Box },
  { title: '我的匹配', value: matchPage.value?.total, to: '/matches', icon: MagicStick },
  { title: '已完成归还', value: summary.value?.completedCount, icon: CircleCheck },
])
const tasks = computed(() =>
  admin.value
    ? [
        { title: '待审核发布', to: '/admin/reviews', icon: CircleCheck, total: primaryTotal.value },
        {
          title: '待处理争议',
          to: '/admin/complaints',
          icon: Warning,
          total: secondaryTotal.value,
        },
      ]
    : [
        {
          title: '待核验认领',
          to: '/claims?status=PENDING',
          icon: CircleCheck,
          total: primaryTotal.value,
        },
        {
          title: '待交接认领',
          to: '/claims?status=ACCEPTED',
          icon: Box,
          total: secondaryTotal.value,
        },
      ],
)
const defaultActions = [
  { title: '发布寻物', description: '登记我丢失的物品', to: '/publish?type=LOST', icon: EditPen },
  { title: '登记拾物', description: '提交我捡到的物品', to: '/publish?type=FOUND', icon: Box },
  { title: '查看匹配', description: '查看与我有关的线索', to: '/matches', icon: MagicStick },
]
function resultValue(result) {
  return result.status === 'fulfilled' ? result.value : null
}
function relatedReport(match) {
  return match.lost.ownerId === session.user?.id ? match.found : match.lost
}
onMounted(async () => {
  const paging = { page: 1, size: 1 }
  const result = await Promise.allSettled([
    reportsApi.summary(),
    matchingApi.list({ page: 1, size: 3 }),
    admin.value
      ? reportsApi.adminList({ ...paging, status: 'PENDING' })
      : claimsApi.list({ ...paging, status: 'PENDING' }),
    admin.value ? claimsApi.disputes(paging) : claimsApi.list({ ...paging, status: 'ACCEPTED' }),
    admin.value ? systemApi.health() : Promise.resolve(null),
  ])
  summary.value = resultValue(result[0])
  matchPage.value = resultValue(result[1])
  primaryTotal.value = resultValue(result[2])?.total
  secondaryTotal.value = resultValue(result[3])?.total
  health.value = admin.value ? resultValue(result[4])?.status === 'UP' : null
  loading.value = false
})
</script>

<template>
  <div class="dashboard">
    <div class="dashboard-top">
      <section class="welcome-banner">
        <div class="welcome-copy">
          <p>{{ admin ? '后台工作台' : '失物招领工作台' }}</p>
          <h1>您好，{{ session.user?.displayName || session.user?.username }}！</h1>
          <p>
            {{ admin ? '查看待处理的发布审核和认领争议。' : '登记失物、查看线索，跟进认领进度。' }}
          </p>
        </div>
        <div class="welcome-mark" aria-hidden="true"><BrandLogo /></div>
      </section>
      <section class="surface task-panel">
        <header class="section-heading">
          <h2>{{ admin ? '待办管理' : '我的认领' }}</h2>
        </header>
        <RouterLink v-for="task in tasks" :key="task.to" :to="task.to" class="activity-row">
          <el-icon class="row-icon"><component :is="task.icon" /></el-icon>
          <strong>{{ task.title }}</strong>
          <span class="row-count">{{ task.total ?? '—' }}</span>
          <el-icon class="action-arrow"><ArrowRight /></el-icon>
        </RouterLink>
        <div v-if="admin" class="service-row">
          <span>后端与数据库</span>
          <el-tag :type="health ? 'success' : 'info'" effect="light">
            {{ loading ? '检查中' : health ? '正常' : '暂不可用' }}
          </el-tag>
        </div>
      </section>
    </div>

    <nav class="quick-actions" aria-label="常用操作">
      <RouterLink
        v-for="action in defaultActions"
        :key="action.to"
        :to="action.to"
        class="surface quick-action"
      >
        <span class="action-icon"
          ><el-icon><component :is="action.icon" /></el-icon
        ></span>
        <span
          ><strong>{{ action.title }}</strong
          ><small>{{ action.description }}</small></span
        >
        <el-icon class="action-arrow"><ArrowRight /></el-icon>
      </RouterLink>
    </nav>

    <div class="stats-grid" aria-label="招领概况">
      <component
        :is="item.to ? 'router-link' : 'div'"
        v-for="item in counts"
        :key="item.title"
        :to="item.to"
        class="surface stat-card"
      >
        <span class="stat-icon" aria-hidden="true"
          ><el-icon><component :is="item.icon" /></el-icon
        ></span>
        <span
          ><span>{{ item.title }}</span
          ><strong>{{ item.value ?? '—' }}</strong></span
        >
      </component>
    </div>

    <div class="dashboard-columns">
      <section class="surface">
        <header class="section-heading">
          <h2>近期招领动态</h2>
          <RouterLink to="/found" class="section-link">浏览拾物</RouterLink>
        </header>
        <ul v-if="summary?.recentReports.length" class="recent-reports">
          <li
            v-for="report in summary.recentReports"
            :key="report.id"
            class="activity-row recent-row"
          >
            <el-icon class="row-icon"
              ><Search v-if="report.type === 'LOST'" /><Box v-else
            /></el-icon>
            <span class="row-copy"
              ><strong>{{ report.title }}</strong
              ><small>{{ report.locationName }}</small></span
            >
            <span class="occurred-time">{{ reportTimeText(report) }}</span>
            <el-tag :type="report.type === 'LOST' ? 'primary' : 'info'">{{
              reportTypes[report.type]
            }}</el-tag>
          </li>
        </ul>
        <PanelEmpty
          v-else
          :icon="Search"
          :title="loading ? '正在读取招领动态' : summary ? '暂无公开失物信息' : '暂未获取到动态'"
          description="通过审核的寻物和拾物记录会显示在这里。"
        />
      </section>
      <section class="surface">
        <header class="section-heading">
          <h2>匹配线索</h2>
          <RouterLink to="/matches" class="section-link">查看全部</RouterLink>
        </header>
        <div v-if="matchPage?.items.length">
          <RouterLink
            v-for="match in matchPage.items"
            :key="match.id"
            to="/matches"
            class="activity-row match-row"
          >
            <span class="row-copy">
              <strong>{{ relatedReport(match).title }}</strong>
              <small
                >{{ relatedReport(match).locationName }} ·
                {{ relatedReport(match).categoryName }}</small
              >
            </span>
            <el-tag :type="match.level === 'PRIORITY' ? 'success' : 'info'" round>
              {{ match.level === 'PRIORITY' ? '重点候选' : '相似候选' }}
            </el-tag>
          </RouterLink>
        </div>
        <PanelEmpty
          v-else
          :icon="MagicStick"
          :title="loading ? '正在读取匹配线索' : matchPage ? '暂无匹配线索' : '暂未获取到匹配线索'"
          description="有新的匹配时，可以从这里查看线索。"
        />
      </section>
    </div>
  </div>
</template>

<style scoped>
.dashboard {
  display: grid;
  gap: 18px;
}
.dashboard-top {
  display: grid;
  grid-template-columns: minmax(0, 1.5fr) minmax(0, 1fr);
  gap: 14px;
}
.welcome-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 20px;
  min-height: 142px;
  padding: 23px clamp(18px, 4vw, 36px);
  border-radius: 14px;
  background: var(--campus-gradient);
  color: #fff;
}
.welcome-copy {
  min-width: 0;
}
.welcome-copy h1 {
  margin: 6px 0 8px;
  font-size: clamp(21px, 3vw, 30px);
  overflow-wrap: anywhere;
}
.welcome-copy p {
  color: #ffffffe6;
  font-size: 14px;
}
.welcome-mark {
  display: grid;
  place-items: center;
  flex: 0 0 88px;
  width: 88px;
  height: 88px;
  padding: 12px;
  border: 1px solid #ffffff42;
  border-radius: 50%;
  background: #ffffff22;
}
.quick-actions,
.dashboard-columns,
.stats-grid {
  display: grid;
  gap: 14px;
}
.quick-actions {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}
.dashboard-columns {
  grid-template-columns: minmax(0, 1.4fr) minmax(0, 1fr);
  align-items: start;
}
.stats-grid {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}
.quick-action,
.activity-row,
.service-row {
  display: flex;
  align-items: center;
  gap: 11px;
}
.quick-action {
  padding: 16px;
}
.quick-action strong,
.row-copy strong,
.quick-action small,
.row-copy small {
  display: block;
  overflow-wrap: anywhere;
}
.quick-action strong,
.activity-row strong {
  font-size: 14px;
}
.quick-action small,
.row-copy small,
.occurred-time {
  margin-top: 3px;
  font-size: 12px;
  color: var(--campus-muted);
}
.action-icon,
.row-icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 9px;
  background: var(--el-color-primary-light-9);
  color: var(--campus-accent);
}
.action-icon {
  width: 39px;
  height: 39px;
  font-size: 20px;
}
.row-icon {
  width: 29px;
  height: 29px;
  font-size: 16px;
}
.action-arrow {
  margin-left: auto;
  flex-shrink: 0;
  color: var(--campus-accent);
}
.activity-row,
.service-row {
  min-height: 47px;
  padding: 9px 0;
}
.activity-row + .activity-row,
.service-row {
  border-top: 1px solid var(--campus-border);
}
.quick-action:hover,
.activity-row:hover,
a.stat-card:hover {
  color: var(--campus-accent);
}
.quick-action:hover,
a.stat-card:hover {
  border-color: var(--el-color-primary-light-5);
}
.row-count {
  margin-left: auto;
  font-weight: 650;
}
.row-count + .action-arrow {
  margin-left: 0;
}
.section-link {
  color: var(--campus-accent);
  font-size: 13px;
}
.section-link:hover {
  text-decoration: underline;
}
.match-row {
  justify-content: space-between;
}
.service-row {
  justify-content: space-between;
  font-size: 13px;
  color: var(--campus-muted);
}
.stat-card {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px 15px;
  font-size: 13px;
  color: var(--campus-muted);
}
.stat-card strong {
  display: block;
  margin-top: 3px;
  font-size: 22px;
  color: var(--campus-ink);
}
.stat-icon {
  display: grid;
  place-items: center;
  flex: 0 0 34px;
  height: 34px;
  border-radius: 9px;
  background: var(--campus-tint);
  color: var(--campus-accent);
  font-size: 18px;
}
.task-panel .section-heading {
  margin-bottom: 6px;
}
.recent-reports {
  margin: 0;
  padding: 0;
  list-style: none;
}
.recent-row .occurred-time {
  margin-left: auto;
}
@container workspace (max-width: 860px) {
  .dashboard-top,
  .dashboard-columns {
    grid-template-columns: 1fr;
  }
}
@container workspace (max-width: 580px) {
  .quick-actions {
    grid-template-columns: 1fr;
    gap: 8px;
  }
  .quick-action {
    padding: 11px 14px;
  }
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .recent-row {
    display: grid;
    grid-template-columns: auto minmax(0, 1fr) auto;
    gap: 4px 9px;
  }
  .recent-row .occurred-time {
    grid-column: 2 / 4;
    margin-left: 0;
  }
  .recent-row .el-tag {
    grid-column: 3;
    grid-row: 1;
  }
}
@container workspace (max-width: 420px) {
  .welcome-mark {
    display: none;
  }
}
</style>
