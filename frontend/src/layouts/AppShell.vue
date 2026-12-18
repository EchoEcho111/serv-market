<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchHealth } from '@/api/servMarket'
import {
  Award,
  BarChart3,
  Boxes,
  Briefcase,
  Building2,
  CalendarRange,
  CheckCircle2,
  ClipboardList,
  Command,
  Cpu,
  FileSignature,
  LayoutGrid,
  LogOut,
  Megaphone,
  PanelLeftClose,
  PanelLeftOpen,
  Radio,
  Search,
  ShieldCheck,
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
const collapsed = ref(localStorage.getItem('cqpb_rail_collapsed') === '1')

const cmdOpen = ref(false)
const cmdQuery = ref('')
const cmdInput = ref<HTMLInputElement | null>(null)

const navGroups = [
  {
    label: '总览',
    items: [
      { to: '/workbench', title: '工作台', icon: LayoutGrid }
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

function toggleRail() {
  collapsed.value = !collapsed.value
  localStorage.setItem('cqpb_rail_collapsed', collapsed.value ? '1' : '0')
}

function openCmd() {
  cmdQuery.value = ''
  cmdOpen.value = true
  nextTick(() => cmdInput.value?.focus())
}

function jumpRoute(to: string) {
  cmdOpen.value = false
  router.push(to)
}

function onKeydown(e: KeyboardEvent) {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    if (cmdOpen.value) {
      cmdOpen.value = false
    } else {
      openCmd()
    }
  } else if (e.key === 'Escape' && cmdOpen.value) {
    cmdOpen.value = false
  }
}

function handleLogout() {
  auth.logout()
  router.push('/login')
}

onMounted(async () => {
  window.addEventListener('keydown', onKeydown)
  try {
    await fetchHealth()
    healthUp.value = true
  } catch {
    healthUp.value = false
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
})
</script>

<template>
  <div class="shell" :class="{ collapsed }">
    <!-- Light Porcelain macOS Navigation Sidebar -->
    <aside class="rail">
      <div class="brand">
        <div class="brand-mark" aria-hidden="true">CQ</div>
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
          <PanelLeftOpen v-if="collapsed" :size="15" />
          <PanelLeftClose v-else :size="15" />
        </button>
      </div>

      <nav class="nav" aria-label="主导航">
        <div v-for="group in navGroups" :key="group.label" class="nav-group">
          <div v-show="!collapsed" class="nav-group-title">{{ group.label }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            class="nav-item"
            :class="{ active: route.path === item.to }"
            :title="collapsed ? item.title : undefined"
          >
            <component :is="item.icon" :size="16" class="nav-ic" />
            <span v-show="!collapsed" class="nav-label">{{ item.title }}</span>
          </router-link>
        </div>
      </nav>

      <div class="rail-footer">
        <div class="user-card">
          <div class="avatar">{{ userInitial }}</div>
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
            <LogOut :size="15" />
          </button>
        </div>
      </div>
    </aside>

    <!-- Main Workspace Viewport -->
    <div class="main">
      <header class="topbar">
        <div class="topbar-left">
          <span class="crumb-parent">{{ currentSectionLabel }}</span>
          <span class="crumb-sep" aria-hidden="true">/</span>
          <h1 class="page-title">{{ route.meta.title || '工作台' }}</h1>
        </div>

        <div class="topbar-right">
          <button type="button" class="cmd-trigger" @click="openCmd">
            <Search :size="14" />
            <span class="cmd-lbl">检索功能模块</span>
            <kbd class="mono">⌘K</kbd>
          </button>
          <div class="status-text" :class="{ offline: !healthUp }">
            <CheckCircle2 v-if="healthUp" :size="14" />
            <WifiOff v-else :size="14" />
            <span>{{ healthUp ? '服务在线' : '连接中断' }}</span>
          </div>
          <div class="user-pill">
            <span class="up-avatar">{{ userInitial }}</span>
            <span class="up-name">{{ auth.user?.realName }}</span>
          </div>
        </div>
      </header>

      <main class="content">
        <div class="content-inner">
          <router-view v-slot="{ Component }">
            <Transition name="apple-page" mode="out-in">
              <component :is="Component" :key="route.path" />
            </Transition>
          </router-view>
        </div>
      </main>
    </div>

    <!-- Frosted Quick Navigation Palette -->
    <Transition name="apple-modal">
      <div v-if="cmdOpen" class="modal-backdrop" @click.self="cmdOpen = false">
        <div class="cmd-box" role="dialog" aria-label="快捷模块导航">
          <div class="cmd-head">
            <Command :size="16" class="cmd-ic" />
            <input
              ref="cmdInput"
              v-model="cmdQuery"
              type="text"
              class="cmd-input"
              placeholder="输入模块名称快速直达..."
            />
            <button type="button" class="btn btn-sm" aria-label="关闭" @click="cmdOpen = false">
              <X :size="14" />
            </button>
          </div>
          <div class="cmd-body">
            <div class="cmd-sec-title">业务模块导航</div>
            <button
              v-for="item in filteredNavs"
              :key="item.to"
              type="button"
              class="cmd-row"
              @click="jumpRoute(item.to)"
            >
              <component :is="item.icon" :size="15" class="cmd-row-ic" />
              <span class="cmd-row-title">{{ item.title }}</span>
              <span class="cmd-row-group">{{ item.group }}</span>
            </button>
            <div v-if="!filteredNavs.length" class="cmd-empty">未匹配到对应功能模块</div>
          </div>
        </div>
      </div>
    </Transition>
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

/* Porcelain Architectural Sidebar */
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

.shell.collapsed .brand {
  justify-content: center;
  padding: var(--space-3) var(--space-2);
}

.brand-mark {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-sm);
  background: var(--accent-hydraulic);
  color: var(--ink-inverse);
  display: grid;
  place-items: center;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 13px;
  letter-spacing: -0.02em;
  flex-shrink: 0;
}

.shell.collapsed .brand-mark {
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
  width: 28px;
  height: 28px;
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
    transform var(--dur-fast) var(--ease-apple);
}

.collapse-btn:hover {
  background: var(--surface-hover);
  color: var(--ink-primary);
}

.collapse-btn:active {
  transform: scale(0.94);
}

.nav {
  flex: 1;
  padding: var(--space-3) var(--space-2);
  overflow-y: auto;
}

.nav-group {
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
  padding: var(--space-2) var(--space-3);
  border-radius: var(--radius-sm);
  color: var(--ink-secondary);
  text-decoration: none;
  font-size: 13px;
  font-weight: 500;
  margin-bottom: 2px;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    transform var(--dur-fast) var(--ease-apple);
}

.shell.collapsed .nav-item {
  justify-content: center;
  padding: var(--space-2);
}

.nav-ic {
  flex-shrink: 0;
  opacity: 0.78;
}

.nav-item:hover {
  background: var(--surface-hover);
  color: var(--ink-primary);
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

.nav-item.active .nav-ic {
  opacity: 1;
  color: var(--accent-hydraulic);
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

.shell.collapsed .user-card {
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
  width: 30px;
  height: 30px;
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
    transform var(--dur-fast) var(--ease-apple);
}

.logout-btn:hover {
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
}

.logout-btn:active {
  transform: scale(0.94);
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

.topbar-left {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  min-width: 0;
  flex: 1;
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
  height: 32px;
  padding: 0 var(--space-3);
  border-radius: var(--radius-sm);
  border: 1px solid var(--border-hairline);
  background: var(--surface-elevated);
  color: var(--ink-muted);
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-family: var(--font-sans);
  font-size: 12px;
  cursor: pointer;
  transition: border-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    background-color var(--dur-fast) var(--ease-apple);
}

.cmd-trigger:hover {
  border-color: var(--border-strong);
  color: var(--ink-primary);
}

.cmd-trigger kbd {
  font-size: 11px;
  padding: 1px var(--space-1);
  border-radius: 4px;
  background: var(--surface-subtle);
  border: 1px solid var(--border-hairline);
  color: var(--ink-secondary);
}

.status-text {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  font-size: 12px;
  font-weight: 500;
  color: var(--signal-emerald);
  white-space: nowrap;
}

.status-text.offline {
  color: var(--signal-crimson);
}

.user-pill {
  height: 32px;
  padding: 0 var(--space-3) 0 var(--space-1);
  border-radius: var(--radius-pill);
  border: 1px solid var(--border-hairline);
  background: var(--surface-elevated);
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
}

.up-avatar {
  width: 24px;
  height: 24px;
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

/* Command Palette */
.cmd-box {
  width: min(540px, 92vw);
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
  outline: none;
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
  transition: background-color var(--dur-fast) var(--ease-apple);
}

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

@media (max-width: 1024px) {
  .cmd-lbl,
  .status-text {
    display: none;
  }
}

@media (max-width: 900px) {
  .shell {
    grid-template-columns: 72px minmax(0, 1fr);
  }
  .brand-text,
  .nav-group-title,
  .nav-label,
  .user-info,
  .brand-mark,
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
</style>
