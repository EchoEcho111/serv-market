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
  Cpu,
  FileSignature,
  Radio,
  Sparkles,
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
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
})

const quickActions = [
  { title: '四级合同审批与台账', desc: '发起销售合同、配置多级会签与附件归档', to: '/member3/contracts', code: '4.3.1', icon: FileSignature },
  { title: '生产执行动态追踪', desc: '更新设计/采购/生产/制造/装配五阶段进度', to: '/member3/execution', code: '4.3.2', icon: Cpu },
  { title: '应收账款 FIFO 核销', desc: '模拟并执行多期次先到先核与欠款自动联动', to: '/member3/receivables', code: '4.5', icon: Wallet },
  { title: '经营决策 BI 指挥大屏', desc: '六维实时透视业绩趋势、账龄分布与降库率', to: '/member3/bi', code: 'BI', icon: BarChart3 },
  { title: '客户档案与协同底座', desc: '查阅客户 360° 全景、片区调动与公司政策', to: '/member1', code: '4.1/7/8', icon: Building2 },
  { title: '售前报价与售后监控', desc: '进入 7 参数降库选型或远程设备状态监控', to: '/member2', code: '4.2/4.6', icon: Briefcase }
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
          <div class="hero-meta mono">
            <span class="live-chip"><i class="dot"></i> OPERATIONS ONLINE</span>
            <span>{{ todayLabel }}</span>
            <span>·</span>
            <span>{{ auth.user?.deptName || '总部管理中心' }} / {{ auth.user?.areaName || '全厂' }}</span>
          </div>
          <h2 class="hero-title">欢迎回来，{{ auth.user?.realName || '管理员' }}</h2>
          <p class="hero-sub">
            {{ systemName }} — 实时汇聚售前商机转化、合同四级会签、应收自动核销与 4S 远程设备运维状态。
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
              <span>存在 <strong class="mono">{{ overdueArCount }}</strong> 笔逾期应收待催收</span>
              <small>点击进入 FIFO 核销与逾期看板</small>
            </div>
            <ArrowRight :size="15" />
          </button>
          <div v-else class="nominal-pill">
            <CheckCircle2 :size="16" />
            <span>全厂账款与履约指标均处于受控区间</span>
          </div>
        </div>
      </div>
    </section>

    <!-- 4-Stage End-to-End Value Chain Pipeline -->
    <section class="sec-wrap">
      <div class="sec-head">
        <div>
          <h3 class="sec-title">四域协同业务链路</h3>
          <p class="sec-sub">从客户建档、售前报价降库到合同履约回款与售后 4S 监控的完整闭环</p>
        </div>
        <span class="mono hint-kbd">按 Ctrl + K 快速跳转任意模块</span>
      </div>

      <div class="pipeline">
        <article
          v-for="(item, idx) in domains"
          :key="item.member"
          class="domain-card panel"
          :class="{ highlight: item.member === '成员3' || item.status.includes('上线') }"
          @click="router.push(item.route)"
        >
          <div class="card-top">
            <span class="mono step-tag">0{{ idx + 1 }} · {{ item.member }}</span>
            <span class="badge" :class="item.status.includes('上线') || item.member === '成员3' ? 'badge-ok' : 'badge-info'">
              {{ item.status }}
            </span>
          </div>

          <div class="domain-code mono">{{ item.code }}</div>
          <h4 class="domain-title">{{ item.title }}</h4>

          <div class="metric-row">
            <span class="metric-label">{{ item.metricLabel }}</span>
            <strong class="metric-val mono">{{ item.metricValue }}</strong>
          </div>

          <div class="card-action">
            <span>进入工作区</span>
            <ArrowRight :size="14" class="arrow-ic" />
          </div>
        </article>
      </div>
    </section>

    <!-- Executive Quick Operations Matrix -->
    <section class="panel ops-panel">
      <div class="ops-head">
        <div class="ops-title-row">
          <Sparkles :size="16" class="ops-ic" />
          <h3>高频业务快捷入口</h3>
        </div>
        <div class="ops-tag mono"><Radio :size="13" /> 实时联动数据底座</div>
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
            <div class="ot-top">
              <span class="ot-name">{{ act.title }}</span>
              <span class="ot-code mono">{{ act.code }}</span>
            </div>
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
  gap: 20px;
}

