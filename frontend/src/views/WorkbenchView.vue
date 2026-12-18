<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchSystemOverview, type DomainCard } from '@/api/servMarket'
import {
  AlertTriangle,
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

const todayLabel = computed(() => {
  const d = new Date()
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`
})

const quickActions = [
  { title: '客户档案与360°全景', desc: '客户主数据、关键联系人、历史合同与欠款视图', to: '/member1/customers', icon: Building2 },
  { title: '售前商机与价格报价', desc: '客户来访登记、商机协同跟进与分部门报价', to: '/member2/opportunities', icon: Briefcase },
  { title: '合同管理与多级审批', desc: '销售合同起草、四级会签审批与附件归档', to: '/member3/contracts', icon: FileSignature },
  { title: '应收账款自动核销', desc: '回款入账并按应付款到期日先后自动冲销', to: '/member3/receivables', icon: Wallet },
  { title: '经营决策分析看板', desc: '签约趋势、回款账龄、履约进度与降库统计', to: '/member3/bi', icon: BarChart3 },
  { title: '远程运维与专家诊断', desc: '机组工况实时监测、越限预警与 4S 预防性维保', to: '/member4/iot-monitor', icon: Radio }
]

onMounted(async () => {
  const res = await fetchSystemOverview()
  systemName.value = res.systemName
  overdueArCount.value = res.overdueArCount
  domains.value = res.domains
})
</script>

<template>
  <div class="workbench">
    <!-- Editorial Executive Header (Open on Canvas, Zero Dark Slab) -->
    <header class="wb-header">
      <div class="wb-intro">
        <div class="wb-date">{{ todayLabel }}，{{ auth.user?.deptName || '总部管理中心' }}</div>
        <h2 class="wb-title">您好，{{ auth.user?.realName || '管理员' }}</h2>
        <p class="wb-sub">{{ systemName }}实时运行概览，涵盖客户档案、售前报价、合同回款与 4S 设备运维。</p>
      </div>

      <button
        v-if="overdueArCount > 0"
        type="button"
        class="overdue-callout"
        @click="router.push('/member3/receivables')"
      >
        <AlertTriangle :size="18" class="oc-ic" />
        <div class="oc-body">
          <div class="oc-title">待处理逾期应收 <strong class="num">{{ overdueArCount }}</strong> 笔</div>
          <div class="oc-hint">点击前往应收账款管理核销跟进</div>
        </div>
      </button>
      <div v-else class="nominal-callout">
        <CheckCircle2 :size="18" class="nc-ic" />
        <span>全厂账款与履约指标均在正常区间</span>
      </div>
    </header>

    <!-- Single-Layer Ruled Metric Ledger for the Four Business Centers -->
    <section class="sec-block" aria-labelledby="sec-domains">
      <div class="sec-head">
        <h3 id="sec-domains" class="sec-title">核心业务中心</h3>
        <span class="sec-note">点击任意业务域直接进入工作面板</span>
      </div>

      <div class="ledger-strip">
        <button
          v-for="item in domains"
          :key="item.title"
          type="button"
          class="ledger-cell"
          @click="router.push(item.route)"
        >
          <div class="lc-domain">{{ item.member }}</div>
          <div class="lc-title">{{ item.title }}</div>
          <div class="lc-metric">
            <span class="lc-val num">{{ item.metricValue }}</span>
            <span class="lc-label">{{ item.metricLabel }}</span>
          </div>
          <span class="lc-action">进入中心</span>
        </button>
      </div>
    </section>

    <!-- Flat Open Directory Grid (Zero Card-in-Card Nesting) -->
    <section class="sec-block" aria-labelledby="sec-quick">
      <div class="sec-head">
        <h3 id="sec-quick" class="sec-title">常用业务直达</h3>
        <span class="sec-note">高频跨部门协同入口</span>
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
            <component :is="act.icon" :size="18" />
          </div>
          <div class="ot-body">
            <div class="ot-title">{{ act.title }}</div>
            <div class="ot-desc">{{ act.desc }}</div>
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
  gap: var(--space-8);
}

/* Open Editorial Header */
.wb-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-6);
  flex-wrap: wrap;
  padding-bottom: var(--space-6);
  border-bottom: 1px solid var(--border-hairline);
}

.wb-intro {
  max-width: 640px;
}

.wb-date {
  font-size: 13px;
  color: var(--ink-muted);
  margin-bottom: var(--space-2);
}

.wb-title {
  margin: 0;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.15;
  color: var(--ink-primary);
  overflow-wrap: break-word;
  text-wrap: balance;
  min-width: 0;
}

.wb-sub {
  margin: var(--space-2) 0 0;
  font-size: 14px;
  color: var(--ink-secondary);
}

.overdue-callout {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  border: 1px solid var(--signal-crimson-border);
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
  cursor: pointer;
  text-align: left;
  font-family: var(--font-sans);
  transition: transform var(--dur-fast) var(--ease-apple),
    background-color var(--dur-fast) var(--ease-apple);
}

.overdue-callout:hover {
  transform: translateY(-2px);
}

.overdue-callout:active {
  transform: scale(0.98);
}

.oc-ic {
  flex-shrink: 0;
}

.oc-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--signal-crimson);
}

.oc-title strong {
  font-size: 16px;
}

.oc-hint {
  font-size: 12px;
  color: var(--ink-secondary);
  margin-top: 2px;
}

.nominal-callout {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  border-radius: var(--radius-md);
  background: var(--signal-emerald-soft);
  color: var(--signal-emerald);
  font-size: 13px;
  font-weight: 500;
}

.nc-ic {
  flex-shrink: 0;
}

/* Section Headers */
.sec-block {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.sec-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}

.sec-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-primary);
}

.sec-note {
  font-size: 13px;
  color: var(--ink-muted);
}

/* Unified Architectural Ledger Strip (Single Containment Layer) */
.ledger-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  background: var(--surface-elevated);
  border: 1px solid var(--border-hairline);
  border-radius: var(--radius-md);
  overflow: hidden;
  box-shadow: var(--shadow-card);
}

.ledger-cell {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  text-align: left;
  padding: var(--space-6);
  border: none;
  border-right: 1px solid var(--border-hairline);
  background: transparent;
  cursor: pointer;
  font-family: var(--font-sans);
  transition: background-color var(--dur-fast) var(--ease-apple);
}

.ledger-cell:last-child {
  border-right: none;
}

.ledger-cell:hover {
  background: var(--surface-subtle);
}

.ledger-cell:active {
  background: var(--surface-hover);
}

.lc-domain {
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-muted);
}

.lc-title {
  margin-top: var(--space-1);
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-primary);
}

.lc-metric {
  margin-top: var(--space-6);
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}

.lc-val {
  font-size: 32px;
  font-weight: 700;
  line-height: 1.05;
  letter-spacing: -0.03em;
  color: var(--ink-primary);
}

.lc-label {
  font-size: 12px;
  color: var(--ink-muted);
}

.lc-action {
  margin-top: var(--space-5);
  font-size: 13px;
  font-weight: 500;
  color: var(--accent-hydraulic);
  text-decoration: underline;
  text-decoration-color: transparent;
  text-underline-offset: 4px;
  transition: text-decoration-color var(--dur-fast) var(--ease-apple);
}

.ledger-cell:hover .lc-action {
  text-decoration-color: var(--accent-hydraulic);
}

/* Open Quick Operations Grid (Zero Card-in-Card) */
.ops-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--space-4);
}

.ops-tile {
  display: flex;
  align-items: flex-start;
  gap: var(--space-4);
  padding: var(--space-5);
  border-radius: var(--radius-md);
  border: 1px solid var(--border-hairline);
  background: var(--surface-elevated);
  text-align: left;
  cursor: pointer;
  font-family: var(--font-sans);
  box-shadow: var(--shadow-card);
  transition: transform var(--dur-med) var(--ease-apple),
    border-color var(--dur-fast) var(--ease-apple),
    box-shadow var(--dur-med) var(--ease-apple);
}

.ops-tile:hover {
  border-color: var(--border-strong);
  box-shadow: var(--shadow-hover);
  transform: translateY(-2px);
}

.ops-tile:active {
  transform: scale(0.985);
}

.ot-icon {
  width: 40px;
  height: 40px;
  border-radius: var(--radius-sm);
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  display: grid;
  place-items: center;
  flex-shrink: 0;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple);
}

.ops-tile:hover .ot-icon {
  background: var(--accent-hydraulic);
  color: var(--ink-inverse);
}

.ot-body {
  min-width: 0;
}

.ot-title {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-primary);
}

.ot-desc {
  font-size: 13px;
  color: var(--ink-secondary);
  margin-top: var(--space-1);
  line-height: 1.5;
}

@media (max-width: 1200px) {
  .ledger-strip {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .ledger-cell:nth-child(2) {
    border-right: none;
  }
  .ledger-cell:nth-child(1),
  .ledger-cell:nth-child(2) {
    border-bottom: 1px solid var(--border-hairline);
  }
  .ops-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 720px) {
  .ledger-strip,
  .ops-grid {
    grid-template-columns: 1fr;
  }
  .ledger-cell {
    border-right: none;
    border-bottom: 1px solid var(--border-hairline);
  }
  .ledger-cell:last-child {
    border-bottom: none;
  }
}
</style>
