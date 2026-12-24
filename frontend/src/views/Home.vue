<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import {
  Box,
  Search,
  MagicStick,
  CircleCheck,
  EditPen,
  Tickets,
  UserFilled,
  Connection,
} from '@element-plus/icons-vue'
import { session } from '../stores/session'
import BrandLogo from '../components/common/BrandLogo.vue'
import { usersApi } from '../api/users'
import { systemApi } from '../api/system'
import { reportsApi } from '../api/reports'
import { matchingApi } from '../api/matching'
import { reportTimeText, reportTypes } from '../config/reports'

const router = useRouter()
const connection = ref('检测中')
const connected = ref(false)
const userCount = ref(null)
const reportSummary = ref(null)
const matchCount = ref(null)
const stats = computed(() => [
  {
    label: '寻物信息',
    value: reportSummary.value?.lostCount ?? '—',
    icon: Search,
    color: 'purple',
  },
  { label: '拾物信息', value: reportSummary.value?.foundCount ?? '—', icon: Box, color: 'blue' },
  { label: '匹配推荐', value: matchCount.value ?? '—', icon: MagicStick, color: 'orange' },
  {
    label: '认领完成',
    value: reportSummary.value?.completedCount ?? '—',
    icon: CircleCheck,
    color: 'green',
  },
])
const shortcuts = [
  {
    title: '发布信息',
    detail: '登记遗失或拾获物品',
    path: '/publish',
    icon: EditPen,
    color: 'purple',
  },
  { title: '查询失物', detail: '查找校园物品信息', path: '/found', icon: Search, color: 'blue' },
  {
    title: '智能匹配',
    detail: '查看潜在匹配结果',
    path: '/matches',
    icon: MagicStick,
    color: 'orange',
  },
  {
    title: '我的发布',
    detail: '管理个人发布记录',
    path: '/my-reports',
    icon: Tickets,
    color: 'green',
  },
]
onMounted(async () => {
  try {
    await systemApi.health()
    connection.value = '正常'
    connected.value = true
    if (session.user?.role === 'ADMIN')
      userCount.value = (await usersApi.list({ page: 1, size: 1 })).total
  } catch {
    connection.value = '未连接'
  }
  try {
    reportSummary.value = await reportsApi.summary()
  } catch {
    reportSummary.value = null
  }
  try {
    matchCount.value = (await matchingApi.list({ page: 1, size: 1 })).total
  } catch {
    matchCount.value = null
  }
})
</script>

<template>
  <div class="dashboard">
    <section class="welcome-banner">
      <div>
        <div class="welcome-kicker">校园失物招领</div>
        <h1>您好，{{ session.user?.displayName }}！</h1>
        <p>在这里发布、查找和认领校园失物。</p>
        <el-button class="banner-button" @click="router.push('/publish')" :icon="EditPen"
          >发布信息</el-button
        >
      </div>
      <div class="welcome-art">
        <div class="art-ring ring-one"></div>
        <div class="art-ring ring-two"></div>
        <div class="art-symbol">
          <BrandLogo />
        </div>
      </div>
    </section>
    <section class="stats-grid">
      <div class="stat-card" v-for="stat in stats" :key="stat.label">
        <div class="stat-icon" :class="stat.color">
          <el-icon><component :is="stat.icon" /></el-icon>
        </div>
        <div>
          <p>{{ stat.label }}</p>
          <strong>{{ stat.value }}</strong>
        </div>
      </div>
    </section>
    <div class="dashboard-columns">
      <section class="surface">
        <div class="section-heading"><h2>快捷操作</h2></div>
        <div class="shortcut-grid">
          <button
            v-for="item in shortcuts"
            :key="item.path"
            class="shortcut"
            @click="router.push(item.path)"
          >
            <div class="shortcut-icon" :class="item.color">
              <el-icon><component :is="item.icon" /></el-icon>
            </div>
            <div>
              <strong>{{ item.title }}</strong
              ><span>{{ item.detail }}</span>
            </div>
          </button>
        </div>
      </section>
      <section class="surface">
        <div class="section-heading"><h2>系统状态</h2></div>
        <div class="status-line">
          <span
            ><el-icon><Connection /></el-icon>后端与数据库</span
          ><el-tag :type="connected ? 'success' : 'info'" effect="light">{{ connection }}</el-tag>
        </div>
        <div v-if="session.user?.role === 'ADMIN'" class="status-line">
          <span
            ><el-icon><UserFilled /></el-icon>注册用户</span
          ><strong>{{ userCount ?? '—' }}</strong>
        </div>
        <div class="status-line">
          <span>当前角色</span
          ><strong>{{ session.user?.role === 'ADMIN' ? '管理员' : '普通用户' }}</strong>
        </div>
      </section>
    </div>
    <section class="surface recent-surface">
      <div class="section-heading">
        <h2>近期招领动态</h2>
        <el-button link type="primary" @click="router.push('/found')">查看全部</el-button>
      </div>
      <el-table v-if="reportSummary?.recentReports.length" :data="reportSummary.recentReports">
        <el-table-column prop="title" label="物品" min-width="160" />
        <el-table-column label="类型" width="90"
          ><template #default="{ row }">{{ reportTypes[row.type] }}</template></el-table-column
        >
        <el-table-column prop="locationName" label="地点" min-width="120" />
        <el-table-column label="发生时间" min-width="150"
          ><template #default="{ row }">{{ reportTimeText(row) }}</template></el-table-column
        >
      </el-table>
      <el-empty
        v-else
        :description="reportSummary ? '暂无公开失物信息' : '暂未获取到数据'"
        :image-size="76"
      />
    </section>
  </div>
</template>
