<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { Eye, EyeOff, Lock, User } from 'lucide-vue-next'

const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const showPassword = ref(false)
const rememberAccount = ref(true)
const loading = ref(false)
const errorMsg = ref('')

onMounted(() => {
  const saved = localStorage.getItem('cqpb_saved_account')
  if (saved) {
    username.value = saved
  }
})

async function handleLogin() {
  errorMsg.value = ''
  const u = username.value.trim()
  if (!u || !password.value) {
    errorMsg.value = '请输入账号和密码'
    return
  }
  loading.value = true
  try {
    await auth.login(u, password.value)
    if (rememberAccount.value) {
      localStorage.setItem('cqpb_saved_account', u)
    } else {
      localStorage.removeItem('cqpb_saved_account')
    }
    router.push('/workbench')
  } catch (err: any) {
    errorMsg.value = err?.response?.data?.message || err?.message || '账号或密码错误，请核对后重试'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-page">
    <!-- Left Graphite Engineering Showcase -->
    <section class="brand-panel">
      <div class="brand-inner">
        <header class="brand-header">
          <div class="brand-mark">CQ</div>
          <div class="brand-meta">
            <div class="brand-name">重庆水泵厂有限责任公司</div>
            <div class="brand-sub">Chongqing Pump Industry</div>
          </div>
        </header>

        <div class="hero-copy">
          <h1>营销及服务一体化管理系统</h1>
          <p>
            贯穿客户档案、商机报价、合同审批、生产履约、应收核销与 4S 设备远程运维的企业数字业务平台。
          </p>
        </div>

        <figure class="blueprint-frame">
          <svg
            viewBox="0 0 460 220"
            class="pump-svg"
            role="img"
            aria-label="多级高压离心泵结构与水力特性简图"
          >
            <g stroke="currentColor" stroke-opacity="0.08" stroke-width="1">
              <path d="M0 44 H460 M0 88 H460 M0 132 H460 M0 176 H460" />
              <path d="M76 0 V220 M152 0 V220 M228 0 V220 M304 0 V220 M380 0 V220" />
            </g>

            <rect x="44" y="166" width="232" height="10" rx="2" fill="currentColor" fill-opacity="0.16" stroke="currentColor" stroke-opacity="0.38" />
            <rect x="64" y="102" width="66" height="64" rx="4" fill="currentColor" fill-opacity="0.1" stroke="currentColor" stroke-opacity="0.55" stroke-width="1.4" />
            <line x1="74" y1="112" x2="74" y2="156" stroke="currentColor" stroke-opacity="0.3" />
            <line x1="86" y1="112" x2="86" y2="156" stroke="currentColor" stroke-opacity="0.3" />
            <line x1="98" y1="112" x2="98" y2="156" stroke="currentColor" stroke-opacity="0.3" />
            <line x1="110" y1="112" x2="110" y2="156" stroke="currentColor" stroke-opacity="0.3" />

            <rect x="130" y="126" width="22" height="16" rx="2" fill="currentColor" fill-opacity="0.22" stroke="currentColor" stroke-opacity="0.6" />
            <line x1="126" y1="134" x2="262" y2="134" stroke="var(--accent-hydraulic)" stroke-width="2" stroke-dasharray="6 4" />

            <g stroke="currentColor" stroke-opacity="0.72" stroke-width="1.4" fill="currentColor" fill-opacity="0.08">
              <rect x="152" y="96" width="16" height="70" rx="2" />
              <rect x="168" y="96" width="16" height="70" rx="2" />
              <rect x="184" y="96" width="16" height="70" rx="2" />
              <rect x="200" y="96" width="16" height="70" rx="2" />
              <rect x="216" y="96" width="16" height="70" rx="2" />
              <rect x="232" y="96" width="22" height="70" rx="3" />
            </g>

            <rect x="156" y="66" width="20" height="30" rx="2" fill="currentColor" fill-opacity="0.12" stroke="currentColor" stroke-opacity="0.7" stroke-width="1.4" />
            <line x1="148" y1="66" x2="184" y2="66" stroke="currentColor" stroke-opacity="0.8" stroke-width="2.5" />
            <rect x="228" y="66" width="20" height="30" rx="2" fill="currentColor" fill-opacity="0.12" stroke="currentColor" stroke-opacity="0.7" stroke-width="1.4" />
            <line x1="220" y1="66" x2="256" y2="66" stroke="currentColor" stroke-opacity="0.8" stroke-width="2.5" />

            <g transform="translate(296, 36)">
              <rect x="0" y="0" width="142" height="128" rx="6" fill="currentColor" fill-opacity="0.06" stroke="currentColor" stroke-opacity="0.18" />
              <path d="M18 106 H126 M18 106 V24" stroke="currentColor" stroke-opacity="0.4" stroke-width="1.2" />
              <path d="M18 38 C 56 38, 92 52, 122 86" fill="none" stroke="var(--accent-hydraulic)" stroke-width="2.2" />
              <path d="M18 96 C 48 64, 84 44, 120 68" fill="none" stroke="currentColor" stroke-opacity="0.6" stroke-width="1.6" stroke-dasharray="4 3" />
              <text x="16" y="18" fill="currentColor" fill-opacity="0.72" font-size="9" font-family="JetBrains Mono, monospace">DG155-67×9 Q-H</text>
              <text x="20" y="120" fill="currentColor" fill-opacity="0.52" font-size="8.5" font-family="JetBrains Mono, monospace">Q 155 m³/h · H 603 m</text>
            </g>
          </svg>
        </figure>

        <footer class="brand-footer">
          <span>重泵企业内部业务平台</span>
          <span>数据加密传输</span>
        </footer>
      </div>
    </section>

    <!-- Right Minimal Apple Login Sheet -->
    <section class="form-panel">
      <div class="form-card">
        <div class="mobile-brand" aria-hidden="true">
          <div class="brand-mark">CQ</div>
          <div>
            <div class="mb-title">重庆水泵厂有限责任公司</div>
            <div class="mb-sub">营销及服务一体化管理系统</div>
          </div>
        </div>

        <div class="form-head">
          <h2>账号登录</h2>
          <p>请使用您的企业工号或系统账号登录工作台</p>
        </div>

        <form class="login-form" @submit.prevent="handleLogin">
          <div class="field">
            <label for="login-username">账号</label>
            <div class="input-wrap">
              <User :size="16" class="field-ic" aria-hidden="true" />
              <input
                id="login-username"
                v-model="username"
                name="username"
                class="input full-inp"
                placeholder="请输入登录账号…"
                autocomplete="username"
                spellcheck="false"
                required
              />
            </div>
          </div>

          <div class="field">
            <label for="login-password">密码</label>
            <div class="input-wrap">
              <Lock :size="16" class="field-ic" aria-hidden="true" />
              <input
                id="login-password"
                v-model="password"
                name="password"
                :type="showPassword ? 'text' : 'password'"
                class="input full-inp has-suffix"
                placeholder="请输入登录密码…"
                autocomplete="current-password"
                required
              />
              <button
                type="button"
                class="eye-btn"
                :aria-label="showPassword ? '隐藏密码' : '显示密码'"
                @click="showPassword = !showPassword"
              >
                <EyeOff v-if="showPassword" :size="16" aria-hidden="true" />
                <Eye v-else :size="16" aria-hidden="true" />
              </button>
            </div>
          </div>

          <div class="form-options">
            <label class="remember-row">
              <input v-model="rememberAccount" type="checkbox" />
              <span>记住登录账号</span>
            </label>
          </div>

          <div v-if="errorMsg" class="err-box" role="alert" aria-live="polite">{{ errorMsg }}</div>

          <button type="submit" class="btn btn-primary submit-btn" :disabled="loading">
            {{ loading ? '正在验证身份…' : '登录系统' }}
          </button>
        </form>

        <p class="form-foot">如需开通权限或重置密码，请联系信息中心管理员</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(420px, 1.05fr) minmax(380px, 0.95fr);
  background: var(--surface-canvas);
}

/* Left Graphite Showcase */
.brand-panel {
  background: var(--surface-graphite);
  color: var(--ink-graphite);
  padding: var(--space-8) 56px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.brand-inner {
  max-width: 520px;
  width: 100%;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: var(--space-8);
}

.brand-header {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.brand-mark {
  width: 40px;
  height: 40px;
  border-radius: var(--radius-md);
  background: var(--accent-hydraulic);
  color: var(--ink-inverse);
  display: grid;
  place-items: center;
  font-family: var(--font-display);
  font-weight: 700;
  font-size: 16px;
}

.brand-name {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-graphite);
}

.brand-sub {
  font-size: 12px;
  color: var(--ink-graphite-muted);
  margin-top: 2px;
}

.hero-copy h1 {
  margin: 0;
  font-size: 32px;
  font-weight: 700;
  line-height: 1.18;
  color: var(--ink-graphite);
  text-wrap: balance;
  overflow-wrap: break-word;
  min-width: 0;
}

.hero-copy p {
  margin: var(--space-3) 0 0;
  font-size: 14px;
  line-height: 1.7;
  color: var(--ink-graphite-2);
}

.blueprint-frame {
  margin: 0;
  padding: var(--space-4);
  border-radius: var(--radius-md);
  background: var(--surface-graphite-2);
  border: 1px solid var(--border-graphite);
  color: var(--ink-graphite);
}

.pump-svg {
  width: 100%;
  height: auto;
  display: block;
}

.brand-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: var(--ink-graphite-muted);
  padding-top: var(--space-4);
  border-top: 1px solid var(--border-graphite);
}

/* Right Minimal Login Sheet */
.form-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-8);
  background: var(--surface-elevated);
}

