import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/user'

import ReaderLayout from '../layout/ReaderLayout.vue'
import AdminLayout from '../layout/AdminLayout.vue'
import LoginView from '../views/login/LoginView.vue'
import CatalogView from '../views/catalog/CatalogView.vue'
import BookDetailView from '../views/catalog/BookDetailView.vue'
import MyLoansView from '../views/loans/MyLoansView.vue'
import GuideView from '../views/guide/GuideView.vue'
import EventsView from '../views/events/EventsView.vue'
import AssistantView from '../views/assistant/AssistantView.vue'
import BookAdminView from '../views/admin/BookAdminView.vue'
import EventAdminView from '../views/admin/EventAdminView.vue'
import LoanDeskView from '../views/admin/LoanDeskView.vue'
import SpaceAdminView from '../views/admin/SpaceAdminView.vue'

const routes = [
  {
    path: '/login',
    component: LoginView,
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: ReaderLayout,
    children: [
      { path: '', redirect: '/catalog' },
      { path: 'catalog', component: CatalogView, meta: { title: '图书目录' } },
      { path: 'catalog/:id', component: BookDetailView, meta: { title: '书目详情' } },
      { path: 'loans', component: MyLoansView, meta: { title: '我的借阅' } },
      { path: 'guide', component: GuideView, meta: { title: '楼层导览' } },
      { path: 'events', component: EventsView, meta: { title: '馆内活动' } },
      { path: 'assistant', component: AssistantView, meta: { title: '智能咨询' } }
    ]
  },
  {
    path: '/admin',
    component: AdminLayout,
    meta: { role: 'LIBRARIAN' },
    children: [
      { path: '', redirect: '/admin/books' },
      { path: 'books', component: BookAdminView, meta: { title: '图书管理', subtitle: '新增书目、查询与修改，同步维护馆藏副本' } },
      { path: 'events', component: EventAdminView, meta: { title: '馆内活动管理', subtitle: '发布讲座与展览，修改时间或场地后读者端同步更新' } },
      { path: 'loans', component: LoanDeskView, meta: { title: '借还工作台', subtitle: '扫描或输入读者号与条码，办理借出和归还' } },
      { path: 'spaces', component: SpaceAdminView, meta: { title: '馆藏与空间维护', subtitle: '维护区域开放状态、边界与开放规则' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/catalog' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  const user = useUserStore()

  if (to.meta.public) {
    if (user.isLoggedIn && to.path === '/login') {
      return user.isLibrarian ? '/admin/books' : '/catalog'
    }
    return true
  }

  if (!user.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }

  const needsLibrarian = to.matched.some((record) => record.meta.role === 'LIBRARIAN')
  if (needsLibrarian && !user.isLibrarian) {
    return '/catalog'
  }
  return true
})

export default router
