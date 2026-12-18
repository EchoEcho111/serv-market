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
          redirect: '/member1/customers'
        },
        {
          path: 'member1/customers',
          name: 'member1-customers',
          component: () => import('@/views/member1/Customer360View.vue'),
          meta: { title: '客户档案与360°全景' }
        },
        {
          path: 'member1/team-products',
          name: 'member1-team-products',
          component: () => import('@/views/member1/TeamProductView.vue'),
          meta: { title: '团队调动与产品档案' }
        },
        {
          path: 'member1/company-info',
          name: 'member1-company-info',
          component: () => import('@/views/member1/CompanyInfoView.vue'),
          meta: { title: '公司信息与资料中心' }
        },
        {
          path: 'member1/daily-oa',
          name: 'member1-daily-oa',
          component: () => import('@/views/member1/DailyOaView.vue'),
          meta: { title: '营销去向与周报协同' }
        },
        {
          path: 'member2',
          redirect: '/member2/opportunities'
        },
        {
          path: 'member2/opportunities',
          name: 'member2-opportunities',
          component: () => import('@/views/member2/OpportunityHubView.vue'),
          meta: { title: '客户来访与销售机会' }
        },
        {
          path: 'member2/pricing',
          name: 'member2-pricing',
          component: () => import('@/views/member2/PricingQuoteView.vue'),
          meta: { title: '价格本与快速报价' }
        },
        {
          path: 'member2/inventory',
          name: 'member2-inventory',
          component: () => import('@/views/member2/InventoryReduceView.vue'),
          meta: { title: '销售库存与呆滞降库' }
        },
        {
          path: 'member2/bids',
          name: 'member2-bids',
          component: () => import('@/views/member2/BidManageView.vue'),
          meta: { title: '投标审批与总结归档' }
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
          redirect: '/member4/orders'
        },
        {
          path: 'member4/orders',
          name: 'member4-orders',
          component: () => import('@/views/member4/AfterSalesOrderView.vue'),
          meta: { title: '售后工单与闭环评价' }
        },
        {
          path: 'member4/repairs',
          name: 'member4-repairs',
          component: () => import('@/views/member4/RepairAndReduceView.vue'),
          meta: { title: '返厂维修与零件降库' }
        },
        {
          path: 'member4/4s-hub',
          name: 'member4-4s-hub',
          component: () => import('@/views/member4/FourSHubView.vue'),
          meta: { title: '4S设备台账与维保库' }
        },
        {
          path: 'member4/iot-monitor',
          name: 'member4-iot-monitor',
          component: () => import('@/views/member4/IotMonitorView.vue'),
          meta: { title: '远程监控与专家诊断' }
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
