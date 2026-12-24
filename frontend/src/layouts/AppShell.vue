<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { prefetchRoute } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { fetchHealth, fetchSystemOverview } from '@/api/servMarket'
import AiCopilotDrawer from '@/components/AiCopilotDrawer.vue'
import {
  AlertTriangle,
  Award,
  BarChart3,
  Bell,
  Boxes,
  Briefcase,
  Building2,
  CalendarRange,
  CheckCircle2,
  ChevronRight,
  ClipboardList,
  Command,
  Cpu,
  FileSignature,
  LayoutGrid,
  LogOut,
  Megaphone,
  Menu,
  PanelLeftClose,
  PanelLeftOpen,
  Radio,
  Search,
  ShieldCheck,
  Sparkles,
  Tags,
  Users,
  Wallet,
  WifiOff,
  Wrench,
  X
} from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const healthUp = ref(true)
const overdueAlertCount = ref(0)
const notifyOpen = ref(false)
const copilotOpen = ref(false)
const collapsed = ref(localStorage.getItem('cqpb_rail_collapsed') === '1')
const mobileNavOpen = ref(false)

const cmdOpen = ref(false)
const cmdQuery = ref('')
const cmdActiveIdx = ref(0)
const cmdInput = ref<HTMLInputElement | null>(null)
const desktopNavRef = ref<HTMLElement | null>(null)
const navSliderY = ref(0)
const navSliderH = ref(38)
const navSliderVisible = ref(false)
const navSliderAnimated = ref(false)
const pendingPath = ref<string | null>(null)
const isNavigating = ref(false)
let navDelayTimer: number | null = null

const activeNavPath = computed(() => pendingPath.value || route.path)

function onNavClick(to: string) {
  prefetchRoute(to)
  if (to !== route.path) {
    pendingPath.value = to
    syncNavSlider(true)
  }
}

const removeBeforeHook = router.beforeEach((to, from) => {
  if (to.path !== from.path) {
    pendingPath.value = to.path
    if (navDelayTimer !== null) window.clearTimeout(navDelayTimer)
    navDelayTimer = window.setTimeout(() => {
      isNavigating.value = true
    }, 90)
  }
})

const removeAfterHook = router.afterEach(() => {
  if (navDelayTimer !== null) {
    window.clearTimeout(navDelayTimer)
    navDelayTimer = null
  }
  isNavigating.value = false
  pendingPath.value = null
})

const navSliderStyle = computed(() => ({
  transform: `translate3d(0, ${navSliderY.value}px, 0)`,
  height: `${navSliderH.value}px`,
  opacity: navSliderVisible.value ? 1 : 0,
  transition: navSliderAnimated.value
    ? 'transform 260ms var(--ease-apple), height 200ms var(--ease-apple), opacity 160ms var(--ease-apple)'
    : 'none'
}))

function syncNavSlider(animate = true) {
  nextTick(() => {
    const navEl = desktopNavRef.value
    if (!navEl) return
    const activeEl = navEl.querySelector('.nav-item.active') as HTMLElement | null
    if (!activeEl) {
      navSliderVisible.value = false
      return
    }
    const navRect = navEl.getBoundingClientRect()
    const itemRect = activeEl.getBoundingClientRect()
    navSliderY.value = itemRect.top - navRect.top + navEl.scrollTop
    navSliderH.value = itemRect.height
    navSliderAnimated.value = animate && navSliderVisible.value
    navSliderVisible.value = true
  })
}

const navGroups = [
  {
    label: '总览',
    items: [
      { to: '/workbench', title: '工作台', icon: LayoutGrid },
      { to: '/ai-hub', title: 'AI 智能中枢', icon: Sparkles }
    ]
  },
  {
    label: '基础与协同',
    items: [
      { to: '/member1/customers', title: '客户档案与360°全景', icon: Building2 },
      { to: '/member1/team-products', title: '团队调动与产品档案', icon: Users },
      { to: '/member1/company-info', title: '公司信息与资料中心', icon: Megaphone },
      { to: '/member1/daily-oa', title: '营销去向与周报协同', icon: CalendarRange }
    ]
  },
  {
    label: '售前营销',
    items: [
      { to: '/member2/opportunities', title: '客户来访与销售机会', icon: Briefcase },
      { to: '/member2/pricing', title: '价格本与快速报价', icon: Tags },
      { to: '/member2/inventory', title: '销售库存与呆滞降库', icon: Boxes },
      { to: '/member2/bids', title: '投标审批与总结归档', icon: Award }
    ]
  },
  {
    label: '合同与财务',
    items: [
      { to: '/member3/contracts', title: '合同管理与审批', icon: FileSignature },
      { to: '/member3/execution', title: '生产执行跟踪', icon: Cpu },
      { to: '/member3/receivables', title: '应收账款核销', icon: Wallet },
      { to: '/member3/bi', title: '经营决策分析', icon: BarChart3 }
    ]
  },
  {
    label: '售后服务',
    items: [
      { to: '/member4/orders', title: '售后工单与闭环评价', icon: ClipboardList },
      { to: '/member4/repairs', title: '返厂维修与零件降库', icon: Wrench },
      { to: '/member4/4s-hub', title: '4S设备台账与维保库', icon: ShieldCheck },
      { to: '/member4/iot-monitor', title: '远程监控与专家诊断', icon: Radio }
    ]
  }
]

