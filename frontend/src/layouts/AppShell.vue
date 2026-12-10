<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchHealth } from '@/api/servMarket'
import {
  Activity,
  BarChart3,
  Briefcase,
  Database,
  FileSignature,
  LayoutGrid,
  LogOut,
  Wallet,
  Wrench
} from 'lucide-vue-next'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const healthStack = ref('连接后端中...')
const healthUp = ref(false)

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
    label: '成员3 · 合同与资金（核心）',
    items: [
      { to: '/member3/contracts', title: '合同履约与四级审批', code: '4.3', icon: FileSignature },
      { to: '/member3/receivables', title: '应收账款与核销预警', code: '4.5', icon: Wallet },
      { to: '/member3/bi', title: '决策分析BI看板', code: 'BI', icon: BarChart3 }
    ]
  },
  {
    label: '成员4 · 售后运维',
    items: [
      { to: '/member4', title: '售后4S与远程监控', code: '4.6', icon: Wrench }
    ]
  }
]

function handleLogout() {
  auth.logout()
  router.push('/login')
}

onMounted(async () => {
  try {
    const h = await fetchHealth()
    healthUp.value = h.status === 'UP'
    healthStack.value = h.stack
  } catch {
    healthUp.value = false
    healthStack.value = '后端未连接'
  }
})
</script>

<template>
  <div class="shell">
    <aside class="rail">
      <div class="brand">
        <div class="brand-mark mono">CQPB</div>
        <div>
          <div class="brand-title">重泵营销服务一体化</div>
          <div class="brand-sub mono">SERV-MARKET · TRUNK</div>
        </div>
      </div>

      <nav class="nav">
        <div v-for="group in navGroups" :key="group.label" class="nav-group">
          <div class="nav-group-title">{{ group.label }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            class="nav-item"
            :class="{ active: route.path === item.to }"
          >
            <component :is="item.icon" :size="16" class="nav-icon" />
            <span class="nav-text">{{ item.title }}</span>
            <span class="nav-code mono">{{ item.code }}</span>
          </router-link>
        </div>
      </nav>

      <div class="rail-footer">
        <div class="user-card">
          <div class="user-name">{{ auth.user?.realName || '未登录' }}</div>
          <div class="user-meta mono">{{ auth.user?.roleCode }} · {{ auth.user?.deptName }}</div>
        </div>
        <button class="logout-btn" title="退出登录" @click="handleLogout">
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
          <div class="telemetry-pill" :class="{ online: healthUp }">
            <Activity :size="13" />
            <span class="mono">{{ healthStack }}</span>
          </div>
          <a class="swagger-link mono" href="http://localhost:8080/swagger-ui.html" target="_blank" rel="noreferrer">
            Swagger API ↗
          </a>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<style scoped>
.shell {
  display: grid;
  grid-template-columns: 256px 1fr;
  min-height: 100vh;
}

.rail {
  background: var(--rail-bg);
  color: #dce4ee;
  display: flex;
  flex-direction: column;
  border-right: 1px solid #0a1019;
}

.brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 18px 16px;
  border-bottom: 1px solid var(--rail-border);
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 6px;
  background: linear-gradient(135deg, #0a5eb0, #0d74d6);
  color: #ffffff;
  font-weight: 700;
  font-size: 11px;
  letter-spacing: 0.04em;
  display: grid;
  place-items: center;
}

.brand-title {
  font-size: 14px;
  font-weight: 700;
  color: #f4f7fb;
  letter-spacing: 0.01em;
}

.brand-sub {
  font-size: 10px;
  color: #7d92ab;
  letter-spacing: 0.06em;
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
  color: #6d8199;
  padding: 0 10px 6px;
  letter-spacing: 0.03em;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 9px 10px;
  border-radius: 6px;
  color: #b7c6d8;
  text-decoration: none;
  font-size: 13px;
  border-left: 2px solid transparent;
  transition: all 0.15s ease;
}

.nav-item:hover {
  background: var(--rail-elevated);
  color: #ffffff;
}

.nav-item.active {
  background: rgba(10, 94, 176, 0.22);
  color: #ffffff;
  border-left-color: var(--accent-brass);
  font-weight: 600;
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
  background: rgba(255, 255, 255, 0.08);
  color: #9cb2cb;
}

.nav-item.active .nav-code {
  background: rgba(217, 130, 43, 0.24);
  color: #f7c38a;
}

.rail-footer {
  padding: 12px 14px;
  border-top: 1px solid var(--rail-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.user-name {
  font-size: 13px;
  font-weight: 600;
  color: #f0f4f8;
}

.user-meta {
  font-size: 11px;
  color: #8297b0;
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
}

.logout-btn:hover {
  background: rgba(192, 42, 42, 0.2);
  color: #ffb4b4;
}

.main-wrap {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.topbar {
  height: 58px;
  background: var(--surface-panel);
  border-bottom: 1px solid var(--border-hairline);
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.module-pill {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 4px;
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
}

.page-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-primary);
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.telemetry-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 11px;
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
}

.telemetry-pill.online {
  background: var(--signal-emerald-soft);
  color: var(--signal-emerald);
}

.swagger-link {
  font-size: 12px;
  color: var(--accent-hydraulic);
  text-decoration: none;
  padding: 4px 10px;
  border: 1px solid var(--border-hairline);
  border-radius: 4px;
}

.swagger-link:hover {
  background: var(--accent-hydraulic-soft);
}

.content {
  padding: 22px 24px 32px;
  max-width: 1440px;
  width: 100%;
}
</style>
