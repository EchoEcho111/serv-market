<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ArrowRight, Eye, EyeOff, Lock, ShieldCheck, User } from 'lucide-vue-next'

const router = useRouter()
const auth = useAuthStore()

const username = ref('admin')
const password = ref('123456')
const showPwd = ref(false)
const loading = ref(false)
const errorMsg = ref('')

const presets = [
  { label: '系统管理员', scope: '全厂权限', user: 'admin' },
  { label: '销售内勤', scope: '报价/核销', user: 'sales_clerk' },
  { label: '片区负责人', scope: '①级审批', user: 'area_mgr' },
  { label: '部门负责人', scope: '②级审批', user: 'dept_mgr' },
  { label: '公司领导', scope: '③级/调价', user: 'exec_lead' },
  { label: '财务总监', scope: '④级终审', user: 'cfo' }
]

async function onSubmit() {
  errorMsg.value = ''
  loading.value = true
  try {
    await auth.login(username.value.trim(), password.value)
    router.push('/workbench')
  } catch (e: unknown) {
    errorMsg.value = e instanceof Error ? e.message : '登录失败'
  } finally {
    loading.value = false
  }
}

function fillAccount(u: string) {
  username.value = u
  password.value = '123456'
}
</script>

<template>
  <div class="login-page">
    <!-- Left: Precision Industrial Blueprint Hero -->
    <section class="login-hero">
      <div class="blueprint-grid" aria-hidden="true"></div>

      <div class="hero-inner">
        <div class="brand-row">
          <div class="brand-emblem mono">CQPB</div>
          <div class="hero-tag mono">CHONGQING PUMP · INTEGRATED MARKETING & 4S OPERATIONS</div>
        </div>

        <h1 class="hero-title">
          重庆水泵厂<br />
          <span class="title-accent">营销及服务一体化</span>管理系统
        </h1>

        <p class="hero-desc">
          面向重型高压多级离心泵、核二级辅泵与海上注水成套装备的工业级全生命周期平台，贯通客户主数据、降库报价、四级合同审批、FIFO应收核销与远程运行诊断。
        </p>

        <!-- Signature Element: Precision Hydraulic Pump Blueprint SVG -->
        <div class="schematic-card">
          <div class="sc-head">
            <span class="mono sc-code">HYDRAULIC TELEMETRY · DG155-67×9</span>
            <span class="sc-live"><i class="pulse-dot"></i> 全链路在线</span>
          </div>
          <svg viewBox="0 0 520 124" class="pump-svg" role="img" aria-label="高压多级泵水力运行蓝图">
            <defs>
              <linearGradient id="flowGrad" x1="0%" y1="0%" x2="100%" y2="0%">
                <stop offset="0%" stop-color="#38bdf8" stop-opacity="0.2" />
                <stop offset="50%" stop-color="#38bdf8" stop-opacity="0.95" />
                <stop offset="100%" stop-color="#f59e0b" stop-opacity="0.95" />
              </linearGradient>
              <linearGradient id="curveFill" x1="0%" y1="0%" x2="0%" y2="100%">
                <stop offset="0%" stop-color="#0f5cd7" stop-opacity="0.35" />
                <stop offset="100%" stop-color="#0f5cd7" stop-opacity="0" />
              </linearGradient>
            </defs>
            <!-- Engineering horizontal hairlines -->
            <line x1="12" y1="24" x2="508" y2="24" stroke="rgba(148,163,184,0.14)" stroke-dasharray="3 4" />
            <line x1="12" y1="62" x2="508" y2="62" stroke="rgba(148,163,184,0.14)" stroke-dasharray="3 4" />
            <line x1="12" y1="100" x2="508" y2="100" stroke="rgba(148,163,184,0.18)" />
            <!-- Multistage pump casing cross-section (left) -->
            <rect x="20" y="34" width="144" height="56" rx="6" fill="rgba(15,92,215,0.14)" stroke="#3b82f6" stroke-width="1.3" />
            <line x1="8" y1="62" x2="178" y2="62" stroke="#93c5fd" stroke-width="1.5" stroke-dasharray="6 3" />
            <rect x="38" y="42" width="16" height="40" rx="2" fill="rgba(56,189,248,0.22)" stroke="#38bdf8" stroke-width="1.1" />
            <rect x="62" y="42" width="16" height="40" rx="2" fill="rgba(56,189,248,0.28)" stroke="#38bdf8" stroke-width="1.1" />
            <rect x="86" y="42" width="16" height="40" rx="2" fill="rgba(56,189,248,0.34)" stroke="#38bdf8" stroke-width="1.1" />
            <rect x="110" y="42" width="16" height="40" rx="2" fill="rgba(245,158,11,0.28)" stroke="#f59e0b" stroke-width="1.1" />
            <rect x="134" y="42" width="16" height="40" rx="2" fill="rgba(245,158,11,0.38)" stroke="#f59e0b" stroke-width="1.1" />
            <text x="20" y="114" fill="#94a3b8" font-size="9.5" font-family="JetBrains Mono, monospace">STAGE 1-9 IMPELLER</text>
            <!-- Hydraulic head/efficiency curve (right) -->
            <path d="M 210 96 C 265 40, 340 28, 405 34 C 445 38, 478 52, 504 68 L 504 100 L 210 100 Z" fill="url(#curveFill)" />
            <path d="M 210 96 C 265 40, 340 28, 405 34 C 445 38, 478 52, 504 68" fill="none" stroke="url(#flowGrad)" stroke-width="2.4" stroke-linecap="round" />
            <circle cx="358" cy="31" r="4.5" fill="#f59e0b" />
            <circle cx="358" cy="31" r="9" fill="none" stroke="rgba(245,158,11,0.45)" stroke-width="1.2" />
            <text x="372" y="26" fill="#fde68a" font-size="9.5" font-family="JetBrains Mono, monospace">BEP · 155m³/h · 603m</text>
            <text x="210" y="114" fill="#94a3b8" font-size="9.5" font-family="JetBrains Mono, monospace">Q-H PERFORMANCE ENVELOPE</text>
          </svg>
        </div>

        <div class="hero-grid">
          <div class="hero-metric">
            <div class="mono m-code">01 · 4.1 / 4.7 / 4.8</div>
            <div class="m-name">客户360°与协同底座</div>
          </div>
          <div class="hero-metric">
            <div class="mono m-code">02 · 4.2 / 4.4</div>
            <div class="m-name">商机报价与7参数降库</div>
          </div>
          <div class="hero-metric">
            <div class="mono m-code">03 · 4.3 / 4.5 / BI</div>
            <div class="m-name">四级会签与FIFO应收</div>
          </div>
          <div class="hero-metric">
            <div class="mono m-code">04 · 4.6</div>
            <div class="m-name">4S主动维保与远程诊断</div>
          </div>
        </div>
      </div>
    </section>

    <!-- Right: Calm Studio Authentication Card -->
    <section class="login-box-wrap">
      <form class="login-card panel" @submit.prevent="onSubmit">
        <div class="card-head">
          <div class="shield-pill">
            <ShieldCheck :size="15" />
            <span>JWT 无状态认证 · RBAC 角色隔离</span>
          </div>
          <h2 class="card-title">登录工作台</h2>
          <p class="card-sub">输入企业账号密码，或选择下方内置演示角色体验审批流</p>
        </div>

        <div class="field">
          <label>登录账号</label>
          <div class="inp-wrap">
            <User :size="15" class="inp-ic" />
            <input v-model="username" type="text" placeholder="请输入账号" autocomplete="username" required />
          </div>
        </div>

        <div class="field">
          <label>登录密码</label>
          <div class="inp-wrap">
            <Lock :size="15" class="inp-ic" />
            <input
              v-model="password"
              :type="showPwd ? 'text' : 'password'"
              placeholder="请输入密码"
              autocomplete="current-password"
              required
            />
            <button type="button" class="eye-btn" :title="showPwd ? '隐藏密码' : '显示密码'" @click="showPwd = !showPwd">
              <EyeOff v-if="showPwd" :size="15" />
              <Eye v-else :size="15" />
            </button>
          </div>
        </div>

        <div v-if="errorMsg" class="error-box">{{ errorMsg }}</div>

        <button type="submit" class="btn btn-primary submit-btn" :disabled="loading">
          <span>{{ loading ? '正在验证身份...' : '进入全链路工作台' }}</span>
          <ArrowRight v-if="!loading" :size="15" />
        </button>

        <div class="preset-block">
          <div class="preset-title">
            <span>演示角色一键填充</span>
            <span class="mono pwd-tag">默认密码 123456</span>
          </div>
          <div class="preset-grid">
            <button
              v-for="p in presets"
              :key="p.user"
              type="button"
              class="preset-chip"
              :class="{ active: username === p.user }"
              @click="fillAccount(p.user)"
            >
              <span class="pc-name">{{ p.label }}</span>
              <span class="pc-scope mono">{{ p.scope }}</span>
            </button>
          </div>
        </div>
      </form>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.28fr 1fr;
  background: var(--surface-canvas);
}

