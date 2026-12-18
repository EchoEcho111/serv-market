import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AppShell from '@/layouts/AppShell.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true, title: '系统登录' }
    },
    {
      path: '/',
      component: AppShell,
      redirect: '/workbench',
      children: [
        {
          path: 'workbench',
          name: 'workbench',
          component: () => import('@/views/WorkbenchView.vue'),
          meta: { title: '工作台' }
        },
        {
          path: 'member1',
          name: 'member1',
          component: () => import('@/views/member1/Member1PlaceholderView.vue'),
          meta: { title: '基础信息与日常协同' }
        },
        {
          path: 'member2',
          name: 'member2',
          component: () => import('@/views/member2/Member2PlaceholderView.vue'),
          meta: { title: '销售管理与价格本' }
        },
        {
          path: 'member3/contracts',
          name: 'member3-contracts',
          component: () => import('@/views/member3/ContractListView.vue'),
          meta: { title: '合同管理与审批' }
        },
        {
          path: 'member3/execution',
          name: 'member3-execution',
          component: () => import('@/views/member3/ContractExecutionView.vue'),
          meta: { title: '生产执行跟踪' }
        },
        {
          path: 'member3/receivables',
          name: 'member3-receivables',
          component: () => import('@/views/member3/ReceivablesView.vue'),
          meta: { title: '应收账款核销' }
        },
        {
          path: 'member3/bi',
          name: 'member3-bi',
          component: () => import('@/views/member3/BiOverviewView.vue'),
          meta: { title: '经营决策分析' }
        },
        {
          path: 'member4',
          name: 'member4',
          component: () => import('@/views/member4/Member4PlaceholderView.vue'),
          meta: { title: '售后4S与远程监控' }
        }
      ]
    }
  ]
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (!to.meta.public && !auth.isAuthenticated) {
    return { path: '/login' }
  }
  if (to.path === '/login' && auth.isAuthenticated) {
    return { path: '/workbench' }
  }
})

export default router
