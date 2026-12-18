<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import PumpEmblemCanvas from '@/components/PumpEmblemCanvas.vue'
import { ArrowRight, Eye, EyeOff } from 'lucide-vue-next'

const router = useRouter()
const auth = useAuthStore()

const username = ref('')
const password = ref('')
const showPassword = ref(false)
const rememberAccount = ref(true)
const loading = ref(false)
const errorMsg = ref('')

// Choreographed opening state machine (inspired by fluid FLIP emblem-to-login morph)
const introStage = ref(0) // 0: pre, 1: sweep-in, 2: cobalt-wave, 3: settled
const isPre = ref(true)
const isZoomed = ref(true)
const focusField = ref<'none' | 'username' | 'password'>('none')
const flipTransform = ref('')

const stageRef = ref<HTMLElement | null>(null)
const emblemWrapRef = ref<HTMLElement | null>(null)
const timers: number[] = []

const canSubmitInline = computed(() => username.value.trim().length > 0 && password.value.length > 0)

function clearTimers() {
  while (timers.length) {
    window.clearTimeout(timers.pop())
  }
}

function computeCenterFlip() {
  const el = emblemWrapRef.value
  if (!el) return
  const rect = el.getBoundingClientRect()
  const vw = window.innerWidth
  const vh = window.innerHeight
  const dx = vw / 2 - (rect.left + rect.width / 2)
  const dy = vh / 2 - (rect.top + rect.height / 2)
  const scale = vw <= 760 ? 1.18 : 1.32
  flipTransform.value = `translate3d(${dx.toFixed(1)}px, ${dy.toFixed(1)}px, 0) scale(${scale})`
}

function skipIntroNow() {
  if (!isPre.value) return
  clearTimers()
  isZoomed.value = false
  introStage.value = 3
  flipTransform.value = ''
  isPre.value = false
}

function onSkipKey(e: KeyboardEvent) {
  if (isPre.value && (e.key === 'Escape' || e.key === 'Enter' || e.key === ' ')) {
    skipIntroNow()
  }
}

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

onMounted(() => {
  const saved = localStorage.getItem('cqpb_saved_account')
  if (saved) {
    username.value = saved
  }

  window.addEventListener('keydown', onSkipKey)

  const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduceMotion) {
    isZoomed.value = false
    isPre.value = false
    introStage.value = 3
    flipTransform.value = ''
    return
  }

  // Place emblem dead-center via FLIP before first visible paint
  computeCenterFlip()

  // Choreographed opening sequence (~2.2s total, interruptible anytime)
  timers.push(
    window.setTimeout(() => {
      // 1. Slow cinematic camera pull-back
      isZoomed.value = false
    }, 50)
  )

  timers.push(
    window.setTimeout(() => {
      // 2. Dot-matrix impeller & volute sweep-in
      introStage.value = 1
    }, 180)
  )

  timers.push(
    window.setTimeout(() => {
      // 3. Hydraulic cobalt rim-glow wave pass
      introStage.value = 2
    }, 1020)
  )

  timers.push(
    window.setTimeout(() => {
      // 4. FLIP glide to split-screen + staggered form entrance
      introStage.value = 3
      flipTransform.value = ''
      isPre.value = false
    }, 1780)
  )
})

onBeforeUnmount(() => {
  clearTimers()
  window.removeEventListener('keydown', onSkipKey)
})
</script>