const userInitial = computed(() => (auth.user?.realName || '用').slice(0, 1))

const currentSectionLabel = computed(() => {
  for (const g of navGroups) {
    if (g.items.some((i) => i.to === route.path)) return g.label
  }
  return '总览'
})

const filteredNavs = computed(() => {
  const q = cmdQuery.value.trim().toLowerCase()
  const flat = navGroups.flatMap((g) => g.items.map((it) => ({ ...it, group: g.label })))
  if (!q) return flat
  return flat.filter(
    (it) => it.title.toLowerCase().includes(q) || it.group.toLowerCase().includes(q)
  )
})

watch(cmdQuery, () => {
  cmdActiveIdx.value = 0
})

watch(
  () => route.path,
  () => {
    mobileNavOpen.value = false
    notifyOpen.value = false
    syncNavSlider(true)
  }
)

watch(collapsed, () => {
  syncNavSlider(true)
})

function toggleRail() {
  collapsed.value = !collapsed.value
  localStorage.setItem('cqpb_rail_collapsed', collapsed.value ? '1' : '0')
}

function openCmd() {
  cmdQuery.value = ''
  cmdActiveIdx.value = 0
  cmdOpen.value = true
  nextTick(() => cmdInput.value?.focus())
}

function jumpRoute(to: string) {
  cmdOpen.value = false
  mobileNavOpen.value = false
  router.push(to)
}

function onCmdKeydown(e: KeyboardEvent) {
  if (!filteredNavs.value.length) return
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    cmdActiveIdx.value = (cmdActiveIdx.value + 1) % filteredNavs.value.length
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    cmdActiveIdx.value = (cmdActiveIdx.value - 1 + filteredNavs.value.length) % filteredNavs.value.length
  } else if (e.key === 'Enter') {
    e.preventDefault()
    const target = filteredNavs.value[cmdActiveIdx.value]
    if (target) jumpRoute(target.to)
  }
}

function onKeydown(e: KeyboardEvent) {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    if (cmdOpen.value) {
      cmdOpen.value = false
    } else {
      openCmd()
    }
  } else if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'j') {
    e.preventDefault()
    copilotOpen.value = !copilotOpen.value
  } else if (e.key === 'Escape') {
    if (cmdOpen.value) cmdOpen.value = false
    if (mobileNavOpen.value) mobileNavOpen.value = false
    if (notifyOpen.value) notifyOpen.value = false
    if (copilotOpen.value) copilotOpen.value = false
  }
}

function handleLogout() {
  mobileNavOpen.value = false
  auth.logout()
  router.push('/login')
}

function onDocClick(e: MouseEvent) {
  if (!notifyOpen.value) return
  const target = e.target as HTMLElement | null
  if (!target?.closest('.notify-wrap')) {
    notifyOpen.value = false
  }
}

function onResize() {
  syncNavSlider(false)
}

