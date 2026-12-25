const APP_NAME = '面试帮'

import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', component: () => import('@/views/Login.vue'), meta: { title: '登录' } },
  { path: '/register', component: () => import('@/views/Register.vue'), meta: { title: '注册' } },
  {
    path: '/',
    component: () => import('@/layout/Layout.vue'),
    redirect: '/home',
    children: [
      { path: 'home', component: () => import('@/views/Home.vue'), meta: { title: '首页' } },
      // 简历管理已并入个人中心，保留独立入口以兼容旧链接
      { path: 'resume', component: () => import('@/views/ResumeList.vue'), meta: { title: '简历管理' } },
      { path: 'resume/:id', component: () => import('@/views/ResumeDetail.vue'), meta: { title: '简历详情' } },
      { path: 'interview', component: () => import('@/views/InterviewList.vue'), meta: { title: '模拟面试' } },
      { path: 'interview/:id', component: () => import('@/views/InterviewChat.vue'), meta: { title: '面试进行中' } },
      { path: 'community', component: () => import('@/views/Community.vue'), meta: { title: '面试心得' } },
      { path: 'community/:id', component: () => import('@/views/CommunityDetail.vue'), meta: { title: '心得详情' } },
      { path: 'question', component: () => import('@/views/QuestionBank.vue'), meta: { title: '面试题库' } },
      { path: 'jd', component: () => import('@/views/JdList.vue'), meta: { title: '岗位库' } },
      { path: 'jd/:id', component: () => import('@/views/JdDetail.vue'), meta: { title: '岗位详情' } },
      { path: 'member', component: () => import('@/views/Member.vue'), meta: { title: '会员中心' } },
      { path: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心' } }
    ]
  },
  {
    path: '/admin',
    component: () => import('@/views/admin/AdminLayout.vue'),
    redirect: '/admin/dashboard',
    meta: { requiresAdmin: true },
    children: [
      { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '数据看板' } },
      { path: 'users', component: () => import('@/views/admin/UserManage.vue'), meta: { title: '用户管理' } },
      { path: 'orders', component: () => import('@/views/admin/OrderManage.vue'), meta: { title: '订单管理' } },
      { path: 'questions', component: () => import('@/views/admin/QuestionManage.vue'), meta: { title: '题库管理' } },
      { path: 'jd', component: () => import('@/views/admin/JdManage.vue'), meta: { title: '岗位管理' } },
      { path: 'notice', component: () => import('@/views/admin/NoticeManage.vue'), meta: { title: '公告管理' } },
      { path: 'banner', component: () => import('@/views/admin/BannerManage.vue'), meta: { title: '轮播图管理' } },
      { path: 'feedback', component: () => import('@/views/admin/FeedbackManage.vue'), meta: { title: '反馈处理' } }
    ]
  },
  { path: '/assist', component: () => import('@/views/AssistInterview.vue'), meta: { title: '真人面试辅助' } },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('accessToken')
  if (to.path === '/login' || to.path === '/register') {
    if (token && to.path === '/login') {
      next('/')
    } else {
      next()
    }
    return
  }
  if (!token) {
    next('/login')
    return
  }
  if (to.meta.requiresAdmin) {
    const user = JSON.parse(localStorage.getItem('userInfo') || 'null')
    if (!user || user.role !== 0) {
      next('/')
      return
    }
  }
  next()
})

router.afterEach((to) => {
  document.title = (to.meta.title ? to.meta.title + ' - ' : '') + APP_NAME
})

export default router