<template>
  <div
    ref="stageRef"
    class="login-stage"
    :class="{ 'is-pre': isPre, 'is-zoomed': isZoomed }"
    @click="isPre && skipIntroNow()"
  >
    <!-- Full-Bleed Architectural Dot-Matrix Backdrop -->
    <div class="dot-grid-bg" aria-hidden="true"></div>

    <!-- Camera Pullback Wrapper -->
    <div class="camera-shell">
      <!-- Left Emblem Stage (44% on desktop, top area on mobile) -->
      <section class="emblem-stage" aria-label="重庆水泵厂品牌视觉">
        <div
          ref="emblemWrapRef"
          class="emblem-flip-wrap"
          :style="flipTransform ? { transform: flipTransform } : undefined"
        >
          <PumpEmblemCanvas :stage="introStage" :focus-field="focusField" />
          <div class="emblem-caption" :class="{ visible: !isPre }">
            <span class="ec-name">重庆水泵厂</span>
            <span class="ec-sub">营销及服务一体化管理系统</span>
          </div>
        </div>

        <footer class="stage-footer" :class="{ visible: !isPre }">
          <span>重庆水泵厂有限责任公司</span>
          <span>内部业务数字平台</span>
        </footer>
      </section>

      <!-- Right Pure-White Login Sheet (56% on desktop, rounded bottom sheet on mobile) -->
      <section class="form-sheet" :class="{ visible: !isPre }" aria-label="企业账号登录">
        <div class="form-container">
          <header class="form-head">
            <div class="head-row">
              <h1>账号登录</h1>
              <div class="step-dots" aria-hidden="true">
                <span class="s-dot" :class="{ active: username.trim().length > 0 }"></span>
                <span class="s-dot" :class="{ active: password.length > 0 }"></span>
              </div>
            </div>
            <p class="head-sub">请使用您的企业工号或系统账号进入工作台</p>
          </header>

          <form class="login-form" @submit.prevent="handleLogin">
            <!-- Unified Apple-Minimal Stacked Input Surface -->
            <div class="stacked-card" :class="{ 'has-focus': focusField !== 'none' }">
              <div class="stack-row">
                <label class="sr-only" for="login-username">账号</label>
                <input
                  id="login-username"
                  v-model="username"
                  name="username"
                  type="text"
                  class="stack-input"
                  placeholder="请输入登录账号…"
                  autocomplete="username"
                  spellcheck="false"
                  required
                  @focus="focusField = 'username'"
                  @blur="focusField = 'none'"
                />
              </div>

              <div class="stack-divider" aria-hidden="true"></div>

              <div class="stack-row">
                <label class="sr-only" for="login-password">密码</label>
                <input
                  id="login-password"
                  v-model="password"
                  name="password"
                  :type="showPassword ? 'text' : 'password'"
                  class="stack-input"
                  placeholder="请输入登录密码…"
                  autocomplete="current-password"
                  required
                  @focus="focusField = 'password'"
                  @blur="focusField = 'none'"
                />
                <div class="row-actions">
                  <button
                    type="button"
                    class="icon-action"
                    :aria-label="showPassword ? '隐藏密码' : '显示密码'"
                    @click="showPassword = !showPassword"
                  >
                    <EyeOff v-if="showPassword" :size="16" aria-hidden="true" />
                    <Eye v-else :size="16" aria-hidden="true" />
                  </button>
                  <button
                    type="submit"
                    class="circle-go"
                    :class="{ ready: canSubmitInline }"
                    :disabled="loading"
                    aria-label="立即登录"
                  >
                    <ArrowRight :size="16" aria-hidden="true" />
                  </button>
                </div>
              </div>
            </div>

            <div class="meta-row">
              <label class="remember-row">
                <input v-model="rememberAccount" type="checkbox" />
                <span>记住登录账号</span>
              </label>
              <span class="meta-hint">信息中心统一认证</span>
            </div>

            <div v-if="errorMsg" class="err-box" role="alert" aria-live="polite">
              {{ errorMsg }}
            </div>

            <button type="submit" class="btn btn-primary submit-btn" :disabled="loading">
              {{ loading ? '正在验证身份…' : '登录系统' }}
            </button>
          </form>
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.login-stage {
  position: relative;
  min-height: 100vh;
  width: 100%;
  overflow: hidden;
  background: var(--surface-canvas);
}

/* Dotted Matrix Architectural Canvas */
.dot-grid-bg {
  position: fixed;
  inset: 0;
  pointer-events: none;
  background-image: radial-gradient(circle, var(--border-strong) 1px, transparent 1.25px);
  background-size: 16px 16px;
  opacity: 0.52;
  transition: opacity 600ms var(--ease-apple);
}

.login-stage.is-pre .dot-grid-bg {
  opacity: 0.95;
}

/* Cinematic Camera Pullback Shell */
.camera-shell {
  position: relative;
  z-index: 1;
  min-height: 100vh;
  display: flex;
  transform: scale(1);
  transition: transform 2400ms var(--ease-apple);
}

.login-stage.is-zoomed .camera-shell {
  transform: scale(1.06);
}

/* Left 44% Emblem Stage */
.emblem-stage {
  position: relative;
  width: 44%;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: var(--space-8);
}

.emblem-flip-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  will-change: transform;
  transform: translate3d(0, 0, 0) scale(1);
  transition: transform 880ms var(--ease-sheet);
}

.login-stage.is-pre .emblem-flip-wrap {
  transition: none;
}

.emblem-caption {
  margin-top: var(--space-3);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--space-1);
  opacity: 0;
  transform: translateY(8px);
  transition: opacity 480ms var(--ease-apple) 260ms,
    transform 560ms var(--ease-sheet) 260ms;
}

.emblem-caption.visible {
  opacity: 1;
  transform: translateY(0);
}

.ec-name {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--ink-primary);
}

.ec-sub {
  font-size: 12px;
  color: var(--ink-muted);
}

.stage-footer {
  position: absolute;
  left: var(--space-8);
  right: var(--space-8);
  bottom: var(--space-5);
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: var(--ink-muted);
  opacity: 0;
  transition: opacity 480ms var(--ease-apple) 360ms;
}

.stage-footer.visible {
  opacity: 1;
}

/* Right 56% Pure-White Sheet */
.form-sheet {
  flex: 1;
  min-height: 100vh;
  background: var(--surface-elevated);
  border-left: 1px solid var(--border-hairline);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-8);
  opacity: 0;
  visibility: hidden;
  transform: translate3d(64px, 0, 0);
  transition: transform 780ms var(--ease-sheet) 200ms,
    opacity 480ms var(--ease-apple) 200ms,
    visibility 0s linear 200ms;
}

