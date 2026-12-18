<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { fetchSystemOverview, type DomainCard } from '@/api/servMarket'
import {
  fetchArDashboardApi,
  searchContractsApi,
  type ArPlanRow,
  type ContractSummaryDto
} from '@/api/member3'
import {
  AlertTriangle,
  BarChart3,
  Briefcase,
  Building2,
  CheckCircle2,
  ChevronRight,
  FileSignature,
  Radio,
  Wallet
} from 'lucide-vue-next'

const router = useRouter()
const auth = useAuthStore()

const systemName = ref('重庆水泵厂营销及服务一体化管理系统')
const overdueArCount = ref(0)
const domains = ref<DomainCard[]>([])
const recentContracts = ref<ContractSummaryDto[]>([])
const overduePlans = ref<ArPlanRow[]>([])
const feedTab = ref<'contracts' | 'overdue'>('contracts')
const loading = ref(true)

const todayLabel = computed(() => {
  const d = new Date()
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日`
})

const directoryLinks = [
  { title: '客户档案与360°全景', desc: '客户主数据、联系人与历史欠款视图', to: '/member1/customers', icon: Building2 },
  { title: '售前商机与价格报价', desc: '客户来访、商机跟进与分部门报价', to: '/member2/opportunities', icon: Briefcase },
  { title: '合同管理与四级审批', desc: '合同起草、审批会签与附件归档', to: '/member3/contracts', icon: FileSignature },
  { title: '应收账款FIFO核销', desc: '回款入账与按到期日顺序自动冲销', to: '/member3/receivables', icon: Wallet },
  { title: '经营决策分析看板', desc: '签约趋势、回款账龄与降库成效', to: '/member3/bi', icon: BarChart3 },
  { title: '远程运维与专家诊断', desc: '机组实时监测、告警与4S预防性维保', to: '/member4/iot-monitor', icon: Radio }
]

const approvalLabelMap: Record<string, { text: string; cls: string }> = {
  DRAFT: { text: '草稿', cls: 'badge-neutral' },
  PENDING: { text: '审批中', cls: 'badge-warn' },
  APPROVED: { text: '已审结', cls: 'badge-ok' },
  REJECTED: { text: '已驳回', cls: 'badge-danger' }
}

function fmtWan(v?: number) {
  return `¥${((Number(v || 0)) / 10000).toFixed(2)} 万`
}

onMounted(async () => {
  try {
    const [overview, contractsRes, arRes] = await Promise.all([
      fetchSystemOverview(),
      searchContractsApi({}),
      fetchArDashboardApi({ status: 'OVERDUE' })
    ])
    systemName.value = overview.systemName
    overdueArCount.value = overview.overdueArCount
    domains.value = overview.domains
    recentContracts.value = (contractsRes.records || []).slice(0, 5)
    overduePlans.value = (arRes.plans || []).slice(0, 5)
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="workbench">
    <!-- Open Executive Header -->
    <header class="wb-header">
      <div class="wb-intro">
        <div class="wb-date">{{ todayLabel }}，{{ auth.user?.deptName || '总部管理中心' }}</div>
        <h2 class="wb-title">您好，{{ auth.user?.realName || '管理员' }}</h2>
        <p class="wb-sub">{{ systemName }}实时运行概览，聚合客户、商机、合同回款与 4S 设备运维数据。</p>
      </div>

      <div class="wb-status-slot">
        <button
          v-if="!loading && overdueArCount > 0"
          type="button"
          class="overdue-callout"
          @click="router.push('/member3/receivables')"
        >
          <AlertTriangle :size="18" class="oc-ic" aria-hidden="true" />
          <div class="oc-body">
            <div class="oc-title">待处理逾期应收 <strong class="num">{{ overdueArCount }}</strong> 笔</div>
            <div class="oc-hint">前往应收账款管理核销跟进</div>
          </div>
          <ChevronRight :size="16" class="oc-chev" aria-hidden="true" />
        </button>
        <div v-else-if="!loading" class="nominal-callout">
          <CheckCircle2 :size="16" aria-hidden="true" />
          <span>全厂账款与履约指标运行正常</span>
        </div>
        <div v-else class="status-skeleton" aria-hidden="true"></div>
      </div>
    </header>

    <!-- Primary Band: Unified 4-Column Ruled Metric Ledger -->
    <section class="sec-block" aria-labelledby="sec-domains">
      <div class="sec-head">
        <h3 id="sec-domains" class="sec-title">核心业务中心</h3>
        <span class="sec-note">按业务域直达工作面板</span>
      </div>

      <div class="ledger-strip">
        <template v-if="domains.length">
          <button
            v-for="item in domains"
            :key="item.title"
            type="button"
            class="ledger-cell"
            @click="router.push(item.route)"
          >
            <span class="lc-domain">{{ item.member }}</span>
            <span class="lc-title">{{ item.title }}</span>
            <div class="lc-metric">
              <span class="lc-val num">{{ item.metricValue }}</span>
              <span class="lc-label">{{ item.metricLabel }}</span>
            </div>
            <span class="lc-action">进入业务中心</span>
          </button>
        </template>
        <template v-else>
          <div v-for="n in 4" :key="n" class="ledger-cell skeleton-cell" aria-hidden="true">
            <div class="sk-line sm"></div>
            <div class="sk-line md"></div>
            <div class="sk-line lg"></div>
          </div>
        </template>
      </div>
    </section>

    <!-- Secondary Asymmetric Commercial Split (Live Operational Feed + Clean Ruled Directory) -->
    <section class="split-workspace">
      <!-- Left 1.45fr: Live Actionable Feed -->
      <div class="panel feed-panel">
        <div class="feed-head">
          <div class="seg-tabs" role="tablist" aria-label="工作台实时业务动态">
            <button
              type="button"
              role="tab"
              :aria-selected="feedTab === 'contracts'"
              class="seg-btn"
              :class="{ active: feedTab === 'contracts' }"
              @click="feedTab = 'contracts'"
            >
              重点销售合同
              <span class="seg-count num">{{ recentContracts.length }}</span>
            </button>
            <button
              type="button"
              role="tab"
              :aria-selected="feedTab === 'overdue'"
              class="seg-btn"
              :class="{ active: feedTab === 'overdue' }"
              @click="feedTab = 'overdue'"
            >
              逾期应收预警
              <span class="seg-count num" :class="{ alert: overduePlans.length > 0 }">{{ overduePlans.length }}</span>
            </button>
          </div>

          <button
            type="button"
            class="btn btn-sm btn-ghost"
            @click="router.push(feedTab === 'contracts' ? '/member3/contracts' : '/member3/receivables')"
          >
            查看全部
          </button>
        </div>

        <!-- Live Contracts Table -->
        <div v-if="feedTab === 'contracts'" class="feed-body">
          <div v-if="loading" class="feed-empty">正在加载最新合同数据…</div>
          <div v-else-if="!recentContracts.length" class="feed-empty">暂无销售合同记录</div>
          <div v-else class="feed-list">
            <button
              v-for="c in recentContracts"
              :key="c.id"
              type="button"
              class="feed-row"
              @click="router.push('/member3/contracts')"
            >
              <div class="fr-main">
                <div class="fr-top">
                  <span class="mono fr-code">{{ c.contractNo }}</span>
                  <span class="badge" :class="approvalLabelMap[c.approvalStatus]?.cls || 'badge-neutral'">
                    {{ approvalLabelMap[c.approvalStatus]?.text || c.approvalStatus }}
                  </span>
                </div>
                <div class="fr-title">{{ c.projectName }}</div>
                <div class="fr-sub">{{ c.customerName }} · {{ c.areaName }}</div>
              </div>
              <div class="fr-right">
                <div class="num fr-amt">{{ fmtWan(c.totalAmount) }}</div>
                <div class="fr-prog">
                  <span class="fr-bar"><i :style="{ width: (c.execProgress?.overallPercent ?? 0) + '%' }"></i></span>
                  <span class="num fr-pct">{{ c.execProgress?.overallPercent ?? 0 }}%</span>
                </div>
              </div>
            </button>
          </div>
        </div>

        <!-- Live Overdue Receivables -->
        <div v-else class="feed-body">
          <div v-if="loading" class="feed-empty">正在核验逾期账款…</div>
          <div v-else-if="!overduePlans.length" class="feed-empty">当前无逾期应收款项</div>
          <div v-else class="feed-list">
            <button
              v-for="p in overduePlans"
              :key="p.id"
              type="button"
              class="feed-row"
              @click="router.push('/member3/receivables')"
            >
              <div class="fr-main">
                <div class="fr-top">
                  <span class="mono fr-code">{{ p.contractNo }}</span>
                  <span class="badge badge-danger">逾期 {{ p.overdueDays }} 天</span>
                </div>
                <div class="fr-title">{{ p.customerName }}（{{ p.stageName }}）</div>
                <div class="fr-sub">计划应付日 {{ p.dueDate }} · 责任人 {{ p.ownerName || '财务部' }}</div>
              </div>
              <div class="fr-right">
                <div class="num fr-amt danger">{{ fmtWan(p.unpaidAmount) }}</div>
                <div class="fr-sub">待核销差额</div>
              </div>
            </button>
          </div>
        </div>
      </div>

      <!-- Right 1fr: Clean Ruled Directory List (Zero Repetitive Boxed Cards) -->
      <div class="panel dir-panel">
        <div class="dir-head">
          <h3 class="sec-title">高频业务目录</h3>
          <span class="sec-note">快速切换</span>
        </div>
        <div class="dir-list">
          <button
            v-for="item in directoryLinks"
            :key="item.to"
            type="button"
            class="dir-row"
            @click="router.push(item.to)"
          >
            <span class="dir-ic" aria-hidden="true">
              <component :is="item.icon" :size="16" />
            </span>
            <span class="dir-copy">
              <span class="dir-title">{{ item.title }}</span>
              <span class="dir-desc">{{ item.desc }}</span>
            </span>
            <ChevronRight :size="15" class="dir-chev" aria-hidden="true" />
          </button>
        </div>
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
  min-width: 0;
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

.wb-status-slot {
  min-height: 54px;
  display: flex;
  align-items: center;
}

.status-skeleton {
  width: 240px;
  height: 52px;
  border-radius: var(--radius-md);
  background: var(--surface-subtle);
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
  transition: transform var(--dur-press) var(--ease-apple),
    background-color var(--dur-fast) var(--ease-apple);
}

.overdue-callout:hover {
  transform: translateY(-1px);
}

.overdue-callout:active {
  transform: scale(0.98);
}

.oc-ic,
.oc-chev {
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

/* Unified Architectural Ledger Strip */
.ledger-strip {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  background: var(--surface-elevated);
  border: 1px solid var(--border-hairline);
  border-radius: var(--radius-md);
  overflow: hidden;
}

.ledger-cell {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  text-align: left;
  padding: var(--space-6);
  min-height: 184px;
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

.skeleton-cell {
  cursor: default;
  gap: var(--space-3);
}

.sk-line {
  border-radius: var(--radius-sm);
  background: var(--surface-subtle);
}
.sk-line.sm { width: 72px; height: 14px; }
.sk-line.md { width: 140px; height: 18px; }
.sk-line.lg { width: 96px; height: 32px; margin-top: var(--space-4); }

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
  margin-top: var(--space-5);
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

/* Secondary Asymmetric Commercial Workspace */
.split-workspace {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(0, 1fr);
  gap: var(--space-6);
  align-items: start;
}

.feed-panel,
.dir-panel {
  overflow: hidden;
}

.feed-head,
.dir-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-5);
  border-bottom: 1px solid var(--border-hairline);
}

.seg-tabs {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: 3px;
  border-radius: var(--radius-sm);
  background: var(--surface-subtle);
}

.seg-btn {
  display: inline-flex;
  align-items: center;
  gap: var(--space-2);
  height: 30px;
  padding: 0 var(--space-3);
  border: none;
  border-radius: 4px;
  background: transparent;
  color: var(--ink-secondary);
  font-family: var(--font-sans);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple);
}

.seg-btn.active {
  background: var(--surface-elevated);
  color: var(--ink-primary);
  font-weight: 600;
  box-shadow: var(--shadow-card);
}

.seg-count {
  font-size: 12px;
  color: var(--ink-muted);
}

.seg-count.alert {
  color: var(--signal-crimson);
  font-weight: 600;
}

.feed-list {
  display: flex;
  flex-direction: column;
}

.feed-row {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  padding: var(--space-4) var(--space-5);
  border: none;
  border-bottom: 1px solid var(--border-subtle);
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-family: var(--font-sans);
  transition: background-color var(--dur-fast) var(--ease-apple);
}

.feed-row:last-child {
  border-bottom: none;
}

.feed-row:hover {
  background: var(--surface-subtle);
}

.fr-main {
  min-width: 0;
  flex: 1;
}

.fr-top {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-wrap: wrap;
}

.fr-code {
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-hydraulic);
}

.fr-title {
  margin-top: var(--space-1);
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.fr-sub {
  margin-top: 2px;
  font-size: 12px;
  color: var(--ink-muted);
}

.fr-right {
  text-align: right;
  flex-shrink: 0;
}

.fr-amt {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-primary);
}

.fr-amt.danger {
  color: var(--signal-crimson);
}

.fr-prog {
  margin-top: var(--space-1);
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: var(--space-2);
}

.fr-bar {
  width: 64px;
  height: 5px;
  border-radius: var(--radius-pill);
  background: var(--surface-subtle);
  overflow: hidden;
}

.fr-bar i {
  display: block;
  height: 100%;
  background: var(--accent-hydraulic);
  border-radius: var(--radius-pill);
}

.fr-pct {
  font-size: 12px;
  color: var(--ink-secondary);
}

.feed-empty {
  padding: var(--space-8);
  text-align: center;
  color: var(--ink-muted);
  font-size: 13px;
}

/* Ruled Directory List (Zero Boxed Card Repetition) */
.dir-list {
  display: flex;
  flex-direction: column;
}

.dir-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-4) var(--space-5);
  border: none;
  border-bottom: 1px solid var(--border-subtle);
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-family: var(--font-sans);
  transition: background-color var(--dur-fast) var(--ease-apple);
}

.dir-row:last-child {
  border-bottom: none;
}

.dir-row:hover {
  background: var(--surface-subtle);
}

.dir-ic {
  width: 34px;
  height: 34px;
  border-radius: var(--radius-sm);
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  display: grid;
  place-items: center;
  flex-shrink: 0;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple);
}

.dir-row:hover .dir-ic {
  background: var(--accent-hydraulic);
  color: var(--ink-inverse);
}

.dir-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
  flex: 1;
}

.dir-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-primary);
}

.dir-desc {
  font-size: 12px;
  color: var(--ink-muted);
  margin-top: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dir-chev {
  color: var(--ink-muted);
  flex-shrink: 0;
  transition: transform var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple);
}

.dir-row:hover .dir-chev {
  color: var(--accent-hydraulic);
  transform: translateX(2px);
}

@media (max-width: 1120px) {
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
  .split-workspace {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 640px) {
  .wb-title {
    font-size: 24px;
  }
  .ledger-strip {
    grid-template-columns: minmax(0, 1fr);
  }
  .ledger-cell {
    border-right: none;
    border-bottom: 1px solid var(--border-hairline);
    min-height: auto;
    padding: var(--space-5);
  }
  .ledger-cell:last-child {
    border-bottom: none;
  }
  .feed-head {
    flex-direction: column;
    align-items: stretch;
  }
  .seg-tabs {
    width: 100%;
    display: grid;
    grid-template-columns: 1fr 1fr;
  }
  .seg-btn {
    justify-content: center;
  }
  .feed-row {
    flex-direction: column;
    align-items: flex-start;
    gap: var(--space-2);
    padding: var(--space-4);
  }
  .fr-right {
    width: 100%;
    display: flex;
    align-items: center;
    justify-content: space-between;
    text-align: left;
  }
}
</style>
