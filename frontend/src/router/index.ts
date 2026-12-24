import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AppShell from '@/layouts/AppShell.vue'

// Named dynamic loaders so sidebar hover / idle prefetch reuses the exact same chunks
const routeLoaders: Record<string, () => Promise<unknown>> = {
  '/workbench': () => import('@/views/WorkbenchView.vue'),
  '/ai-hub': () => import('@/views/AiHubView.vue'),
  '/member1/customers': () => import('@/views/member1/Customer360View.vue'),
  '/member1/team-products': () => import('@/views/member1/TeamProductView.vue'),
  '/member1/company-info': () => import('@/views/member1/CompanyInfoView.vue'),
  '/member1/daily-oa': () => import('@/views/member1/DailyOaView.vue'),
  '/member2/opportunities': () => import('@/views/member2/OpportunityHubView.vue'),
  '/member2/pricing': () => import('@/views/member2/PricingQuoteView.vue'),
  '/member2/inventory': () => import('@/views/member2/InventoryReduceView.vue'),
  '/member2/bids': () => import('@/views/member2/BidManageView.vue'),
  '/member3/contracts': () => import('@/views/member3/ContractListView.vue'),
  '/member3/execution': () => import('@/views/member3/ContractExecutionView.vue'),
  '/member3/receivables': () => import('@/views/member3/ReceivablesView.vue'),
  '/member3/bi': () => import('@/views/member3/BiOverviewView.vue'),
  '/member4/orders': () => import('@/views/member4/AfterSalesOrderView.vue'),
  '/member4/repairs': () => import('@/views/member4/RepairAndReduceView.vue'),
  '/member4/4s-hub': () => import('@/views/member4/FourSHubView.vue'),
  '/member4/iot-monitor': () => import('@/views/member4/IotMonitorView.vue')
}

const prefetched = new Set<string>()

export function prefetchRoute(path: string) {
  if (prefetched.has(path)) return
  const loader = routeLoaders[path]
  if (!loader) return
  prefetched.add(path)
  loader().catch(() => {
    prefetched.delete(path)
  })
}

export function prefetchAllBusinessRoutes() {
  // Warm lightweight business pages first, then heavier chart views last
  const lightFirst = [
    '/workbench',
    '/ai-hub',
    '/member3/contracts',
    '/member3/receivables',
    '/member3/execution',
    '/member1/customers',
    '/member1/company-info',
    '/member1/team-products',
    '/member1/daily-oa',
    '/member2/opportunities',
    '/member2/pricing',
    '/member2/inventory',
    '/member2/bids',
    '/member4/orders',
    '/member4/repairs',
    '/member4/4s-hub',
    '/member3/bi',
    '/member4/iot-monitor'
  ]
  lightFirst.forEach((p, idx) => {
    window.setTimeout(() => {
      prefetchRoute(p)
    }, 350 + idx * 140)
  })
}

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
          component: routeLoaders['/workbench'] as () => Promise<any>,
          meta: { title: '工作台' }
        },
        {
          path: 'ai-hub',
          name: 'ai-hub',
          component: routeLoaders['/ai-hub'] as () => Promise<any>,
          meta: { title: 'AI 智能中枢' }
        },
        {
          path: 'member1',
          redirect: '/member1/customers'
        },
        {
          path: 'member1/customers',
          name: 'member1-customers',
          component: routeLoaders['/member1/customers'] as () => Promise<any>,
          meta: { title: '客户档案与360°全景' }
        },
        {
          path: 'member1/team-products',
          name: 'member1-team-products',
          component: routeLoaders['/member1/team-products'] as () => Promise<any>,
          meta: { title: '团队调动与产品档案' }
        },
        {
          path: 'member1/company-info',
          name: 'member1-company-info',
          component: routeLoaders['/member1/company-info'] as () => Promise<any>,
          meta: { title: '公司信息与资料中心' }
        },
        {
          path: 'member1/daily-oa',
          name: 'member1-daily-oa',
          component: routeLoaders['/member1/daily-oa'] as () => Promise<any>,
          meta: { title: '营销去向与周报协同' }
        },
        {
          path: 'member2',
          redirect: '/member2/opportunities'
        },
        {
          path: 'member2/opportunities',
          name: 'member2-opportunities',
          component: routeLoaders['/member2/opportunities'] as () => Promise<any>,
          meta: { title: '客户来访与销售机会' }
        },
        {
          path: 'member2/pricing',
          name: 'member2-pricing',
          component: routeLoaders['/member2/pricing'] as () => Promise<any>,
          meta: { title: '价格本与快速报价' }
        },
        {
          path: 'member2/inventory',
          name: 'member2-inventory',
          component: routeLoaders['/member2/inventory'] as () => Promise<any>,
          meta: { title: '销售库存与呆滞降库' }
        },
        {
          path: 'member2/bids',
          name: 'member2-bids',
          component: routeLoaders['/member2/bids'] as () => Promise<any>,
          meta: { title: '投标审批与总结归档' }
        },
        {
          path: 'member3/contracts',
          name: 'member3-contracts',
          component: routeLoaders['/member3/contracts'] as () => Promise<any>,
          meta: { title: '合同管理与审批' }
        },
        {
          path: 'member3/execution',
          name: 'member3-execution',
          component: routeLoaders['/member3/execution'] as () => Promise<any>,
          meta: { title: '生产执行跟踪' }
        },
        {
          path: 'member3/receivables',
          name: 'member3-receivables',
          component: routeLoaders['/member3/receivables'] as () => Promise<any>,
          meta: { title: '应收账款核销' }
        },
        {
          path: 'member3/bi',
          name: 'member3-bi',
          component: routeLoaders['/member3/bi'] as () => Promise<any>,
          meta: { title: '经营决策分析' }
        },
        {
          path: 'member4',
          redirect: '/member4/orders'
        },
        {
          path: 'member4/orders',
          name: 'member4-orders',
          component: routeLoaders['/member4/orders'] as () => Promise<any>,
          meta: { title: '售后工单与闭环评价' }
        },
        {
          path: 'member4/repairs',
          name: 'member4-repairs',
          component: routeLoaders['/member4/repairs'] as () => Promise<any>,
          meta: { title: '返厂维修与零件降库' }
        },
        {
          path: 'member4/4s-hub',
          name: 'member4-4s-hub',
          component: routeLoaders['/member4/4s-hub'] as () => Promise<any>,
          meta: { title: '4S设备台账与维保库' }
        },
        {
          path: 'member4/iot-monitor',
          name: 'member4-iot-monitor',
          component: routeLoaders['/member4/iot-monitor'] as () => Promise<any>,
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