.form-sheet.visible {
  opacity: 1;
  visibility: visible;
  transform: translate3d(0, 0, 0);
}

.form-container {
  width: 100%;
  max-width: 380px;
}

.form-head {
  margin-bottom: var(--space-6);
}

.head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}

.form-head h1 {
  margin: 0;
  font-size: 30px;
  font-weight: 700;
  line-height: 1.15;
  color: var(--ink-primary);
  text-wrap: balance;
}

.step-dots {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.s-dot {
  width: 6px;
  height: 6px;
  border-radius: var(--radius-pill);
  background: var(--border-strong);
  transition: background-color var(--dur-fast) var(--ease-apple),
    transform var(--dur-fast) var(--ease-apple);
}

.s-dot.active {
  background: var(--accent-hydraulic);
  transform: scale(1.15);
}

.head-sub {
  margin: var(--space-2) 0 0;
  font-size: 14px;
  color: var(--ink-muted);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

/* Unified Apple-Minimal Stacked Input Surface */
.stacked-card {
  background: var(--surface-canvas);
  border: 1px solid var(--border-hairline);
  border-radius: var(--radius-lg);
  overflow: hidden;
  transition: border-color var(--dur-fast) var(--ease-apple),
    box-shadow var(--dur-fast) var(--ease-apple);
}

.stacked-card.has-focus {
  border-color: var(--accent-hydraulic);
  box-shadow: 0 0 0 2px var(--accent-hydraulic-ring);
}

.stack-row {
  display: flex;
  align-items: center;
  min-height: 54px;
  padding: 0 var(--space-3) 0 var(--space-4);
  gap: var(--space-2);
}

.stack-divider {
  height: 1px;
  background: var(--border-hairline);
  margin: 0 var(--space-4);
}

.stack-input {
  flex: 1;
  min-width: 0;
  height: 52px;
  border: none;
  background: transparent;
  color: var(--ink-primary);
  font-family: var(--font-sans);
  font-size: 15px;
  outline: none;
}

.stack-input::placeholder {
  color: var(--ink-muted);
  opacity: 0.72;
}

.stack-input:focus-visible {
  outline: none;
}

.row-actions {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  flex-shrink: 0;
}

.icon-action {
  width: 34px;
  height: 34px;
  border: none;
  border-radius: var(--radius-pill);
  background: transparent;
  color: var(--ink-muted);
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: color var(--dur-fast) var(--ease-apple),
    background-color var(--dur-fast) var(--ease-apple);
}

.icon-action:hover {
  color: var(--ink-primary);
  background: var(--surface-hover);
}

.circle-go {
  width: 34px;
  height: 34px;
  border-radius: var(--radius-pill);
  border: 1.5px solid var(--border-strong);
  background: transparent;
  color: var(--ink-muted);
  display: grid;
  place-items: center;
  cursor: pointer;
  transition: transform var(--dur-press) var(--ease-apple),
    background-color var(--dur-fast) var(--ease-apple),
    border-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple);
}

.circle-go.ready {
  background: var(--accent-hydraulic);
  border-color: var(--accent-hydraulic);
  color: var(--ink-inverse);
}

.circle-go.ready:hover:not(:disabled) {
  background: var(--accent-hydraulic-hover);
  border-color: var(--accent-hydraulic-hover);
}

.circle-go:active:not(:disabled) {
  transform: scale(0.92);
}

.meta-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: 0 var(--space-1);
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

.meta-hint {
  font-size: 12px;
  color: var(--ink-muted);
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
  height: 46px;
  border-radius: var(--radius-md);
  font-size: 15px;
  font-weight: 600;
}

.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

/* Mobile Responsive Bottom-Sheet Morph (<= 760px) */
@media (max-width: 760px) {
  .camera-shell {
    flex-direction: column;
    justify-content: space-between;
  }

  .emblem-stage {
    width: 100%;
    min-height: 290px;
    flex: 1;
    padding: var(--space-6) var(--space-4) var(--space-4);
  }

  .stage-footer {
    display: none;
  }

  .form-sheet {
    width: 100%;
    min-height: auto;
    flex: 0 0 auto;
    border-left: none;
    border-top: 1px solid var(--border-hairline);
    border-radius: 28px 28px 0 0;
    box-shadow: var(--shadow-sheet);
    padding: var(--space-6) var(--space-5) var(--space-8);
    transform: translate3d(0, 56px, 0);
  }

  .form-sheet.visible {
    transform: translate3d(0, 0, 0);
  }

  .form-head h1 {
    font-size: 26px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .camera-shell,
  .emblem-flip-wrap,
  .form-sheet,
  .emblem-caption,
  .stage-footer,
  .dot-grid-bg {
    transition: none !important;
    transform: none !important;
  }
}
</style>
