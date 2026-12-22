import { createRouter, createWebHistory } from 'vue-router'
import Login from '../views/Login.vue'
import Layout from '../layouts/AppLayout.vue'
import Home from '../views/Home.vue'
import Profile from '../views/Profile.vue'
import Users from '../views/Users.vue'
import ModulePage from '../views/ModulePage.vue'
import { groups } from '../config/navigation'
import { session, loadSession } from '../stores/session'

const components = { '/home': Home, '/profile': Profile, '/admin/users': Users }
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
    { path: '/', component: Layout, children: [{ path: '', redirect: '/home' }, ...children] },
    { path: '/:pathMatch(.*)*', redirect: '/home' },
  ],
})
router.beforeEach(async (to) => {
  if (!session.loaded) await loadSession()
  if (to.meta.public) return session.user ? '/home' : true
  if (!session.user) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.meta.admin && session.user.role !== 'ADMIN') return '/home'
  return true
})
router.afterEach((to) => {
  document.title = (to.meta.title || '首页') + ' · 校园失物招领系统'
})
export default router