.login-hero {
  position: relative;
  overflow: hidden;
  background: radial-gradient(circle at 82% 18%, rgba(15, 92, 215, 0.34), transparent 46%),
    linear-gradient(155deg, #070d18 0%, #0d1a30 58%, #0a254d 100%);
  color: #edf2f7;
  padding: 52px 56px;
  display: flex;
  align-items: center;
}

.blueprint-grid {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(148, 163, 184, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.06) 1px, transparent 1px);
  background-size: 28px 28px;
  pointer-events: none;
}

.hero-inner {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 560px;
  margin: 0 auto;
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.brand-emblem {
  padding: 5px 10px;
  border-radius: 6px;
  background: linear-gradient(135deg, #1668eb, #0b4ab0);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  box-shadow: 0 4px 14px rgba(15, 92, 215, 0.45);
}

.hero-tag {
  font-size: 11px;
  letter-spacing: 0.1em;
  color: #f6c478;
}

.hero-title {
  font-size: 36px;
  line-height: 1.22;
  margin: 0 0 14px;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: #ffffff;
}

.title-accent {
  background: linear-gradient(90deg, #93c5fd 0%, #ffffff 65%, #fcd34d 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero-desc {
  color: #b2c4da;
  font-size: 13.5px;
  line-height: 1.7;
  margin: 0 0 26px;
}

.schematic-card {
  margin-bottom: 22px;
  padding: 14px 16px 10px;
  border-radius: 10px;
  background: rgba(11, 18, 32, 0.62);
  border: 1px solid rgba(148, 163, 184, 0.18);
  backdrop-filter: blur(8px);
}

.sc-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
  font-size: 11px;
}

.sc-code {
  color: #93c5fd;
  letter-spacing: 0.06em;
}

.sc-live {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #6ee7b7;
  font-weight: 600;
}

.pulse-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #10b981;
  box-shadow: 0 0 0 4px rgba(16, 185, 129, 0.22);
}

.pump-svg {
  width: 100%;
  height: auto;
  display: block;
}

.hero-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.hero-metric {
  padding: 12px 14px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.045);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.m-code {
  font-size: 11px;
  color: #7dd3fc;
  margin-bottom: 3px;
}

.m-name {
  font-size: 13px;
  font-weight: 600;
  color: #f1f5f9;
}

.login-box-wrap {
  display: grid;
  place-items: center;
  padding: 36px;
}

.login-card {
  width: 100%;
  max-width: 428px;
  padding: 32px 32px 28px;
  border-radius: var(--radius-lg);
}

.card-head {
  margin-bottom: 22px;
}

.shield-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  font-size: 11.5px;
  font-weight: 600;
  margin-bottom: 12px;
}