.hero-deck {
  position: relative;
  overflow: hidden;
  border-radius: var(--radius-lg);
  background: radial-gradient(circle at 86% 15%, rgba(217, 119, 6, 0.22), transparent 36%),
    radial-gradient(circle at 20% 90%, rgba(15, 92, 215, 0.36), transparent 48%),
    linear-gradient(135deg, #0b1220 0%, #12233f 62%, #0e356d 100%);
  color: #f8fafc;
  padding: 26px 28px;
  box-shadow: 0 12px 32px -12px rgba(11, 18, 32, 0.35);
}

.hero-grid-bg {
  position: absolute;
  inset: 0;
  background-image: linear-gradient(rgba(148, 163, 184, 0.06) 1px, transparent 1px),
    linear-gradient(90deg, rgba(148, 163, 184, 0.06) 1px, transparent 1px);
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
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 8px;
  flex-wrap: wrap;
}

.live-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(16, 185, 129, 0.16);
  color: #6ee7b7;
  font-weight: 600;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #10b981;
}

.hero-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: #fff;
}

.hero-sub {
  margin: 0;
  font-size: 13px;
  color: #cbd5e1;
  max-width: 660px;
}

.alert-pill {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 10px;
  background: rgba(200, 30, 30, 0.22);
  border: 1px solid rgba(252, 165, 165, 0.36);
  color: #fee2e2;
  cursor: pointer;
  font-family: inherit;
  text-align: left;
  transition: background-color 0.15s ease, transform 0.15s ease;
}

.alert-pill:hover {
  background: rgba(200, 30, 30, 0.32);
  transform: translateY(-1px);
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
  border-radius: 8px;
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
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.sec-title {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-primary);
}

.sec-sub {
  margin: 2px 0 0;
  font-size: 12px;
  color: var(--ink-muted);
}

.hint-kbd {
  font-size: 11px;
  padding: 3px 9px;
  border-radius: 5px;
  background: #fff;
  border: 1px solid var(--border-hairline);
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
  transition: transform 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;
}

.domain-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 3px;
  background: var(--border-hairline);
  transition: background-color 0.18s ease;
}

.domain-card.highlight::before {
  background: linear-gradient(90deg, var(--accent-hydraulic), #38bdf8);
}

.domain-card:hover {
  transform: translateY(-3px);
  border-color: #93c5fd;
  box-shadow: var(--shadow-card-hover);
}

.domain-card:hover::before {
  background: linear-gradient(90deg, var(--accent-hydraulic), var(--accent-brass));
}

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.step-tag {
  font-size: 11px;
  color: var(--ink-muted);
  font-weight: 700;
}

.domain-code {
  font-size: 11.5px;
  color: var(--accent-hydraulic);
  font-weight: 700;
  margin-bottom: 4px;
}

.domain-title {
  margin: 0 0 14px;
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-primary);
}

.metric-row {
  margin-top: auto;
  padding: 10px 12px;
  background: var(--surface-subtle);
  border: 1px solid #eef2f6;
  border-radius: 7px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.metric-label {
  font-size: 11.5px;
  color: var(--ink-secondary);
}

.metric-val {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-primary);
}

.card-action {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-hydraulic);
}

.arrow-ic {
  transition: transform 0.16s ease;
}

.domain-card:hover .arrow-ic {
  transform: translateX(3px);
}

.ops-panel {
  padding: 18px 20px 20px;
}

.ops-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}

.ops-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ops-ic {
  color: var(--accent-brass);
}

.ops-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
}

.ops-tag {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--ink-muted);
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
  padding: 14px;
  border-radius: 8px;
  border: 1px solid var(--border-hairline);
  background: var(--surface-subtle);
  text-align: left;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.15s ease;
}

.ops-tile:hover {
  background: #fff;
  border-color: #93c5fd;
  box-shadow: var(--shadow-card);
  transform: translateY(-1px);
}

.ot-icon {
  width: 36px;
  height: 36px;
  border-radius: 8px;
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.ot-body {
  min-width: 0;
  flex: 1;
}

.ot-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-bottom: 4px;
}

.ot-name {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-primary);
}

.ot-code {
  font-size: 10.5px;
  padding: 1px 6px;
  border-radius: 4px;
  background: #e2e8f0;
  color: var(--ink-secondary);
}

.ot-desc {
  margin: 0;
  font-size: 12px;
  color: var(--ink-secondary);
  line-height: 1.45;
}

@media (max-width: 1160px) {
  .pipeline {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .ops-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .pipeline,
  .ops-grid {
    grid-template-columns: 1fr;
  }
}
</style>
