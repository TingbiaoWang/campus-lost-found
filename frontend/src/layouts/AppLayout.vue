<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, Bell, Expand, Fold, SwitchButton, User } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { groups } from '../config/navigation'
import { session, signOut } from '../stores/session'
import BrandLogo from '../components/common/BrandLogo.vue'
import { refreshUnreadCount, setUnreadCount, unreadCount } from '../stores/notifications'

const route = useRoute()
const router = useRouter()
const collapsed = ref(localStorage.getItem('campusSidebar') === 'collapsed')
const visibleGroups = computed(() =>
  groups.filter((g) => !g.admin || session.user?.role === 'ADMIN'),
)
let notificationsTimer
onMounted(() => {
  refreshUnreadCount()
  notificationsTimer = setInterval(refreshUnreadCount, 30000)
})
onUnmounted(() => {
  clearInterval(notificationsTimer)
  setUnreadCount(0)
})
watch(
  () => route.path,
  () => refreshUnreadCount(),
)
function toggleSidebar() {
  collapsed.value = !collapsed.value
  localStorage.setItem('campusSidebar', collapsed.value ? 'collapsed' : 'expanded')
}
async function handleCommand(command) {
  if (command === 'profile') return router.push('/profile')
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
      <router-link to="/home" class="topbar-brand">
        <div class="brand-mark">
          <BrandLogo />
        </div>
        <div>
          <div class="topbar-title">校园失物招领系统</div>
        </div>
      </router-link>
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
          <button class="account-button">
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
              <el-dropdown-item command="logout" :icon="SwitchButton" divided
                >退出登录</el-dropdown-item
              >
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </header>
    <div class="app-body">
      <aside class="sidebar" :class="{ collapsed }">
        <div class="sidebar-toggle">
          <button @click="toggleSidebar" :aria-label="collapsed ? '展开导航' : '收起导航'">
            <el-icon :size="20"><Expand v-if="collapsed" /><Fold v-else /></el-icon
            ><span v-if="!collapsed">收起菜单</span>
          </button>
        </div>
        <el-menu
          :default-active="route.path"
          :collapse="collapsed"
          :collapse-transition="false"
          router
          class="sidebar-menu"
        >
          <el-menu-item-group
            v-for="group in visibleGroups"
            :key="group.label"
            :title="collapsed ? '' : group.label"
          >
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon
              ><template #title>{{ item.title }}</template>
            </el-menu-item>
          </el-menu-item-group>
        </el-menu>
      </aside>
      <main class="workspace">
        <div class="breadcrumb-bar">
          <el-breadcrumb separator="/"
            ><el-breadcrumb-item :to="{ path: '/home' }">首页</el-breadcrumb-item
            ><el-breadcrumb-item v-if="route.path !== '/home'">{{
              route.meta.group
            }}</el-breadcrumb-item
            ><el-breadcrumb-item v-if="route.path !== '/home'">{{
              route.meta.title
            }}</el-breadcrumb-item></el-breadcrumb
          >
        </div>
        <div class="workspace-content"><router-view :key="route.fullPath" /></div>
      </main>
    </div>
  </div>
</template>
