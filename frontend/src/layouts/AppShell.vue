<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchHealth } from '@/api/servMarket'
import {
  Activity,
  BarChart3,
  Briefcase,
  Command,
  Cpu,
  Database,
  FileSignature,
  LayoutGrid,
  LogOut,
  PanelLeftClose,
  PanelLeftOpen,
  RefreshCw,
  Search,
  UserCheck,
  Wallet,
  Wrench,
  X
} from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const healthStack = ref('连接后端中...')
const healthUp = ref(false)
const switching = ref(false)
const collapsed = ref(localStorage.getItem('cqpb_rail_collapsed') === '1')

// Linear-grade Global Command Palette (Ctrl+K / Cmd+K)
const cmdOpen = ref(false)
const cmdQuery = ref('')
const cmdInput = ref<HTMLInputElement | null>(null)

const rolePresets = [
  { username: 'admin', label: '管理员 (admin)' },
  { username: 'sales_clerk', label: '销售内勤 · 刘晓梅' },
  { username: 'area_mgr', label: '①片区负责人 · 李明远' },
  { username: 'area_mgr2', label: '①片区负责人 · 周志强' },
  { username: 'dept_mgr', label: '②部门负责人 · 王建军' },
  { username: 'exec_lead', label: '③公司领导 · 张国华' },
  { username: 'cfo', label: '④财务总监 · 陈淑芬' }
]

const navGroups = [
  {
    label: '系统总览',
    items: [
      { to: '/workbench', title: '全链路工作台', code: 'SYS', icon: LayoutGrid }
    ]
  },
  {
    label: '成员1 · 底座与协同',
    items: [
      { to: '/member1', title: '基础信息与日常协同', code: '4.1/7/8', icon: Database }
    ]
  },
  {
    label: '成员2 · 售前转化',
    items: [
      { to: '/member2', title: '销售管理与价格本', code: '4.2/4.4', icon: Briefcase }
    ]
  },
  {
    label: '成员3 · 合同资金与决策',
    items: [
      { to: '/member3/contracts', title: '合同管理与四级审批', code: '4.3.1', icon: FileSignature },
      { to: '/member3/execution', title: '合同生产执行动态', code: '4.3.2', icon: Cpu },
      { to: '/member3/receivables', title: '应收账款与FIFO核销', code: '4.5', icon: Wallet },
      { to: '/member3/bi', title: '经营决策BI指挥大屏', code: 'BI', icon: BarChart3 }
    ]
  },
  {
    label: '成员4 · 售后运维',
    items: [
      { to: '/member4', title: '售后4S与远程监控', code: '4.6', icon: Wrench }
    ]
  }
]

const userInitial = computed(() => (auth.user?.realName || 'A').slice(0, 1))

const filteredNavs = computed(() => {
  const q = cmdQuery.value.trim().toLowerCase()
  const flat = navGroups.flatMap((g) => g.items.map((it) => ({ ...it, group: g.label })))
  if (!q) return flat
  return flat.filter(
    (it) =>
      it.title.toLowerCase().includes(q) ||
      it.code.toLowerCase().includes(q) ||
      it.group.toLowerCase().includes(q)
  )
})