onMounted(async () => {
  window.addEventListener('keydown', onKeydown)
  window.addEventListener('click', onDocClick)
  window.addEventListener('resize', onResize)
  syncNavSlider(false)
  try {
    const [, overview] = await Promise.all([
      fetchHealth(),
      fetchSystemOverview().catch(() => null)
    ])
    healthUp.value = true
    if (overview) {
      overdueAlertCount.value = overview.overdueArCount || 0
    }
  } catch {
    healthUp.value = false
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  window.removeEventListener('click', onDocClick)
  window.removeEventListener('resize', onResize)
  if (navDelayTimer !== null) window.clearTimeout(navDelayTimer)
  removeBeforeHook()
  removeAfterHook()
})
</script>

<template>
  <div class="shell" :class="{ collapsed }">
    <a href="#main-content" class="skip-link">跳转到主内容</a>

    <!-- Desktop Porcelain Navigation Sidebar -->
    <aside class="rail" aria-label="桌面端侧边导航">
      <div class="brand">
        <div class="brand-mark" aria-hidden="true">
          <svg viewBox="0 0 28 28" width="22" height="22">
            <circle cx="14" cy="3.8" r="1.75" fill="currentColor" />
            <circle cx="21.2" cy="6.8" r="1.75" fill="currentColor" />
            <circle cx="24.2" cy="14" r="1.75" fill="currentColor" />
            <circle cx="21.2" cy="21.2" r="1.75" fill="currentColor" opacity="0.45" />
            <circle cx="14" cy="24.2" r="1.75" fill="currentColor" />
            <circle cx="6.8" cy="21.2" r="1.75" fill="currentColor" />
            <circle cx="3.8" cy="14" r="1.75" fill="currentColor" />
            <circle cx="6.8" cy="6.8" r="1.75" fill="currentColor" opacity="0.45" />
            <circle cx="14" cy="14" r="3.4" fill="var(--accent-hydraulic)" />
          </svg>
        </div>
        <div v-show="!collapsed" class="brand-text">
          <div class="brand-title">重庆水泵厂</div>
          <div class="brand-sub">营销及服务一体化</div>
        </div>
        <button
          type="button"
          class="collapse-btn"
          :title="collapsed ? '展开侧边栏' : '收起侧边栏'"
          :aria-label="collapsed ? '展开侧边栏' : '收起侧边栏'"
          @click="toggleRail"
        >
          <PanelLeftOpen v-if="collapsed" :size="15" aria-hidden="true" />
          <PanelLeftClose v-else :size="15" aria-hidden="true" />
        </button>
      </div>

      <nav ref="desktopNavRef" class="nav desktop-nav" aria-label="主业务导航">
        <span class="nav-slider" :style="navSliderStyle" aria-hidden="true"></span>
        <div v-for="group in navGroups" :key="group.label" class="nav-group">
          <div v-show="!collapsed" class="nav-group-title">{{ group.label }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            class="nav-item"
            :class="{ active: activeNavPath === item.to }"
            :title="collapsed ? item.title : undefined"
            :aria-current="route.path === item.to ? 'page' : undefined"
            @mouseenter="prefetchRoute(item.to)"
            @focus="prefetchRoute(item.to)"
            @click="onNavClick(item.to)"
          >
            <component
              :is="item.icon"
              :size="16"
              :stroke-width="activeNavPath === item.to ? 2.15 : 1.75"
              class="nav-ic"
              aria-hidden="true"
            />
            <span v-show="!collapsed" class="nav-label">{{ item.title }}</span>
          </router-link>
        </div>
      </nav>

      <div class="rail-footer">
        <div class="user-card">
          <div class="avatar" aria-hidden="true">{{ userInitial }}</div>
          <div v-show="!collapsed" class="user-info">
            <div class="user-name">{{ auth.user?.realName }}</div>
            <div class="user-meta">{{ auth.user?.deptName }}</div>
          </div>
          <button
            type="button"
            class="logout-btn"
            title="退出登录"
            aria-label="退出登录"
            @click="handleLogout"
          >
            <LogOut :size="15" aria-hidden="true" />
          </button>
        </div>
      </div>
    </aside>

    <!-- Mobile & Tablet Slide-Over Navigation Drawer (Symmetric Left Sheet) -->
    <Transition name="mobile-drawer">
      <div
        v-if="mobileNavOpen"
        class="mobile-drawer-backdrop"
        role="dialog"
        aria-modal="true"
        aria-label="移动端主导航"
        @click.self="mobileNavOpen = false"
      >
        <div class="mobile-drawer-panel">
          <div class="brand">
            <div class="brand-mark" aria-hidden="true">
              <svg viewBox="0 0 28 28" width="22" height="22">
                <circle cx="14" cy="3.8" r="1.75" fill="currentColor" />
                <circle cx="21.2" cy="6.8" r="1.75" fill="currentColor" />
                <circle cx="24.2" cy="14" r="1.75" fill="currentColor" />
                <circle cx="21.2" cy="21.2" r="1.75" fill="currentColor" opacity="0.45" />
                <circle cx="14" cy="24.2" r="1.75" fill="currentColor" />
                <circle cx="6.8" cy="21.2" r="1.75" fill="currentColor" />
                <circle cx="3.8" cy="14" r="1.75" fill="currentColor" />
                <circle cx="6.8" cy="6.8" r="1.75" fill="currentColor" opacity="0.45" />
                <circle cx="14" cy="14" r="3.4" fill="var(--accent-hydraulic)" />
              </svg>
            </div>
            <div class="brand-text">
              <div class="brand-title">重庆水泵厂</div>
              <div class="brand-sub">营销及服务一体化</div>
            </div>
            <button
              type="button"
              class="collapse-btn"
              aria-label="关闭导航菜单"
              @click="mobileNavOpen = false"
            >
              <X :size="16" aria-hidden="true" />
            </button>
          </div>

          <nav class="nav" aria-label="移动端业务导航">
            <div v-for="group in navGroups" :key="group.label" class="nav-group">
              <div class="nav-group-title">{{ group.label }}</div>
              <router-link
                v-for="item in group.items"
                :key="item.to"
                :to="item.to"
                class="nav-item mobile-nav-item"
                :class="{ active: route.path === item.to }"
                :aria-current="route.path === item.to ? 'page' : undefined"
              >
                <component :is="item.icon" :size="17" class="nav-ic" aria-hidden="true" />
                <span class="nav-label">{{ item.title }}</span>
              </router-link>
            </div>
          </nav>

          <div class="rail-footer">
            <div class="user-card">
              <div class="avatar" aria-hidden="true">{{ userInitial }}</div>
              <div class="user-info">
                <div class="user-name">{{ auth.user?.realName }}</div>
                <div class="user-meta">{{ auth.user?.deptName }}</div>
              </div>
              <button
                type="button"
                class="logout-btn"
                aria-label="退出登录"
                @click="handleLogout"
              >
                <LogOut :size="16" aria-hidden="true" />
              </button>
            </div>
          </div>
        </div>
      </div>
    </Transition>

    <!-- Main Workspace Viewport -->
    <div class="main">
      <header class="topbar">
        <div class="route-progress" :class="{ active: isNavigating }" aria-hidden="true"></div>
        <div class="topbar-left">
          <button
            type="button"
            class="mobile-menu-btn"
            aria-label="打开导航菜单"
            :aria-expanded="mobileNavOpen"
            @click="mobileNavOpen = true"
          >
            <Menu :size="18" aria-hidden="true" />
          </button>
          <Transition name="title-swap" mode="out-in">
            <div :key="route.path" class="crumb-group">
              <span class="crumb-parent">{{ currentSectionLabel }}</span>
              <span class="crumb-sep" aria-hidden="true">/</span>
              <h1 class="page-title">{{ route.meta.title || '工作台' }}</h1>
            </div>
          </Transition>
        </div>

        <div class="topbar-right">
          <button
            type="button"
            class="ai-trigger"
            aria-label="打开 AI 随行助手"
            @click="copilotOpen = true"
          >
            <Sparkles :size="14" aria-hidden="true" />
            <span class="ai-lbl">AI 智脑</span>
            <kbd class="mono">⌘&nbsp;J</kbd>
          </button>

          <button
            type="button"
            class="cmd-trigger"
            aria-label="检索功能模块"
            @click="openCmd"
          >
            <Search :size="14" aria-hidden="true" />
            <span class="cmd-lbl">检索功能模块</span>
            <kbd class="mono">⌘&nbsp;K</kbd>
          </button>

          <div class="notify-wrap">
            <button
              type="button"
              class="icon-pill-btn"
              :aria-expanded="notifyOpen"
              aria-label="消息与预警中心"
              @click.stop="notifyOpen = !notifyOpen"
            >
              <Bell :size="16" aria-hidden="true" />
              <span v-if="overdueAlertCount > 0" class="bell-dot" aria-hidden="true"></span>
            </button>

            <Transition name="notify-pop">
              <div v-if="notifyOpen" class="notify-popover" role="region" aria-label="系统通知快捷面板">
                <div class="np-head">
                  <span>通知与待办</span>
                  <span class="np-status" :class="{ offline: !healthUp }">
                    <CheckCircle2 v-if="healthUp" :size="12" aria-hidden="true" />
                    <WifiOff v-else :size="12" aria-hidden="true" />
                    {{ healthUp ? '服务在线' : '连接中断' }}
                  </span>
                </div>
                <button
                  type="button"
                  class="np-item"
                  @click="jumpRoute('/member3/receivables')"
                >
                  <span class="np-ic" :class="{ warn: overdueAlertCount > 0 }">
                    <AlertTriangle :size="15" aria-hidden="true" />
                  </span>
                  <span class="np-copy">
                    <strong>{{ overdueAlertCount > 0 ? `逾期应收提醒 (${overdueAlertCount})` : '应收账款状态正常' }}</strong>
                    <span>前往应收账款管理核销跟进</span>
                  </span>
                  <ChevronRight :size="14" class="np-chev" aria-hidden="true" />
                </button>
                <button
                  type="button"
                  class="np-item"
                  @click="jumpRoute('/member1/company-info')"
                >
                  <span class="np-ic info">
                    <Megaphone :size="15" aria-hidden="true" />
                  </span>
                  <span class="np-copy">
                    <strong>公司公告与资料中心</strong>
                    <span>查看最新通知发文与产品文档</span>
                  </span>
                  <ChevronRight :size="14" class="np-chev" aria-hidden="true" />
                </button>
              </div>
            </Transition>
          </div>

          <div class="user-pill">
            <span class="up-avatar" aria-hidden="true">{{ userInitial }}</span>
            <span class="up-name">{{ auth.user?.realName }}</span>
          </div>
        </div>
      </header>

      <main id="main-content" class="content">
        <div class="content-inner">
          <router-view v-slot="{ Component }">
            <Transition name="apple-page">
              <KeepAlive :include="['WorkbenchView', 'AiHubView']">
                <component :is="Component" :key="route.path" />
              </KeepAlive>
            </Transition>
          </router-view>
        </div>
      </main>
    </div>

    <!-- Instant Keyboard-First Command Palette (Emil Kowalski: 0ms lag for power shortcuts) -->
    <div
      v-if="cmdOpen"
      class="cmd-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="快捷模块导航"
      @click.self="cmdOpen = false"
    >
      <div class="cmd-box">
        <div class="cmd-head">
          <Command :size="16" class="cmd-ic" aria-hidden="true" />
          <input
            ref="cmdInput"
            v-model="cmdQuery"
            type="text"
            class="cmd-input"
            autocomplete="off"
            spellcheck="false"
            placeholder="输入模块名称快速直达…"
            @keydown="onCmdKeydown"
          />
          <button type="button" class="btn btn-sm" aria-label="关闭快捷检索" @click="cmdOpen = false">
            <X :size="14" aria-hidden="true" />
          </button>
        </div>
        <div class="cmd-body">
          <div class="cmd-sec-title">业务模块导航（↑ ↓ 切换，Enter 直达）</div>
          <button
            v-for="(item, idx) in filteredNavs"
            :key="item.to"
            type="button"
            class="cmd-row"
            :class="{ selected: idx === cmdActiveIdx }"
            @mouseenter="cmdActiveIdx = idx"
            @click="jumpRoute(item.to)"
          >
            <component :is="item.icon" :size="15" class="cmd-row-ic" aria-hidden="true" />
            <span class="cmd-row-title">{{ item.title }}</span>
            <span class="cmd-row-group">{{ item.group }}</span>
          </button>
          <div v-if="!filteredNavs.length" class="cmd-empty">未匹配到对应功能模块</div>
        </div>
      </div>
    </div>
    <!-- Global AI Copilot Drawer -->
    <AiCopilotDrawer :open="copilotOpen" @close="copilotOpen = false" />
  </div>
</template>

<style scoped>
.shell {
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  height: 100vh;
  overflow: hidden;
  background: var(--surface-canvas);
}

.shell.collapsed {
  grid-template-columns: 72px minmax(0, 1fr);
}

/* Desktop Porcelain Sidebar */
.rail {
  background: var(--surface-rail);
  color: var(--ink-primary);
  display: flex;
  flex-direction: column;
  height: 100vh;
  border-right: 1px solid var(--border-hairline);
  overflow: hidden;
  z-index: 20;
}

.brand {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-3);
  height: 60px;
  border-bottom: 1px solid var(--border-hairline);
  flex-shrink: 0;
}

.shell.collapsed .rail .brand {
  justify-content: center;
  padding: var(--space-3) var(--space-2);
}

.brand-mark {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  background: var(--surface-subtle);
  border: 1px solid var(--border-subtle);
  color: var(--ink-primary);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.shell.collapsed .rail .brand-mark {
  display: none;
}

.brand-text {
  min-width: 0;
  flex: 1;
}

.brand-title {
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 14px;
  color: var(--ink-primary);
  line-height: 1.25;
}

.brand-sub {
  font-size: 11px;
  color: var(--ink-muted);
  margin-top: 2px;
}

.collapse-btn {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  background: transparent;
  color: var(--ink-muted);
  display: grid;
  place-items: center;
  cursor: pointer;
  flex-shrink: 0;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.collapse-btn:hover {
  background: var(--surface-hover);
  color: var(--ink-primary);
}

.collapse-btn:active {
  transform: scale(0.94);
}

.nav {
  position: relative;
  flex: 1;
  padding: var(--space-3) var(--space-2);
  overflow-y: auto;
}

.desktop-nav {
  -webkit-mask-image: linear-gradient(to bottom, transparent 0, #000 10px, #000 calc(100% - 14px), transparent 100%);
  mask-image: linear-gradient(to bottom, transparent 0, #000 10px, #000 calc(100% - 14px), transparent 100%);
}

.nav-slider {
  position: absolute;
  top: 0;
  left: var(--space-2);
  right: var(--space-2);
  border-radius: 12px;
  background: var(--accent-hydraulic-soft);
  pointer-events: none;
  z-index: 0;
  will-change: transform, height;
}

.nav-group {
  position: relative;
  z-index: 1;
  margin-bottom: var(--space-4);
}

.nav-group-title {
  font-size: 11px;
  font-weight: 600;
  color: var(--ink-muted);
  padding: 0 var(--space-3) var(--space-2);
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: 9px var(--space-3);
  border-radius: 12px;
  color: var(--ink-secondary);
  text-decoration: none;
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 3px;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.mobile-nav-item {
  min-height: 44px;
  font-size: 14px;
}

.shell.collapsed .rail .nav-item {
  justify-content: center;
  padding: var(--space-2);
}

.nav-ic {
  flex-shrink: 0;
  opacity: 0.78;
  transition: transform 200ms var(--ease-apple),
    opacity var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple);
}

.nav-item:hover {
  background: var(--surface-hover);
  color: var(--ink-primary);
}

.desktop-nav .nav-item.active:hover {
  background: transparent;
}

.nav-item:hover .nav-ic {
  opacity: 1;
}

.nav-item:active {
  transform: scale(0.985);
}

.nav-item.active {
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  font-weight: 600;
}

.desktop-nav .nav-item.active {
  background: transparent;
}

.nav-item.active .nav-ic {
  opacity: 1;
  color: var(--accent-hydraulic);
  transform: scale(1.06);
}

.nav-label {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rail-footer {
  padding: var(--space-3);
  border-top: 1px solid var(--border-hairline);
  flex-shrink: 0;
}

.user-card {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.shell.collapsed .rail .user-card {
  flex-direction: column;
  gap: var(--space-2);
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-sm);
  background: var(--surface-graphite);
  color: var(--ink-inverse);
  display: grid;
  place-items: center;
  font-weight: 600;
  font-size: 13px;
  flex-shrink: 0;
}

.user-info {
  flex: 1;
  min-width: 0;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-meta {
  font-size: 11px;
  color: var(--ink-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.logout-btn {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  background: transparent;
  color: var(--ink-muted);
  display: grid;
  place-items: center;
  cursor: pointer;
  flex-shrink: 0;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.logout-btn:hover {
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
}

.logout-btn:active {
  transform: scale(0.94);
}

/* Mobile Slide-Over Drawer */
.mobile-drawer-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1200;
  background: var(--surface-backdrop);
  backdrop-filter: saturate(150%) blur(6px);
  -webkit-backdrop-filter: saturate(150%) blur(6px);
  display: flex;
}

.mobile-drawer-panel {
  width: min(296px, 84vw);
  height: 100vh;
  background: var(--surface-rail);
  box-shadow: var(--shadow-drawer-left);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* Main Scrollable Canvas + Topbar */
.main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  height: 100vh;
  overflow-y: auto;
}

.topbar {
  height: 60px;
  background: var(--surface-topbar);
  backdrop-filter: saturate(180%) blur(20px);
  -webkit-backdrop-filter: saturate(180%) blur(20px);
  border-bottom: 1px solid var(--border-hairline);
  padding: 0 var(--space-6);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  position: sticky;
  top: 0;
  z-index: 10;
  flex-shrink: 0;
}

.route-progress {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 2px;
  background: var(--accent-hydraulic);
  transform: scaleX(0);
  transform-origin: left center;
  opacity: 0;
  pointer-events: none;
  transition: opacity 160ms var(--ease-apple);
}

.route-progress.active {
  opacity: 1;
  animation: routeSweep 1.2s var(--ease-apple) infinite;
}

@keyframes routeSweep {
  0% {
    transform: scaleX(0.08) translateX(0);
  }
  55% {
    transform: scaleX(0.65) translateX(25%);
  }
  100% {
    transform: scaleX(1) translateX(100%);
  }
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  flex: 1;
}

.mobile-menu-btn {
  display: none;
  width: 40px;
  height: 40px;
  margin-left: -8px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  background: transparent;
  color: var(--ink-primary);
  place-items: center;
  cursor: pointer;
  flex-shrink: 0;
  transition: background-color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.mobile-menu-btn:hover {
  background: var(--surface-subtle);
}

.mobile-menu-btn:active {
  transform: scale(0.94);
}

.crumb-group {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  flex: 1;
}

.title-swap-enter-active {
  transition: opacity 180ms var(--ease-apple), transform 180ms var(--ease-apple);
}

.title-swap-leave-active {
  transition: opacity 90ms var(--ease-apple), transform 90ms var(--ease-apple);
}

.title-swap-enter-from {
  opacity: 0;
  transform: translateY(5px);
}

.title-swap-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

.crumb-parent {
  font-size: 13px;
  color: var(--ink-muted);
  white-space: nowrap;
}

.crumb-sep {
  color: var(--border-strong);
  font-size: 13px;
}

.page-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-shrink: 0;
}

.cmd-trigger {
  height: 36px;
  padding: 0 14px;
  border-radius: var(--radius-pill);
  border: 1px solid oklch(92% 0.007 252);
  background: var(--surface-elevated);
  color: var(--ink-muted);
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-family: var(--font-sans);
  font-size: 12px;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: border-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.cmd-trigger:hover {
  border-color: var(--border-strong);
  color: var(--ink-primary);
}

.cmd-trigger:active {
  transform: scale(0.97);
}

.cmd-trigger kbd {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: var(--radius-pill);
  background: var(--surface-subtle);
  border: 1px solid var(--border-hairline);
  color: var(--ink-secondary);
}

.notify-wrap {
  position: relative;
}

.icon-pill-btn {
  position: relative;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-pill);
  border: 1px solid oklch(92% 0.007 252);
  background: var(--surface-elevated);
  color: var(--ink-secondary);
  display: grid;
  place-items: center;
  cursor: pointer;
  box-shadow: var(--shadow-card);
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.icon-pill-btn:hover {
  background: var(--surface-subtle);
  color: var(--ink-primary);
}

.icon-pill-btn:active {
  transform: scale(0.94);
}

.bell-dot {
  position: absolute;
  top: 7px;
  right: 8px;
  width: 7px;
  height: 7px;
  border-radius: 999px;
  background: var(--accent-hydraulic);
  box-shadow: 0 0 0 2px var(--surface-elevated);
}

.notify-popover {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  width: 300px;
  padding: 8px;
  border-radius: 16px;
  background: var(--surface-elevated);
  border: 1px solid oklch(92% 0.007 252);
  box-shadow: var(--shadow-sheet);
  transform-origin: top right;
  z-index: 40;
}

.notify-pop-enter-active {
  transition: opacity 150ms var(--ease-apple), transform 180ms var(--ease-apple);
}

.notify-pop-leave-active {
  transition: opacity 120ms var(--ease-apple), transform 120ms var(--ease-apple);
}

.notify-pop-enter-from,
.notify-pop-leave-to {
  opacity: 0;
  transform: translateY(-4px) scale(0.96);
}

.np-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 10px 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-primary);
}

.np-status {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 11px;
  font-weight: 500;
  color: var(--signal-emerald);
}

.np-status.offline {
  color: var(--signal-crimson);
}

.np-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px;
  border: none;
  border-radius: 12px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-family: var(--font-sans);
  transition: background-color var(--dur-fast) var(--ease-apple);
}

.np-item:hover {
  background: var(--surface-subtle);
}

.np-ic {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: var(--surface-subtle);
  color: var(--ink-secondary);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.np-ic.warn {
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
}

.np-ic.info {
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
}

.np-copy {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.np-copy strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-primary);
}

.np-copy span {
  font-size: 11px;
  color: var(--ink-muted);
}

.np-chev {
  color: var(--ink-muted);
  flex-shrink: 0;
}

.ai-trigger {
  height: 36px;
  padding: 0 10px 0 12px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--accent-hydraulic-mid);
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  font-family: var(--font-sans);
  font-size: 12.5px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  transition: background-color var(--dur-fast) var(--ease-apple),
    border-color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.ai-trigger:hover {
  background: var(--accent-hydraulic);
  border-color: var(--accent-hydraulic);
  color: var(--ink-inverse);
}

.ai-trigger:active {
  transform: scale(0.97);
}

.ai-trigger kbd {
  font-size: 10.5px;
  padding: 1px 6px;
  border-radius: 6px;
  background: oklch(100% 0 0 / 0.72);
  color: var(--ink-secondary);
}

.ai-trigger:hover kbd {
  background: oklch(100% 0 0 / 0.18);
  color: var(--ink-inverse);
}

.user-pill {
  height: 36px;
  padding: 0 var(--space-3) 0 5px;
  border-radius: var(--radius-pill);
  border: 1px solid oklch(92% 0.007 252);
  background: var(--surface-elevated);
  box-shadow: var(--shadow-card);
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
}

.up-avatar {
  width: 26px;
  height: 26px;
  border-radius: var(--radius-pill);
  background: var(--surface-graphite);
  color: var(--ink-inverse);
  font-size: 11px;
  font-weight: 600;
  display: grid;
  place-items: center;
}

.up-name {
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-primary);
  white-space: nowrap;
}

.content {
  padding: var(--space-6);
  flex: 1;
}

.content-inner {
  max-width: 1440px;
  margin: 0 auto;
}

/* Instant Command Palette (Zero sluggish animation for frequent keyboard trigger) */
.cmd-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1300;
  background: var(--surface-backdrop);
  backdrop-filter: saturate(150%) blur(6px);
  -webkit-backdrop-filter: saturate(150%) blur(6px);
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: min(14vh, 112px) var(--space-4) var(--space-4);
}

.cmd-box {
  width: min(540px, 94vw);
  background: var(--surface-elevated);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sheet);
  overflow: hidden;
}

.cmd-head {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-4);
  border-bottom: 1px solid var(--border-hairline);
}

.cmd-ic {
  color: var(--accent-hydraulic);
  flex-shrink: 0;
}

.cmd-input {
  flex: 1;
  border: none;
  font-size: 14px;
  font-family: var(--font-sans);
  color: var(--ink-primary);
  background: transparent;
}

.cmd-input:focus-visible {
  outline: none;
}

.cmd-body {
  padding: var(--space-2);
  max-height: 360px;
  overflow-y: auto;
}

.cmd-sec-title {
  font-size: 11px;
  font-weight: 600;
  color: var(--ink-muted);
  padding: var(--space-2) var(--space-3);
}

.cmd-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3);
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  cursor: pointer;
  text-align: left;
  font-family: var(--font-sans);
  color: var(--ink-primary);
}

.cmd-row.selected,
.cmd-row:hover {
  background: var(--accent-hydraulic-soft);
}

.cmd-row-ic {
  color: var(--accent-hydraulic);
  flex-shrink: 0;
}

.cmd-row-title {
  font-size: 13px;
  font-weight: 500;
  flex: 1;
}

.cmd-row-group {
  font-size: 12px;
  color: var(--ink-muted);
}

.cmd-empty {
  padding: var(--space-6);
  text-align: center;
  color: var(--ink-muted);
  font-size: 13px;
}

@media (max-width: 1080px) {
  .cmd-lbl,
  .status-text {
    display: none;
  }
}

/* Tablet & Mobile Responsive App Shell (Full-width canvas + slide-over drawer) */
@media (max-width: 960px) {
  .shell,
  .shell.collapsed {
    grid-template-columns: minmax(0, 1fr);
  }
  .rail {
    display: none;
  }
  .mobile-menu-btn {
    display: grid;
  }
  .crumb-parent,
  .crumb-sep {
    display: none;
  }
  .topbar {
    padding: 0 var(--space-4);
  }
  .content {
    padding: var(--space-4);
  }
}

@media (max-width: 520px) {
  .cmd-trigger kbd,
  .up-name {
    display: none;
  }
  .user-pill {
    padding: 0 4px;
  }
}
</style>
