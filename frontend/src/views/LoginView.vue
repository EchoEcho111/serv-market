<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ArrowRight, Eye, EyeOff, Lock, User } from 'lucide-vue-next'

const router = useRouter()
const auth = useAuthStore()

const savedUser = localStorage.getItem('cqpb_remember_user') || ''
const username = ref(savedUser)
const password = ref('')
const rememberUser = ref(Boolean(savedUser))
const showPwd = ref(false)
const loading = ref(false)
const errorMsg = ref('')

async function onSubmit() {
  errorMsg.value = ''
  loading.value = true
  try {
    const u = username.value.trim()
    await auth.login(u, password.value)
    if (rememberUser.value) {
      localStorage.setItem('cqpb_remember_user', u)
    } else {
      localStorage.removeItem('cqpb_remember_user')
    }
    router.push('/workbench')
  } catch (e: unknown) {
    errorMsg.value = e instanceof Error ? e.message : '账号或密码错误，请重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <!-- Left: Chongqing Pump Precision Blueprint Showcase -->
    <section class="login-hero">
      <div class="blueprint-grid" aria-hidden="true"></div>

      <div class="hero-inner">
        <div class="brand-row">
          <div class="brand-emblem mono">CQPB</div>
          <div class="hero-tag">重庆水泵厂有限责任公司</div>
        </div>

        <h1 class="hero-title">
          营销及服务<br />
          <span class="title-accent">一体化管理系统</span>
        </h1>

        <p class="hero-desc">
          聚焦重型高压离心泵、核二级辅助给水泵与成套撬装装备全生命周期运营，统一协同客户档案、售前报价、合同审批、应收核销与 4S 远程运维服务。
        </p>

        <!-- Custom Hydraulic Multistage Pump Blueprint -->
        <div class="schematic-card">
          <div class="sc-head">
            <span class="mono sc-code">DG155-67×9 · 高压多级离心泵水力曲线</span>
            <span class="sc-live"><i class="pulse-dot"></i> 运行受控</span>
          </div>
          <svg viewBox="0 0 520 124" class="pump-svg" role="img" aria-label="高压多级泵水力运行蓝图">
            <defs>
              <linearGradient id="flowGrad" x1="0%" y1="0%" x2="100%" y2="0%">
                <stop offset="0%" stop-color="#38bdf8" stop-opacity="0.25" />
                <stop offset="50%" stop-color="#38bdf8" stop-opacity="0.95" />
                <stop offset="100%" stop-color="#f59e0b" stop-opacity="0.95" />
              </linearGradient>
              <linearGradient id="curveFill" x1="0%" y1="0%" x2="0%" y2="100%">
                <stop offset="0%" stop-color="#0066cc" stop-opacity="0.34" />
                <stop offset="100%" stop-color="#0066cc" stop-opacity="0" />
              </linearGradient>
            </defs>
            <line x1="12" y1="24" x2="508" y2="24" stroke="rgba(148,163,184,0.14)" stroke-dasharray="3 4" />
            <line x1="12" y1="62" x2="508" y2="62" stroke="rgba(148,163,184,0.14)" stroke-dasharray="3 4" />
            <line x1="12" y1="100" x2="508" y2="100" stroke="rgba(148,163,184,0.18)" />
            <rect x="20" y="34" width="144" height="56" rx="6" fill="rgba(0,102,204,0.16)" stroke="#3b82f6" stroke-width="1.3" />
            <line x1="8" y1="62" x2="178" y2="62" stroke="#93c5fd" stroke-width="1.5" stroke-dasharray="6 3" />
            <rect x="38" y="42" width="16" height="40" rx="2" fill="rgba(56,189,248,0.22)" stroke="#38bdf8" stroke-width="1.1" />
            <rect x="62" y="42" width="16" height="40" rx="2" fill="rgba(56,189,248,0.28)" stroke="#38bdf8" stroke-width="1.1" />
            <rect x="86" y="42" width="16" height="40" rx="2" fill="rgba(56,189,248,0.34)" stroke="#38bdf8" stroke-width="1.1" />
            <rect x="110" y="42" width="16" height="40" rx="2" fill="rgba(245,158,11,0.28)" stroke="#f59e0b" stroke-width="1.1" />
            <rect x="134" y="42" width="16" height="40" rx="2" fill="rgba(245,158,11,0.38)" stroke="#f59e0b" stroke-width="1.1" />
            <text x="20" y="114" fill="#94a3b8" font-size="9.5" font-family="SF Mono, JetBrains Mono, monospace">STAGE 1-9 IMPELLER</text>
            <path d="M 210 96 C 265 40, 340 28, 405 34 C 445 38, 478 52, 504 68 L 504 100 L 210 100 Z" fill="url(#curveFill)" />
            <path d="M 210 96 C 265 40, 340 28, 405 34 C 445 38, 478 52, 504 68" fill="none" stroke="url(#flowGrad)" stroke-width="2.4" stroke-linecap="round" />
            <circle cx="358" cy="31" r="4.5" fill="#f59e0b" />
            <circle cx="358" cy="31" r="9" fill="none" stroke="rgba(245,158,11,0.45)" stroke-width="1.2" />
            <text x="372" y="26" fill="#fde68a" font-size="9.5" font-family="SF Mono, JetBrains Mono, monospace">BEP · 155m³/h · 603m</text>
            <text x="210" y="114" fill="#94a3b8" font-size="9.5" font-family="SF Mono, JetBrains Mono, monospace">Q-H PERFORMANCE ENVELOPE</text>
          </svg>
        </div>

        <div class="hero-grid">
          <div class="hero-metric">
            <div class="m-name">客户主数据与日常协同</div>
            <div class="m-sub">客户全景视图 · 片区人员 · 公司资讯</div>
          </div>
          <div class="hero-metric">
            <div class="m-name">售前商机与降库报价</div>
            <div class="m-sub">分部门价格本 · 7 参数呆滞匹配</div>
          </div>
          <div class="hero-metric">
            <div class="m-name">合同会签与应收核销</div>
            <div class="m-sub">多级审批流 · 生产追踪 · 经营分析</div>
          </div>
          <div class="hero-metric">
            <div class="m-name">4S 售后与远程监测</div>
            <div class="m-sub">工单闭环 · 主动维保 · 专家诊断</div>
          </div>
        </div>
      </div>
    </section>

    <!-- Right: Clean Apple-Minimal Enterprise Sign-In -->
    <section class="login-box-wrap">
      <form class="login-card panel" @submit.prevent="onSubmit">
        <div class="card-head">
          <h2 class="card-title">账号登录</h2>
          <p class="card-sub">请使用企业员工账号登录工作台</p>
        </div>

        <div class="field">
          <label for="login-username">账号</label>
          <div class="inp-wrap">
            <User :size="15" class="inp-ic" />
            <input
              id="login-username"
              v-model="username"
              type="text"
              placeholder="请输入企业账号"
              autocomplete="username"
              required
            />
          </div>
        </div>

        <div class="field">
          <label for="login-password">密码</label>
          <div class="inp-wrap">
            <Lock :size="15" class="inp-ic" />
            <input
              id="login-password"
              v-model="password"
              :type="showPwd ? 'text' : 'password'"
              placeholder="请输入登录密码"
              autocomplete="current-password"
              required
            />
            <button type="button" class="eye-btn" :title="showPwd ? '隐藏密码' : '显示密码'" @click="showPwd = !showPwd">
              <EyeOff v-if="showPwd" :size="15" />
              <Eye v-else :size="15" />
            </button>
          </div>
        </div>

        <div class="aux-row">
          <label class="remember-lbl">
            <input v-model="rememberUser" type="checkbox" />
            <span>记住登录账号</span>
          </label>
        </div>

        <div v-if="errorMsg" class="error-box">{{ errorMsg }}</div>

        <button type="submit" class="btn btn-primary submit-btn" :disabled="loading">
          <span>{{ loading ? '正在登录...' : '登录系统' }}</span>
          <ArrowRight v-if="!loading" :size="15" />
        </button>

        <div class="card-foot">
          <span>重庆水泵厂有限责任公司 · 企业内部专用系统</span>
        </div>
      </form>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.25fr 1fr;
  background: var(--surface-canvas);
}

.login-hero {
  position: relative;
  overflow: hidden;
  background: radial-gradient(circle at 82% 18%, rgba(0, 102, 204, 0.34), transparent 46%),
    linear-gradient(155deg, #070d18 0%, #0d1a30 58%, #0a254d 100%);
  color: #edf2f7;
  padding: 56px;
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
  animation: modalRise 420ms var(--ease-apple);
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 22px;
}

.brand-emblem {
  padding: 5px 10px;
  border-radius: 7px;
  background: linear-gradient(135deg, #0a74e6, #0055b3);
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  box-shadow: 0 4px 14px rgba(0, 102, 204, 0.42);
}

.hero-tag {
  font-size: 13px;
  font-weight: 600;
  color: #cbd5e1;
  letter-spacing: 0.04em;
}

.hero-title {
  font-size: 38px;
  line-height: 1.22;
  margin: 0 0 14px;
  font-weight: 800;
  letter-spacing: -0.025em;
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
  line-height: 1.75;
  margin: 0 0 28px;
}

.schematic-card {
  margin-bottom: 22px;
  padding: 14px 16px 10px;
  border-radius: 12px;
  background: rgba(11, 18, 32, 0.62);
  border: 1px solid rgba(148, 163, 184, 0.18);
  backdrop-filter: blur(12px);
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
  letter-spacing: 0.04em;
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
  padding: 13px 15px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.m-name {
  font-size: 13px;
  font-weight: 600;
  color: #f8fafc;
  margin-bottom: 3px;
}

.m-sub {
  font-size: 11.5px;
  color: #94a3b8;
}

.login-box-wrap {
  display: grid;
  place-items: center;
  padding: 36px;
}

.login-card {
  width: 100%;
  max-width: 400px;
  padding: 36px 34px 28px;
  border-radius: 18px;
  animation: modalRise 380ms var(--ease-sheet);
}

.card-head {
  margin-bottom: 26px;
}

.card-title {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: -0.02em;
}

.card-sub {
  margin: 0;
  font-size: 13px;
  color: var(--ink-muted);
}

.field {
  margin-bottom: 16px;
}

.field label {
  display: block;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-secondary);
  margin-bottom: 7px;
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
  height: 42px;
  padding: 0 38px 0 38px;
  border: 1px solid var(--border-strong);
  border-radius: 10px;
  font-family: inherit;
  font-size: 14px;
  color: var(--ink-primary);
  background: #fff;
  outline: none;
  transition: border-color var(--dur-fast) var(--ease-apple),
    box-shadow var(--dur-fast) var(--ease-apple);
}

.inp-wrap input:focus {
  border-color: var(--accent-hydraulic);
  box-shadow: 0 0 0 3.5px rgba(0, 102, 204, 0.14);
}

.eye-btn {
  position: absolute;
  right: 8px;
  width: 30px;
  height: 30px;
  border: none;
  background: transparent;
  color: #64748b;
  cursor: pointer;
  display: grid;
  place-items: center;
  border-radius: 6px;
  transition: background-color 140ms var(--ease-apple), color 140ms var(--ease-apple);
}

.eye-btn:hover {
  background: var(--surface-subtle);
  color: var(--ink-primary);
}

.aux-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.remember-lbl {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  color: var(--ink-secondary);
  cursor: pointer;
}

.error-box {
  margin-bottom: 14px;
  padding: 9px 12px;
  border-radius: 8px;
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
  font-size: 12.5px;
  font-weight: 500;
}

.submit-btn {
  width: 100%;
  height: 44px;
  border-radius: 10px;
  font-size: 14.5px;
  font-weight: 600;
}

.card-foot {
  margin-top: 26px;
  padding-top: 16px;
  border-top: 1px solid var(--border-hairline);
  text-align: center;
  font-size: 11.5px;
  color: var(--ink-muted);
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
