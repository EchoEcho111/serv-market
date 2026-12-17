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
          meta: { title: '全链路工作台', moduleCode: 'SYS' }
        },
        {
          path: 'member1',
          name: 'member1',
          component: () => import('@/views/member1/Member1PlaceholderView.vue'),
          meta: { title: '基础信息与企业协同（成员1）', moduleCode: '4.1/4.7/4.8' }
        },
        {
          path: 'member2',
          name: 'member2',
          component: () => import('@/views/member2/Member2PlaceholderView.vue'),
          meta: { title: '售前营销与价格报价（成员2）', moduleCode: '4.2/4.4' }
        },
        {
          path: 'member3/contracts',
          name: 'member3-contracts',
          component: () => import('@/views/member3/ContractListView.vue'),
          meta: { title: '合同基本信息与四级审批', moduleCode: '4.3.1' }
        },
        {
          path: 'member3/execution',
          name: 'member3-execution',
          component: () => import('@/views/member3/ContractExecutionView.vue'),
          meta: { title: '合同生产执行动态追踪', moduleCode: '4.3.2' }
        },
        {
          path: 'member3/receivables',
          name: 'member3-receivables',
          component: () => import('@/views/member3/ReceivablesView.vue'),
          meta: { title: '应收账款与FIFO自动核销', moduleCode: '4.5' }
        },
        {
          path: 'member3/bi',
          name: 'member3-bi',
          component: () => import('@/views/member3/BiOverviewView.vue'),
          meta: { title: '经营决策分析BI指挥大屏', moduleCode: 'BI' }
        },
        {
          path: 'member4',
          name: 'member4',
          component: () => import('@/views/member4/Member4PlaceholderView.vue'),
          meta: { title: '售后服务与设备运维（成员4）', moduleCode: '4.6' }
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
