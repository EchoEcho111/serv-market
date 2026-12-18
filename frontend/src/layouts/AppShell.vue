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

function handleLogout() {
  auth.logout()
  router.push('/login')
}

function onGlobalKeydown(e: KeyboardEvent) {
  if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
    e.preventDefault()
    if (cmdOpen.value) cmdOpen.value = false
    else openCmd()
  } else if (e.key === 'Escape' && cmdOpen.value) {
    cmdOpen.value = false
  }
}

onMounted(async () => {
  window.addEventListener('keydown', onGlobalKeydown)
  try {
    const h = await fetchHealth()
    healthUp.value = h.status === 'UP'
  } catch {
    healthUp.value = false
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onGlobalKeydown)
})
</script>

<template>
  <div class="shell" :class="{ collapsed }">
    <aside class="rail">
      <div class="brand">
        <div class="brand-mark mono">CQPB</div>
        <div v-if="!collapsed" class="brand-copy">
          <div class="brand-title">重庆水泵厂</div>
          <div class="brand-sub">营销及服务一体化</div>
        </div>
        <button class="collapse-btn" :title="collapsed ? '展开侧栏' : '收起侧栏'" @click="toggleRail">
          <PanelLeftOpen v-if="collapsed" :size="15" />
          <PanelLeftClose v-else :size="15" />
        </button>
      </div>

      <nav class="nav">
        <div v-for="group in navGroups" :key="group.label" class="nav-group">
          <div v-if="!collapsed" class="nav-group-title">{{ group.label }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            class="nav-item"
            :class="{ active: route.path === item.to }"
            :title="item.title"
          >
            <component :is="item.icon" :size="16" class="nav-icon" />
            <span v-if="!collapsed" class="nav-text">{{ item.title }}</span>
          </router-link>
        </div>
      </nav>

      <div class="rail-footer">
        <div class="avatar">{{ userInitial }}</div>
        <div v-if="!collapsed" class="user-card">
          <div class="user-name">{{ auth.user?.realName || '未登录' }}</div>
          <div class="user-meta">{{ auth.user?.deptName || '总部' }} · {{ auth.user?.areaName || '全厂' }}</div>
        </div>
        <button v-if="!collapsed" class="logout-btn" title="退出登录" @click="handleLogout">
          <LogOut :size="15" />
        </button>
      </div>
    </aside>

    <div class="main-wrap">
      <header class="topbar">
        <div class="topbar-left">
          <h1 class="page-title">{{ route.meta.title }}</h1>
        </div>
        <div class="topbar-right">
          <button type="button" class="cmd-trigger" @click="openCmd">
            <Search :size="13" />
            <span class="cmd-lbl">快速检索功能</span>
            <kbd class="mono">⌘K</kbd>
          </button>
          <div class="status-pill" :class="{ online: healthUp }">
            <span class="pulse-led"></span>
            <span>{{ healthUp ? '服务正常' : '连接中断' }}</span>
          </div>
          <div class="user-pill">
            <span class="up-avatar">{{ userInitial }}</span>
            <span class="up-name">{{ auth.user?.realName }}</span>
          </div>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <Transition name="apple-page" mode="out-in">
            <component :is="Component" :key="route.path" />
          </Transition>
        </router-view>
      </main>
    </div>

    <!-- Apple-Frosted Quick Navigation Palette -->
    <Transition name="apple-modal">
      <div v-if="cmdOpen" class="modal-backdrop" @click.self="cmdOpen = false">
        <div class="cmd-box">
          <div class="cmd-head">
            <Command :size="16" class="cmd-ic" />
            <input
              ref="cmdInput"
              v-model="cmdQuery"
              type="text"
              class="cmd-input"
              placeholder="输入模块名称快速直达..."
            />
            <button type="button" class="btn btn-sm" @click="cmdOpen = false"><X :size="14" /></button>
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
  grid-template-columns: 244px 1fr;
  min-height: 100vh;
  transition: grid-template-columns 300ms var(--ease-sheet);
}

.shell.collapsed {
  grid-template-columns: 72px 1fr;
}

