import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/login/LoginView.vue'),
      meta: { title: '登录' },
    },
    {
      path: '/',
      component: () => import('@/views/home/HomeView.vue'),
      meta: { title: '首页', requiresAuth: true },
      children: [
        {
          path: '',
          redirect: '/chat',
        },
        {
          path: '/chat',
          name: 'Chat',
          component: () => import('@/views/chat/ChatView.vue'),
          meta: { title: 'AI聊天' },
        },
        {
          path: '/correction',
          name: 'Correction',
          component: () => import('@/views/correction/DocCorrectionView.vue'),
          meta: { title: '文档纠错' },
        },
        {
          path: '/correction/history',
          name: 'CorrectionHistory',
          component: () => import('@/views/correction/CorrectionHistoryView.vue'),
          meta: { title: '审核历史' },
        },
        {
          path: '/correction/review/:id',
          name: 'CorrectionReview',
          component: () => import('@/views/correction/CorrectionReviewView.vue'),
          meta: { title: '文档审核' },
        },
        // ===== 智能审核模块 =====
        {
          path: '/review',
          name: 'Review',
          component: () => import('@/views/review/ReviewTaskView.vue'),
          meta: { title: '智能审核' },
        },
        {
          path: '/review/task/:id',
          name: 'ReviewDetail',
          component: () => import('@/views/review/ReviewDetailView.vue'),
          meta: { title: '审核详情' },
        },
        {
          path: '/review/rules',
          name: 'ReviewRules',
          component: () => import('@/views/review/RuleConfigView.vue'),
          meta: { title: '审核规则配置' },
        },
      ],
    },
  ],
})

// 路由守卫：检查登录状态
router.beforeEach((to, _from, next) => {
  const token = localStorage.getItem('token')
  document.title = (to.meta.title as string) ? `${to.meta.title} - 小智办公助手` : '小智办公助手'

  if (to.meta.requiresAuth && !token) {
    next('/login')
  } else if (to.path === '/login' && token) {
    next('/')
  } else {
    next()
  }
})

export default router
