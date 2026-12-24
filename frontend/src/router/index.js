import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Layout from '../layouts/AppLayout.vue'
import Home from '../views/Home.vue'
import Profile from '../views/Profile.vue'
import Users from '../views/Users.vue'
import ModulePage from '../views/ModulePage.vue'
import ReportList from '../views/report/ReportList.vue'
import ReportPublish from '../views/report/ReportPublish.vue'
import ReportManagement from '../views/report/ReportManagement.vue'
import DictionaryManagement from '../views/report/DictionaryManagement.vue'
import ReportLogs from '../views/report/ReportLogs.vue'
import { groups } from '../config/navigation'
import { session, loadSession } from '../stores/session'
import { preferences } from '../stores/preferences'

const components = {
  '/home': Home,
  '/profile': Profile,
  '/admin/users': Users,
  '/lost': ReportList,
  '/found': ReportList,
  '/publish': ReportPublish,
  '/my-reports': ReportManagement,
  '/admin/reviews': ReportManagement,
  '/admin/dictionaries': DictionaryManagement,
  '/admin/logs': ReportLogs,
  '/admin/statistics': () => import('../views/statistics/AdminStatistics.vue'),
  '/admin/archive': () => import('../views/report/ArchiveManagement.vue'),
  '/matches': () => import('../views/matching/MatchingRecommendations.vue'),
  '/admin/matching': () => import('../views/matching/MatchingRules.vue'),
  '/claims': () => import('../views/claim/ClaimList.vue'),
  '/admin/complaints': () => import('../views/claim/ClaimList.vue'),
  '/messages': () => import('../views/notification/NotificationInbox.vue'),
}
const children = groups.flatMap((group) =>
  group.items.map((item) => ({
    path: item.path.slice(1),
    component: components[item.path] || ModulePage,
    meta: {
      title: item.title,
      group: group.label,
      admin: !!group.admin,
      description: item.description || '',
    },
  })),
)
const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: Login, meta: { public: true, title: '登录' } },
    {
      path: '/',
      component: Layout,
      children: [{ path: '', name: 'start', component: Home }, ...children],
    },
    { path: '/:pathMatch(.*)*', redirect: '/home' },
  ],
})
router.beforeEach(async (to) => {
  if (!session.loaded) await loadSession()
  if (to.meta.public) return session.user ? preferences.startPage : true
  if (!session.user) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.name === 'start') return preferences.startPage
  if (to.meta.admin && session.user.role !== 'ADMIN') return '/home'
  return true
})
router.afterEach((to) => {
  document.title = (to.meta.title || '首页') + ' · 校园失物招领系统'
})
export default router