.rail {
  background: linear-gradient(180deg, #0b1220 0%, #0e1729 100%);
  color: #dce4ee;
  display: flex;
  flex-direction: column;
  border-right: 1px solid rgba(255, 255, 255, 0.06);
  position: sticky;
  top: 0;
  height: 100vh;
  overflow: hidden;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 16px 14px;
  border-bottom: 1px solid var(--rail-border);
}

.shell.collapsed .brand {
  justify-content: center;
  flex-direction: column;
  gap: 8px;
  padding: 12px 8px;
}

.brand-mark {
  width: 36px;
  height: 36px;
  border-radius: 9px;
  background: linear-gradient(135deg, #0a74e6, #0055b3);
  color: #fff;
  font-weight: 700;
  font-size: 11px;
  letter-spacing: 0.04em;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  box-shadow: 0 4px 12px rgba(0, 102, 204, 0.36);
}

.brand-copy {
  min-width: 0;
  flex: 1;
}

.brand-title {
  font-size: 14px;
  font-weight: 700;
  color: #f8fafc;
  white-space: nowrap;
}

.brand-sub {
  font-size: 11px;
  color: #7d92ab;
}

.collapse-btn {
  width: 28px;
  height: 28px;
  border-radius: 7px;
  border: 1px solid var(--rail-border);
  background: rgba(255, 255, 255, 0.03);
  color: #94a3b8;
  cursor: pointer;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  transition: all var(--dur-fast) var(--ease-apple);
}

.collapse-btn:hover {
  background: var(--rail-elevated);
  color: #fff;
}

.nav {
  flex: 1;
  padding: 14px 10px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  overflow-y: auto;
}

.nav-group-title {
  font-size: 11px;
  font-weight: 600;
  color: #64748b;
  padding: 0 10px 6px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 11px;
  border-radius: 9px;
  color: #b7c6d8;
  text-decoration: none;
  font-size: 13px;
  font-weight: 500;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    transform 120ms var(--ease-spring);
}

.shell.collapsed .nav-item {
  justify-content: center;
  padding: 10px;
}

.nav-item:hover {
  background: var(--rail-elevated);
  color: #fff;
}

.nav-item:active {
  transform: scale(0.98);
}

.nav-item.active {
  background: linear-gradient(90deg, rgba(0, 102, 204, 0.36) 0%, rgba(0, 102, 204, 0.14) 100%);
  color: #fff;
  font-weight: 600;
  box-shadow: inset 2.5px 0 0 var(--accent-brass);
}

.nav-icon { flex-shrink: 0; }

.nav-text {
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rail-footer {
  padding: 12px 14px;
  border-top: 1px solid var(--rail-border);
  display: flex;
  align-items: center;
  gap: 10px;
}

.shell.collapsed .rail-footer {
  justify-content: center;
  padding: 12px 8px;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  background: linear-gradient(135deg, #1e3a5f, #0066cc);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.user-card { min-width: 0; flex: 1; }

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #f8fafc;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-meta {
  font-size: 11px;
  color: #8297b0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.logout-btn {
  width: 30px;
  height: 30px;
  border-radius: 7px;
  border: 1px solid var(--rail-border);
  background: transparent;
  color: #9db0c6;
  cursor: pointer;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  transition: all var(--dur-fast) var(--ease-apple);
}

.logout-btn:hover {
  background: rgba(209, 36, 47, 0.24);
  color: #fecaca;
}

.main-wrap {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  height: 58px;
  background: var(--surface-glass);
  backdrop-filter: saturate(180%) blur(20px);
  -webkit-backdrop-filter: saturate(180%) blur(20px);
  border-bottom: 1px solid var(--border-hairline);
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}

.topbar-left {
  display: flex;
  align-items: center;
  min-width: 0;
}

.page-title {
  margin: 0;
  font-size: 16.5px;
  font-weight: 700;
  letter-spacing: -0.015em;
  color: var(--ink-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
  white-space: nowrap;
}

.cmd-trigger {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  height: 32px;
  padding: 0 11px;
  border-radius: 8px;
  border: 1px solid var(--border-strong);
  background: rgba(255, 255, 255, 0.72);
  color: var(--ink-secondary);
  font-family: inherit;
  font-size: 12px;
  cursor: pointer;
  transition: all var(--dur-fast) var(--ease-apple);
}

.cmd-trigger:hover {
  background: #fff;
  border-color: var(--accent-hydraulic);
  color: var(--ink-primary);
}

.cmd-trigger:active {
  transform: scale(0.97);
}

.cmd-trigger kbd {
  font-size: 10.5px;
  padding: 1px 6px;
  border-radius: 5px;
  background: var(--surface-subtle);
  border: 1px solid var(--border-hairline);
  color: var(--ink-muted);
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 30px;
  padding: 0 11px;
  border-radius: 999px;
  font-size: 11.5px;
  font-weight: 600;
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
}

.status-pill.online {
  background: var(--signal-emerald-soft);
  color: var(--signal-emerald);
}

.pulse-led {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.user-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 32px;
  padding: 0 10px 0 5px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid var(--border-hairline);
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-primary);
}

.up-avatar {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: var(--accent-hydraulic);
  color: #fff;
  font-size: 11px;
  display: grid;
  place-items: center;
}

.content {
  padding: 20px 24px 36px;
  max-width: 1500px;
  width: 100%;
}

/* Command Palette */
.cmd-box {
  width: 100%;
  max-width: 520px;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: saturate(180%) blur(20px);
  border-radius: 16px;
  box-shadow: var(--shadow-modal);
  overflow: hidden;
  border: 1px solid rgba(15, 23, 42, 0.08);
}

.cmd-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 13px 16px;
  border-bottom: 1px solid var(--border-hairline);
}

.cmd-ic { color: var(--accent-hydraulic); flex-shrink: 0; }

.cmd-input {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  font-family: inherit;
  color: var(--ink-primary);
}

.cmd-body {
  max-height: 380px;
  overflow-y: auto;
  padding: 10px 12px 14px;
}

.cmd-sec-title {
  font-size: 11px;
  font-weight: 600;
  color: var(--ink-muted);
  padding: 4px 10px;
}

.cmd-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 11px;
  border: none;
  border-radius: 9px;
  background: transparent;
  cursor: pointer;
  font-family: inherit;
  text-align: left;
  transition: background-color 140ms var(--ease-apple), transform 120ms var(--ease-spring);
}

.cmd-row:hover { background: var(--accent-hydraulic-soft); }
.cmd-row:active { transform: scale(0.99); }
.cmd-row-ic { color: var(--ink-secondary); flex-shrink: 0; }
.cmd-row-title { font-size: 13px; font-weight: 600; color: var(--ink-primary); }
.cmd-row-group { margin-left: auto; font-size: 11.5px; color: var(--ink-muted); }
.cmd-empty { padding: 24px; text-align: center; font-size: 13px; color: var(--ink-muted); }

@media (max-width: 1120px) {
  .cmd-lbl { display: none; }
  .topbar { padding: 0 16px; }
}
</style>
