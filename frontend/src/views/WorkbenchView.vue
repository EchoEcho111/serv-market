<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchSystemOverview, type DomainCard } from '@/api/servMarket'
import {
  AlertTriangle,
  ArrowRight,
  BarChart3,
  Briefcase,
  Building2,
  CheckCircle2,
  FileSignature,
  Radio,
  Wallet
} from 'lucide-vue-next'

const router = useRouter()
const auth = useAuthStore()
const systemName = ref('重庆水泵厂营销及服务一体化管理系统')
const overdueArCount = ref(0)
const domains = ref<DomainCard[]>([])
const loading = ref(true)

const todayLabel = computed(() => {
  const d = new Date()
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`
})

const quickActions = [
  { title: '客户档案与360°全景', desc: '查看客户主数据、关键联系人、历史合同与欠款视图', to: '/member1/customers', icon: Building2 },
  { title: '售前商机与价格报价', desc: '开展客户来访登记、商机协同跟进与分部门快速报价', to: '/member2/opportunities', icon: Briefcase },
  { title: '合同管理与多级审批', desc: '起草销售合同、发起四级审批与合同附件归档', to: '/member3/contracts', icon: FileSignature },
  { title: '应收账款自动核销', desc: '录入合同回款并按到期日先后自动冲销应收账款', to: '/member3/receivables', icon: Wallet },
  { title: '经营决策分析看板', desc: '多维透视签约趋势、回款账龄、履约与降库成效', to: '/member3/bi', icon: BarChart3 },
  { title: '远程运维与专家诊断', desc: '实时监控出厂水泵工况、越限告警与 4S 预防性维保', to: '/member4/iot-monitor', icon: Radio }
]

onMounted(async () => {
  try {
    const res = await fetchSystemOverview()
    systemName.value = res.systemName
    overdueArCount.value = res.overdueArCount
    domains.value = res.domains
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="workbench">
    <!-- Executive Command Hero -->
    <section class="hero-deck">
      <div class="hero-grid-bg" aria-hidden="true"></div>
      <div class="hero-content">
        <div class="hero-left">
          <div class="hero-meta">
            <span>{{ todayLabel }}</span>
            <span>·</span>
            <span>{{ auth.user?.deptName || '总部管理中心' }} / {{ auth.user?.areaName || '全厂' }}</span>
          </div>
          <h2 class="hero-title">您好，{{ auth.user?.realName || '管理员' }}</h2>
          <p class="hero-sub">
            {{ systemName }} — 实时汇聚售前商机、合同审批、应收回款与 4S 设备运维核心动态。
          </p>
        </div>

        <div class="hero-right">
          <button
            v-if="overdueArCount > 0"
            type="button"
            class="alert-pill"
            @click="router.push('/member3/receivables')"
          >
            <AlertTriangle :size="16" />
            <div class="ap-text">
              <span>当前有 <strong class="mono">{{ overdueArCount }}</strong> 笔逾期应收待处理</span>
              <small>前往应收账款管理查看详情</small>
            </div>
            <ArrowRight :size="15" />
          </button>
          <div v-else class="nominal-pill">
            <CheckCircle2 :size="16" />
            <span>全厂账款与履约指标运行正常</span>
          </div>
        </div>
      </div>
    </section>

    <!-- Core Business Lifecycle Modules -->
    <section class="sec-wrap">
      <div class="sec-head">
        <h3 class="sec-title">业务中心总览</h3>
        <p class="sec-sub">覆盖客户建档、售前报价、合同履约回款至售后运维的全链路业务闭环</p>
      </div>

      <div class="pipeline">
        <article
          v-for="item in domains"
          :key="item.title"
          class="domain-card panel"
          @click="router.push(item.route)"
        >
          <div class="card-top">
            <span class="domain-tag">{{ item.member }}</span>
            <span class="badge badge-ok">{{ item.status }}</span>
          </div>

          <h4 class="domain-title">{{ item.title }}</h4>

          <div class="metric-row">
            <span class="metric-label">{{ item.metricLabel }}</span>
            <strong class="metric-val mono">{{ item.metricValue }}</strong>
          </div>

          <div class="card-action">
            <span>进入业务中心</span>
            <ArrowRight :size="14" class="arrow-ic" />
          </div>
        </article>
      </div>
    </section>

    <!-- Quick Operations -->
    <section class="panel ops-panel">
      <div class="ops-head">
        <h3>常用业务入口</h3>
      </div>

      <div class="ops-grid">
        <button
          v-for="act in quickActions"
          :key="act.title"
          type="button"
          class="ops-tile"
          @click="router.push(act.to)"
        >
          <div class="ot-icon">
            <component :is="act.icon" :size="17" />
          </div>
          <div class="ot-body">
            <div class="ot-name">{{ act.title }}</div>
            <p class="ot-desc">{{ act.desc }}</p>
          </div>
        </button>
      </div>
    </section>
  </div>
</template>

<style scoped>
.workbench {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.hero-deck {
  position: relative;
  overflow: hidden;
  border-radius: var(--radius-lg);
  background: radial-gradient(circle at 86% 15%, rgba(217, 119, 6, 0.2), transparent 38%),
    radial-gradient(circle at 18% 92%, rgba(0, 102, 204, 0.36), transparent 48%),
    linear-gradient(135deg, #0b1220 0%, #12233f 62%, #0d3368 100%);
  color: #f8fafc;
  padding: 28px 30px;
  box-shadow: 0 14px 36px -14px rgba(11, 18, 32, 0.34);
}

.hero-grid-bg {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(148, 163, 184, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.05) 1px, transparent 1px);
  background-size: 26px 26px;
  pointer-events: none;
}

.hero-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.hero-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: #94a3b8;
  margin-bottom: 8px;
}

.hero-title {
  margin: 0 0 6px;
  font-size: 23px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: #fff;
}

.hero-sub {
  margin: 0;
  font-size: 13px;
  color: #cbd5e1;
  max-width: 640px;
}

.alert-pill {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 12px;
  background: rgba(209, 36, 47, 0.24);
  border: 1px solid rgba(252, 165, 165, 0.36);
  color: #fee2e2;
  cursor: pointer;
  font-family: inherit;
  text-align: left;
  transition: background-color var(--dur-fast) var(--ease-apple), transform 180ms var(--ease-spring);
}

.alert-pill:hover {
  background: rgba(209, 36, 47, 0.34);
  transform: translateY(-2px);
}

.alert-pill:active {
  transform: scale(0.98);
}

.ap-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 13px;
}

.ap-text small {
  font-size: 11px;
  color: #fecaca;
}

.nominal-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border-radius: 10px;
  background: rgba(16, 185, 129, 0.16);
  border: 1px solid rgba(110, 231, 183, 0.3);
  color: #a7f3d0;
  font-size: 13px;
}

.sec-wrap {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sec-head {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.sec-title {
  margin: 0;
  font-size: 15.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
  color: var(--ink-primary);
}

.sec-sub {
  margin: 0;
  font-size: 12.5px;
  color: var(--ink-muted);
}

.pipeline {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.domain-card {
  padding: 18px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  position: relative;
  overflow: hidden;
  transition: transform 240ms var(--ease-apple),
    border-color 220ms var(--ease-apple),
    box-shadow 240ms var(--ease-apple);
}

.domain-card:hover {
  transform: translateY(-3px);
  border-color: rgba(0, 102, 204, 0.28);
  box-shadow: var(--shadow-card-hover);
}

.domain-card:active {
  transform: scale(0.985);
}

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.domain-tag {
  font-size: 11.5px;
  color: var(--ink-muted);
  font-weight: 600;
}

.domain-title {
  margin: 0 0 14px;
  font-size: 15.5px;
  font-weight: 700;
  color: var(--ink-primary);
}

.metric-row {
  margin-top: auto;
  padding: 10px 12px;
  background: var(--surface-subtle);
  border-radius: 9px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.metric-label {
  font-size: 12px;
  color: var(--ink-secondary);
}

.metric-val {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-primary);
}

.card-action {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--accent-hydraulic);
}

.arrow-ic {
  transition: transform 220ms var(--ease-spring);
}

.domain-card:hover .arrow-ic {
  transform: translateX(4px);
}

.ops-panel {
  padding: 20px;
}

.ops-head {
  margin-bottom: 14px;
}

.ops-head h3 {
  margin: 0;
  font-size: 15.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.ops-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.ops-tile {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 15px;
  border-radius: 11px;
  border: 1px solid var(--border-hairline);
  background: var(--surface-subtle);
  text-align: left;
  cursor: pointer;
  font-family: inherit;
  transition: background-color 200ms var(--ease-apple),
    border-color 200ms var(--ease-apple),
    box-shadow 220ms var(--ease-apple),
    transform 180ms var(--ease-spring);
}

.ops-tile:hover {
  background: #fff;
  border-color: rgba(0, 102, 204, 0.28);
  box-shadow: var(--shadow-card);
  transform: translateY(-2px);
}

.ops-tile:active {
  transform: scale(0.985);
}

.ot-icon {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.ot-body { min-width: 0; flex: 1; }

.ot-name {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-primary);
  margin-bottom: 4px;
}

.ot-desc {
  margin: 0;
  font-size: 12px;
  color: var(--ink-secondary);
  line-height: 1.48;
}

@media (max-width: 1160px) {
  .pipeline { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .ops-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}

@media (max-width: 720px) {
  .pipeline, .ops-grid { grid-template-columns: 1fr; }
}
</style>