.form-card {
  width: 100%;
  max-width: 380px;
}

.form-head {
  margin-bottom: var(--space-6);
}

.form-head h2 {
  margin: 0;
  font-size: 26px;
  font-weight: 700;
  color: var(--ink-primary);
  text-wrap: balance;
  overflow-wrap: break-word;
}

.form-head p {
  margin: var(--space-2) 0 0;
  font-size: 14px;
  color: var(--ink-muted);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.field {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.field label {
  font-size: 13px;
  font-weight: 500;
  color: var(--ink-secondary);
}

.input-wrap {
  position: relative;
  display: flex;
  align-items: center;
}

.field-ic {
  position: absolute;
  left: var(--space-3);
  color: var(--ink-muted);
  pointer-events: none;
}

.full-inp {
  width: 100%;
  height: 44px;
  padding-left: 40px;
  font-size: 14px;
}

.full-inp.has-suffix {
  padding-right: 40px;
}

.eye-btn {
  position: absolute;
  right: var(--space-2);
  width: 32px;
  height: 32px;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  color: var(--ink-muted);
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-apple),
    background-color var(--dur-fast) var(--ease-apple);
}

.eye-btn:hover {
  color: var(--ink-primary);
  background: var(--surface-subtle);
}

.form-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.remember-row {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  font-size: 13px;
  color: var(--ink-secondary);
  cursor: pointer;
  user-select: none;
}

.remember-row input {
  width: 16px;
  height: 16px;
  accent-color: var(--accent-hydraulic);
}

.err-box {
  padding: var(--space-3);
  border-radius: var(--radius-sm);
  background: var(--signal-crimson-soft);
  border: 1px solid var(--signal-crimson-border);
  color: var(--signal-crimson);
  font-size: 13px;
}

.submit-btn {
  width: 100%;
  height: 44px;
  font-size: 14px;
  font-weight: 600;
  margin-top: var(--space-2);
}

.form-foot {
  margin: var(--space-6) 0 0;
  text-align: center;
  font-size: 12px;
  color: var(--ink-muted);
}

.mobile-brand {
  display: none;
  align-items: center;
  gap: var(--space-3);
  margin-bottom: var(--space-6);
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--border-hairline);
}

.mb-title {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-primary);
}

.mb-sub {
  font-size: 12px;
  color: var(--ink-muted);
  margin-top: 2px;
}

@media (max-width: 960px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .brand-panel {
    display: none;
  }
  .mobile-brand {
    display: flex;
  }
}
</style>