.card-title {
  margin: 0 0 4px;
  font-size: 22px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.card-sub {
  margin: 0;
  font-size: 12.5px;
  color: var(--ink-muted);
}

.field {
  margin-bottom: 14px;
}

.field label {
  display: block;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-secondary);
  margin-bottom: 6px;
}

.inp-wrap {
  position: relative;
  display: flex;
  align-items: center;
}

.inp-ic {
  position: absolute;
  left: 12px;
  color: #94a3b8;
  pointer-events: none;
}

.inp-wrap input {
  width: 100%;
  height: 40px;
  padding: 0 36px 0 36px;
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-sm);
  font-family: inherit;
  font-size: 14px;
  color: var(--ink-primary);
  background: #fff;
  outline: none;
  transition: border-color 0.15s, box-shadow 0.15s;
}

.inp-wrap input:focus {
  border-color: var(--accent-hydraulic);
  box-shadow: 0 0 0 3px rgba(15, 92, 215, 0.14);
}

.eye-btn {
  position: absolute;
  right: 8px;
  width: 28px;
  height: 28px;
  border: none;
  background: transparent;
  color: #64748b;
  cursor: pointer;
  display: grid;
  place-items: center;
  border-radius: 4px;
}

.eye-btn:hover {
  background: var(--surface-subtle);
  color: var(--ink-primary);
}

.error-box {
  margin-bottom: 12px;
  padding: 9px 12px;
  border-radius: 6px;
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
  font-size: 12.5px;
  font-weight: 500;
}

.submit-btn {
  width: 100%;
  height: 42px;
  font-size: 14px;
  font-weight: 600;
  margin-top: 4px;
}

.preset-block {
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px solid var(--border-hairline);
}

.preset-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: var(--ink-muted);
  margin-bottom: 10px;
}

.pwd-tag {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 4px;
  background: var(--surface-subtle);
  border: 1px solid var(--border-hairline);
  color: var(--ink-secondary);
}

.preset-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.preset-chip {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 7px 10px;
  border-radius: 6px;
  border: 1px solid var(--border-hairline);
  background: var(--surface-subtle);
  color: var(--ink-secondary);
  cursor: pointer;
  font-family: inherit;
  transition: all 0.14s ease;
}

.pc-name {
  font-size: 12px;
  font-weight: 600;
}

.pc-scope {
  font-size: 10.5px;
  color: var(--ink-muted);
}

.preset-chip:hover {
  border-color: #93c5fd;
  background: #f8fbff;
}

.preset-chip.active {
  border-color: var(--accent-hydraulic);
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
}

.preset-chip.active .pc-scope {
  color: var(--accent-hydraulic);
}

@media (max-width: 960px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .login-hero {
    padding: 36px 24px;
  }
}
</style>
