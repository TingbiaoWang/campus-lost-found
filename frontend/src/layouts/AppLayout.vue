<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  ArrowDown,
  Bell,
  Expand,
  Fold,
  Menu,
  Setting,
  SwitchButton,
  User,
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { groups } from '../config/navigation'
import { session, signOut } from '../stores/session'
import BrandLogo from '../components/common/BrandLogo.vue'
import AppNavigation from '../components/navigation/AppNavigation.vue'
import { refreshUnreadCount, setUnreadCount, unreadCount } from '../stores/notifications'
import { preferences, updatePreferences } from '../stores/preferences'

const route = useRoute()
const router = useRouter()
const mobileQuery = window.matchMedia('(max-width: 760px)')
const isMobile = ref(mobileQuery.matches)
const drawerOpen = ref(false)
const visibleGroups = computed(() =>
  groups.filter((g) => !g.admin || session.user?.role === 'ADMIN'),
)
let notificationsTimer
onMounted(() => {
  mobileQuery.addEventListener('change', updateViewport)
  refreshUnreadCount()
  notificationsTimer = setInterval(refreshUnreadCount, 30000)
})
onUnmounted(() => {
  mobileQuery.removeEventListener('change', updateViewport)
  clearInterval(notificationsTimer)
  setUnreadCount(0)
})
watch(
  () => route.fullPath,
  () => {
    drawerOpen.value = false
    refreshUnreadCount()
  },
)
function updateViewport(event) {
  isMobile.value = event.matches
  if (!event.matches) drawerOpen.value = false
}
function toggleSidebar() {
  updatePreferences({ sidebarCollapsed: !preferences.sidebarCollapsed })
}
async function handleCommand(command) {
  if (command === 'profile') return router.push('/profile')
  if (command === 'preferences')
    return router.push({ path: '/profile', query: { tab: 'appearance' } })
  if (command !== 'logout') return
  try {
    await ElMessageBox.confirm('确定退出当前账号？', '退出登录', { type: 'warning' })
    await signOut()
    await router.replace('/login')
  } catch (e) {
    if (e instanceof Error) ElMessage.error(e.message)
  }
}
</script>

<template>
  <div class="app-layout">
    <header class="topbar">
      <div class="topbar-start">
        <el-button
          v-if="isMobile"
          text
          class="topbar-icon"
          aria-label="打开主导航"
          aria-haspopup="dialog"
          :aria-expanded="drawerOpen"
          @click="drawerOpen = true"
        >
          <el-icon :size="21"><Menu /></el-icon>
        </el-button>
        <router-link to="/home" class="topbar-brand">
          <div class="brand-mark"><BrandLogo /></div>
          <div class="topbar-title">校园失物招领系统</div>
        </router-link>
      </div>
      <div class="topbar-actions">
        <el-badge :value="unreadCount" :max="99" :hidden="unreadCount === 0">
          <el-button
            text
            class="topbar-icon"
            @click="router.push('/messages')"
            aria-label="站内消息"
          >
            <el-icon :size="20"><Bell /></el-icon>
          </el-button>
        </el-badge>
        <span class="topbar-divider"></span>
        <el-dropdown trigger="click" @command="handleCommand">
          <button type="button" class="account-button" aria-label="账户菜单">
            <span class="avatar">{{ session.user?.displayName?.slice(0, 1) || '用' }}</span>
            <span class="account-text"
              ><strong>{{ session.user?.displayName }}</strong
              ><small>{{ session.user?.role === 'ADMIN' ? '系统管理员' : '普通用户' }}</small></span
            >
            <el-icon><ArrowDown /></el-icon>
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile" :icon="User">个人中心</el-dropdown-item>
              <el-dropdown-item command="preferences" :icon="Setting">个性化设置</el-dropdown-item>
              <el-dropdown-item command="logout" :icon="SwitchButton" divided
                >退出登录</el-dropdown-item
              >
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <div class="app-body">
      <aside
        v-if="!isMobile"
        class="sidebar"
        :class="{ collapsed: preferences.sidebarCollapsed }"
        :data-sidebar="preferences.sidebarStyle"
      >
        <div class="sidebar-toggle">
          <button
            type="button"
            :aria-label="preferences.sidebarCollapsed ? '展开导航' : '收起导航'"
            :aria-expanded="!preferences.sidebarCollapsed"
            @click="toggleSidebar"
          >
            <el-icon :size="20"
              ><Expand v-if="preferences.sidebarCollapsed" /><Fold v-else
            /></el-icon>
            <span v-if="!preferences.sidebarCollapsed">收起菜单</span>
          </button>
        </div>
        <AppNavigation
          :groups="visibleGroups"
          :collapsed="preferences.sidebarCollapsed"
          :appearance="preferences.sidebarStyle"
        />
      </aside>
      <main class="workspace">
        <div class="workspace-content">
          <div v-if="route.path !== '/home'" class="breadcrumb-bar">
            <el-breadcrumb separator="/">
              <el-breadcrumb-item :to="{ path: '/home' }">首页</el-breadcrumb-item>
              <el-breadcrumb-item>{{ route.meta.group }}</el-breadcrumb-item>
              <el-breadcrumb-item>{{ route.meta.title }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>
          <router-view :key="route.fullPath" />
        </div>
      </main>
    </div>
    <el-drawer
      v-if="isMobile"
      v-model="drawerOpen"
      direction="ltr"
      size="min(290px, 85vw)"
      title="主导航"
      append-to-body
      class="navigation-drawer"
    >
      <AppNavigation
        :groups="visibleGroups"
        :appearance="preferences.sidebarStyle"
        @select="drawerOpen = false"
      />
    </el-drawer>
  </div>
</template>
