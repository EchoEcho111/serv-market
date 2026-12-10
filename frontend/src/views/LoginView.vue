<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const username = ref('admin')
const password = ref('123456')
const loading = ref(false)
const errorMsg = ref('')

const presets = [
  { label: '管理员', user: 'admin' },
  { label: '销售内勤', user: 'sales_clerk' },
  { label: '片区负责人', user: 'area_mgr' },
  { label: '部门负责人', user: 'dept_mgr' },
  { label: '公司领导', user: 'exec_lead' },
  { label: '财务总监', user: 'cfo' }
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
    <section class="login-hero">
      <div class="hero-tag mono">CQPB · INDUSTRIAL MARKETING & SERVICE PLATFORM</div>
      <h1 class="hero-title">重庆水泵厂<br />营销及服务一体化管理系统</h1>
      <p class="hero-desc">
        面向重泵公司市场销售、合同履约、应收回款、4S售后服务与经营决策的一体化协同平台。
        后端采用Spring Boot 3.5+Spring Data JPA，前端采用Vue 3+TypeScript+ECharts。
      </p>
      <div class="hero-grid">
        <div class="hero-metric">
          <div class="mono m-code">4.1 / 4.7 / 4.8</div>
          <div class="m-name">基础主数据与日常协同</div>
        </div>
        <div class="hero-metric">
          <div class="mono m-code">4.2 / 4.4</div>
          <div class="m-name">商机跟进与降库报价</div>
        </div>
        <div class="hero-metric">
          <div class="mono m-code">4.3 / 4.5 / BI</div>
          <div class="m-name">合同审批与应收核销</div>
        </div>
        <div class="hero-metric">
          <div class="mono m-code">4.6</div>
          <div class="m-name">售后4S与远程监控</div>
        </div>
      </div>
    </section>

    <section class="login-box-wrap">
      <form class="login-card panel" @submit.prevent="onSubmit">
        <h2 class="card-title">系统账号登录</h2>
        <p class="card-sub">请输入账号密码，或点击下方角色快捷切换体验多级审批与权限隔离</p>

        <div class="field">
          <label>登录账号</label>
          <input v-model="username" type="text" placeholder="请输入账号" required />
        </div>

        <div class="field">
          <label>登录密码</label>
          <input v-model="password" type="password" placeholder="请输入密码" required />
        </div>

        <div v-if="errorMsg" class="error-box">{{ errorMsg }}</div>

        <button type="submit" class="btn btn-primary submit-btn" :disabled="loading">
          {{ loading ? '正在验证身份...' : '登录工作台' }}
        </button>

        <div class="preset-block">
          <div class="preset-title">快速填充演示角色（默认密码 <span class="mono">123456</span>）</div>
          <div class="preset-list">
            <button
              v-for="p in presets"
              :key="p.user"
              type="button"
              class="preset-chip"
              :class="{ active: username === p.user }"
              @click="fillAccount(p.user)"
            >
              {{ p.label }}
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
  grid-template-columns: 1.25fr 1fr;
}

.login-hero {
  background: linear-gradient(160deg, #0d1624 0%, #13253d 65%, #0c3b6e 100%);
  color: #edf2f7;
  padding: 64px 56px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.hero-tag {
  font-size: 11px;
  letter-spacing: 0.12em;
  color: #f3b574;
  margin-bottom: 16px;
}

.hero-title {
  font-size: 36px;
  line-height: 1.22;
  margin: 0 0 18px;
  font-weight: 800;
  color: #ffffff;
}

.hero-desc {
  max-width: 520px;
  color: #b7c7db;
  font-size: 14px;
  line-height: 1.7;
  margin: 0 0 36px;
}

.hero-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
  max-width: 520px;
}

.hero-metric {
  padding: 14px 16px;
  border-radius: 6px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.m-code {
  font-size: 11px;
  color: #7cc0ff;
  margin-bottom: 4px;
}

.m-name {
  font-size: 13px;
  font-weight: 600;
  color: #f1f6fb;
}

.login-box-wrap {
  display: grid;
  place-items: center;
  padding: 36px;
  background: var(--surface-canvas);
}

.login-card {
  width: 100%;
  max-width: 400px;
  padding: 32px;
}

.card-title {
  margin: 0 0 6px;
  font-size: 20px;
  font-weight: 700;
}

.card-sub {
  margin: 0 0 22px;
  font-size: 12px;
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

.field input {
  width: 100%;
  height: 38px;
  padding: 0 12px;
  border: 1px solid var(--border-strong);
  border-radius: var(--radius-sm);
  font-size: 14px;
  outline: none;
}

.field input:focus {
  border-color: var(--accent-hydraulic);
  box-shadow: 0 0 0 3px rgba(10, 94, 176, 0.12);
}

.error-box {
  margin-bottom: 12px;
  padding: 8px 12px;
  border-radius: 4px;
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
  font-size: 12px;
}

.submit-btn {
  width: 100%;
  height: 40px;
  font-size: 14px;
  margin-top: 4px;
}

.preset-block {
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px solid var(--border-hairline);
}

.preset-title {
  font-size: 12px;
  color: var(--ink-muted);
  margin-bottom: 10px;
}

.preset-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.preset-chip {
  padding: 5px 10px;
  font-size: 12px;
  border-radius: 4px;
  border: 1px solid var(--border-hairline);
  background: var(--surface-subtle);
  color: var(--ink-secondary);
  cursor: pointer;
}

.preset-chip.active,
.preset-chip:hover {
  border-color: var(--accent-hydraulic);
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  font-weight: 600;
}

@media (max-width: 900px) {
  .login-page {
    grid-template-columns: 1fr;
  }
  .login-hero {
    padding: 36px 24px;
  }
}
</style>