const filteredRoles = computed(() => {
  const q = cmdQuery.value.trim().toLowerCase()
  if (!q) return rolePresets
  return rolePresets.filter((r) => r.label.toLowerCase().includes(q) || r.username.toLowerCase().includes(q))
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

async function switchRoleByUsername(nextUser: string) {
  if (!nextUser || nextUser === auth.user?.username) {
    cmdOpen.value = false
    return
  }
  switching.value = true
  cmdOpen.value = false
  try {
    await auth.login(nextUser, '123456')
    router.go(0)
  } finally {
    switching.value = false
  }
}

async function handleRoleSwitch(e: Event) {
  const target = e.target as HTMLSelectElement
  await switchRoleByUsername(target.value)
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
    healthStack.value = h.stack
  } catch {
    healthUp.value = false
    healthStack.value = '后端未连接'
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
          <div class="brand-title">重泵营销服务一体化</div>
          <div class="brand-sub mono">SPRING BOOT · JPA</div>
        </div>
        <button class="collapse-btn" :title="collapsed ? '展开导航栏' : '收起导航栏'" @click="toggleRail">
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
            <span v-if="!collapsed" class="nav-code mono">{{ item.code }}</span>
          </router-link>
        </div>
      </nav>

      <div class="rail-footer">
        <div class="avatar mono">{{ userInitial }}</div>
        <div v-if="!collapsed" class="user-card">
          <div class="user-name">{{ auth.user?.realName || '未登录' }}</div>
          <div class="user-meta mono">{{ auth.user?.roleCode }} · {{ auth.user?.deptName }}</div>
        </div>
        <button v-if="!collapsed" class="logout-btn" title="退出登录" @click="handleLogout">
          <LogOut :size="15" />
        </button>
      </div>
    </aside>

    <div class="main-wrap">
      <header class="topbar">
        <div class="topbar-left">
          <span class="module-pill mono">{{ route.meta.moduleCode }}</span>
          <h1 class="page-title">{{ route.meta.title }}</h1>
        </div>
        <div class="topbar-right">
          <button type="button" class="cmd-trigger" title="全局命令面板 (Ctrl+K)" @click="openCmd">
            <Search :size="13" />
            <span class="cmd-lbl">快速跳转</span>
            <kbd class="mono">Ctrl K</kbd>
          </button>
          <div class="role-switcher" title="答辩演示专用：一键切换审批角色">
            <RefreshCw :size="13" :class="{ spin: switching }" />
            <select class="role-select" :value="auth.user?.username" :disabled="switching" @change="handleRoleSwitch">
              <option v-for="r in rolePresets" :key="r.username" :value="r.username">{{ r.label }}</option>
            </select>
          </div>
          <div class="telemetry-pill" :class="{ online: healthUp }" :title="healthStack">
            <span class="pulse-led"></span>
            <Activity :size="13" />
            <span class="mono tel-full">{{ healthStack }}</span>
            <span class="mono tel-short">{{ healthUp ? 'JPA 在线' : '离线' }}</span>
          </div>
          <a class="swagger-link mono" href="http://localhost:8080/swagger-ui.html" target="_blank" rel="noreferrer" title="OpenAPI Swagger 接口文档">
            API ↗
          </a>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>
    </div>

    <!-- Global Command Palette Modal (Linear / Stripe Pattern) -->
    <div v-if="cmdOpen" class="modal-backdrop" @click.self="cmdOpen = false">
      <div class="cmd-box">
        <div class="cmd-head">
          <Command :size="16" class="cmd-ic" />
          <input
            ref="cmdInput"
            v-model="cmdQuery"
            type="text"
            class="cmd-input"
            placeholder="输入模块名称、章节号或角色快速切换..."
          />
          <button type="button" class="btn btn-sm" @click="cmdOpen = false"><X :size="14" /></button>
        </div>
        <div class="cmd-body">
          <div class="cmd-sec-title">功能页面导航</div>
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
            <span class="badge badge-info mono">{{ item.code }}</span>
          </button>

          <div class="cmd-sec-title" style="margin-top: 12px">一键切换审批角色</div>
          <button
            v-for="r in filteredRoles"
            :key="r.username"
            type="button"
            class="cmd-row"
            @click="switchRoleByUsername(r.username)"
          >
            <UserCheck :size="15" class="cmd-row-ic" />
            <span class="cmd-row-title">{{ r.label }}</span>
            <span class="cmd-row-group mono">{{ r.username }}</span>
            <span v-if="auth.user?.username === r.username" class="badge badge-ok">当前</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.shell {
  display: grid;
  grid-template-columns: 256px 1fr;
  min-height: 100vh;
  transition: grid-template-columns 0.2s cubic-bezier(0.16, 1, 0.3, 1);
}

.shell.collapsed {
  grid-template-columns: 70px 1fr;
}

.rail {
  background: linear-gradient(180deg, #0b1220 0%, #0d1628 100%);
  color: #dce4ee;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #060b14;
  position: sticky;
  top: 0;
  height: 100vh;
  overflow: hidden;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 15px 14px;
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
  border-radius: 8px;
  background: linear-gradient(135deg, #1668eb, #0b4ab0);
  color: #fff;
  font-weight: 700;
  font-size: 11px;
  letter-spacing: 0.04em;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  box-shadow: 0 4px 12px rgba(15, 92, 215, 0.38);
}

.brand-copy {
  min-width: 0;
  flex: 1;
}

.brand-title {
  font-size: 13.5px;
  font-weight: 700;
  color: #f8fafc;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.brand-sub {
  font-size: 10px;
  color: #7d92ab;
  letter-spacing: 0.06em;
}

.collapse-btn {
  width: 28px;
  height: 28px;
  border-radius: 6px;
  border: 1px solid var(--rail-border);
  background: rgba(255, 255, 255, 0.03);
  color: #94a3b8;
  cursor: pointer;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  transition: all 0.14s ease;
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
  font-size: 10.5px;
  font-weight: 600;
  color: #64748b;
  padding: 0 10px 6px;
  letter-spacing: 0.04em;
  text-transform: uppercase;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 10px;
  border-radius: 7px;
  color: #b7c6d8;
  text-decoration: none;
  font-size: 13px;
  border-left: 2px solid transparent;
  transition: all 0.14s ease;
}

.shell.collapsed .nav-item {
  justify-content: center;
  padding: 10px;
  border-left: none;
}

.nav-item:hover {
  background: var(--rail-elevated);
  color: #fff;
}

.nav-item.active {
  background: linear-gradient(90deg, rgba(15, 92, 215, 0.28) 0%, rgba(15, 92, 215, 0.08) 100%);
  color: #fff;
  border-left-color: var(--accent-brass);
  font-weight: 600;
}

.nav-icon {
  flex-shrink: 0;
}

.nav-text {
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nav-code {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.07);
  color: #9cb2cb;
}

.nav-item.active .nav-code {
  background: rgba(217, 119, 6, 0.24);
  color: #fcd34d;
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
  border-radius: 8px;
  background: linear-gradient(135deg, #1e3a5f, #0f5cd7);
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.user-card {
  min-width: 0;
  flex: 1;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #f8fafc;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.user-meta {
  font-size: 10.5px;
  color: #8297b0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.logout-btn {
  width: 30px;
  height: 30px;
  border-radius: 6px;
  border: 1px solid var(--rail-border);
  background: transparent;
  color: #9db0c6;
  cursor: pointer;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  transition: all 0.14s ease;
}

.logout-btn:hover {
  background: rgba(200, 30, 30, 0.24);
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
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(12px);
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
  gap: 10px;
  min-width: 0;
}

.module-pill {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 5px;
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  white-space: nowrap;
  box-shadow: inset 0 0 0 1px rgba(15, 92, 215, 0.14);
}

.page-title {
  margin: 0;
  font-size: 15.5px;
  font-weight: 700;
  color: var(--ink-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-shrink: 0;
  white-space: nowrap;
}

.cmd-trigger {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 31px;
  padding: 0 10px;
  border-radius: 6px;
  border: 1px solid var(--border-strong);
  background: var(--surface-subtle);
  color: var(--ink-secondary);
  font-family: inherit;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.14s ease;
}

.cmd-trigger:hover {
  border-color: var(--accent-hydraulic);
  background: #fff;
  color: var(--ink-primary);
}

.cmd-trigger kbd {
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 4px;
  background: #fff;
  border: 1px solid var(--border-hairline);
  color: var(--ink-muted);
}

.role-switcher {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 31px;
  padding: 0 9px;
  border-radius: 6px;
  border: 1px solid var(--border-strong);
  background: #fff;
  color: var(--ink-secondary);
}

.role-select {
  border: none;
  background: transparent;
  font-family: inherit;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-primary);
  outline: none;
  cursor: pointer;
}

.spin {
  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.telemetry-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 29px;
  padding: 0 10px;
  border-radius: 999px;
  font-size: 11px;
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
  box-shadow: inset 0 0 0 1px rgba(200, 30, 30, 0.14);
}

.telemetry-pill.online {
  background: var(--signal-emerald-soft);
  color: var(--signal-emerald);
  box-shadow: inset 0 0 0 1px rgba(13, 122, 80, 0.14);
}

.pulse-led {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.tel-short { display: none; }

@media (max-width: 1360px) {
  .tel-full, .cmd-lbl { display: none; }
  .tel-short { display: inline; }
  .topbar { padding: 0 16px; gap: 10px; }
}

.swagger-link {
  font-size: 12px;
  color: var(--accent-hydraulic);
  text-decoration: none;
  padding: 4px 10px;
  border: 1px solid var(--border-hairline);
  border-radius: 6px;
  background: #fff;
  transition: all 0.14s ease;
}

.swagger-link:hover {
  background: var(--accent-hydraulic-soft);
  border-color: #93c5fd;
}

.content {
  padding: 20px 24px 36px;
  max-width: 1500px;
  width: 100%;
}

/* Command Palette */
.cmd-box {
  width: 100%;
  max-width: 560px;
  background: #fff;
  border-radius: 12px;
  box-shadow: var(--shadow-modal);
  overflow: hidden;
  border: 1px solid var(--border-hairline);
}

.cmd-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 14px;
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
  font-family: inherit;
  color: var(--ink-primary);
}

.cmd-body {
  max-height: 400px;
  overflow-y: auto;
  padding: 10px 12px 14px;
}

.cmd-sec-title {
  font-size: 11px;
  font-weight: 700;
  color: var(--ink-muted);
  padding: 4px 8px;
  letter-spacing: 0.03em;
}

.cmd-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border: none;
  border-radius: 7px;
  background: transparent;
  cursor: pointer;
  font-family: inherit;
  text-align: left;
  transition: background-color 0.12s ease;
}

.cmd-row:hover {
  background: var(--accent-hydraulic-soft);
}

.cmd-row-ic {
  color: var(--ink-secondary);
  flex-shrink: 0;
}

.cmd-row-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-primary);
}

.cmd-row-group {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink-muted);
}
</style>
