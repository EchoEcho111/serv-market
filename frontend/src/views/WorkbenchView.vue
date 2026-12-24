<script setup lang="ts">
import { computed, onActivated, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'

defineOptions({ name: 'WorkbenchView' })
import { useAuthStore } from '@/stores/auth'
import { fetchSystemOverview, type DomainCard } from '@/api/servMarket'
import { searchCompanyInfoApi, type CompanyInfoRow } from '@/api/member1'
import {
  fetchArDashboardApi,
  fetchBiFullApi,
  searchContractsApi,
  type ArPlanRow,
  type ContractSummaryDto
} from '@/api/member3'
import DotRingGauge from '@/components/dot/DotRingGauge.vue'
import DotProgressBar from '@/components/dot/DotProgressBar.vue'
import DotMatrixChart, { type DotMatrixPoint } from '@/components/dot/DotMatrixChart.vue'
import SegmentedPill, { type SegmentedOption } from '@/components/dot/SegmentedPill.vue'
import RollingNumber from '@/components/dot/RollingNumber.vue'
import DotSkeleton from '@/components/dot/DotSkeleton.vue'
import { ChevronRight } from 'lucide-vue-next'

const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const overdueArCount = ref(0)
const domains = ref<DomainCard[]>([])
const recentContracts = ref<ContractSummaryDto[]>([])
const overduePlans = ref<ArPlanRow[]>([])
const notices = ref<CompanyInfoRow[]>([])
const activeNoticeIdx = ref(0)
const noticePaused = ref(false)
let noticeTimer: number | null = null

const contractStats = ref({
  total: 0,
  draftCount: 0,
  pendingCount: 0,
  approvedCount: 0,
  rejectedCount: 0,
  myPendingCount: 0
})

const biKpis = ref({
  contractCount: 0,
  totalContractAmount: 0,
  totalPaidAmount: 0,
  totalUnpaidAmount: 0,
  overdueAmount: 0,
  overduePlanCount: 0,
  collectionRate: 0,
  approvalRate: 0,
  avgExecPercent: 0
})

const monthlyTrend = ref<{ month: string; signedAmount: number; collectedAmount: number }[]>([])

const feedTab = ref<'contracts' | 'overdue'>('contracts')
const trendMode = ref<'collected' | 'signed'>('collected')

// Magnetic sliding row hover highlight for the ledger list
const rowHoverY = ref(0)
const rowHoverH = ref(68)
const rowHoverOn = ref(false)

const rowHoverStyle = computed(() => ({
  transform: `translate3d(0, ${rowHoverY.value}px, 0)`,
  height: `${rowHoverH.value}px`,
  opacity: rowHoverOn.value ? 1 : 0
}))

function onLedgerRowEnter(e: MouseEvent) {
  const el = e.currentTarget as HTMLElement | null
  if (!el) return
  rowHoverY.value = el.offsetTop
  rowHoverH.value = el.offsetHeight
  rowHoverOn.value = true
}

function onLedgerListLeave() {
  rowHoverOn.value = false
}

watch(feedTab, () => {
  rowHoverOn.value = false
})

const feedOptions = computed<SegmentedOption[]>(() => [
  { value: 'contracts', label: '重点合同', count: recentContracts.value.length },
  { value: 'overdue', label: '逾期预警', count: overduePlans.value.length, alert: true }
])

const trendOptions: SegmentedOption[] = [
  { value: 'collected', label: '回款' },
  { value: 'signed', label: '签约' }
]

const approvalLabelMap: Record<string, { text: string; cls: string }> = {
  DRAFT: { text: '草稿', cls: 'badge-neutral' },
  PENDING: { text: '审批中', cls: 'badge-warn' },
  APPROVED: { text: '已审结', cls: 'badge-ok' },
  REJECTED: { text: '已驳回', cls: 'badge-danger' }
}

const currentNotice = computed<CompanyInfoRow | null>(() => {
  if (!notices.value.length) return null
  return notices.value[activeNoticeIdx.value % notices.value.length] || notices.value[0]
})

const greetingTitle = computed(() => {
  const name = auth.user?.realName || '管理员'
  const hour = new Date().getHours()
  if (hour < 12) return `${name}，上午好`
  if (hour < 18) return `${name}，下午好`
  return `${name}，晚上好`
})

const statusDotSlots = computed(() => {
  const total = Math.max(contractStats.value.total, 1)
  const approvedDots = Math.min(5, Math.max(1, Math.round((contractStats.value.approvedCount / total) * 5)))
  return Array.from({ length: 5 }, (_, i) => i < approvedDots)
})

const trendPoints = computed<DotMatrixPoint[]>(() => {
  const raw = monthlyTrend.value
  if (!raw.length) {
    return Array.from({ length: 12 }, (_, i) => ({
      label: `${i + 1}月`,
      value: 0,
      hint: '暂无数据',
      highlight: i === 11
    }))
  }
  return raw.map((row, idx) => {
    const valWan = (trendMode.value === 'collected' ? row.collectedAmount : row.signedAmount) / 10000
    const shortMonth = row.month.includes('-') ? `${Number(row.month.split('-')[1])}月` : row.month
    return {
      label: shortMonth,
      value: valWan,
      hint: `${row.month} · ¥${valWan.toFixed(1)} 万`,
      highlight: idx === raw.length - 1
    }
  })
})

const trendTotalWan = computed(() => {
  return trendPoints.value.reduce((sum, p) => sum + p.value, 0)
})

const trendAvgWan = computed(() => {
  const n = Math.max(trendPoints.value.length, 1)
  return trendTotalWan.value / n
})

function fmtWan(v?: number, digits = 1) {
  return `¥${((Number(v || 0)) / 10000).toFixed(digits)} 万`
}

function fmtNoticeDate(raw?: string) {
  if (!raw) return '最新'
  const m = raw.match(/(\d{4})-(\d{1,2})-(\d{1,2})/)
  if (!m) return raw.slice(0, 10)
  return `${Number(m[2])} 月 ${Number(m[3])} 日`
}

function noticeTag(infoType?: string) {
  if (!infoType) return '公告'
  if (infoType.includes('通知') || infoType.includes('公告')) return '公告'
  if (infoType === '新产品资料') return '新品资料'
  return infoType.length > 5 ? infoType.slice(0, 5) : infoType
}

function noticeExcerpt(content?: string) {
  if (!content) return '点击查看公司最新通知发文、营销制度及产品技术资料。'
  const clean = content.replace(/\s+/g, ' ').trim()
  return clean.length > 68 ? `${clean.slice(0, 68)}…` : clean
}

function selectNotice(idx: number) {
  activeNoticeIdx.value = idx
}

function startNoticeTicker() {
  if (noticeTimer !== null) window.clearInterval(noticeTimer)
  noticeTimer = window.setInterval(() => {
    if (!noticePaused.value && notices.value.length > 1) {
      activeNoticeIdx.value = (activeNoticeIdx.value + 1) % notices.value.length
    }
  }, 6000)
}

let hasLoadedOnce = false

async function loadWorkbenchData() {
  try {
    const [overview, contractsRes, arRes, biRes, noticeRes] = await Promise.all([
      fetchSystemOverview(),
      searchContractsApi({}),
      fetchArDashboardApi({ status: 'OVERDUE' }),
      fetchBiFullApi().catch(() => null),
      searchCompanyInfoApi({ status: 'PUBLISHED' }).catch(() => null)
    ])

    overdueArCount.value = overview.overdueArCount
    domains.value = overview.domains || []
    recentContracts.value = (contractsRes.records || []).slice(0, 5)
    contractStats.value = contractsRes.stats || contractStats.value
    overduePlans.value = (arRes.plans || []).slice(0, 5)

    if (biRes) {
      biKpis.value = {
        ...biKpis.value,
        ...biRes.kpis
      }
      monthlyTrend.value = biRes.monthlyTrend || []
    }

    if (noticeRes?.records?.length) {
      notices.value = [...noticeRes.records]
        .sort((a, b) => (b.publishTime || '').localeCompare(a.publishTime || ''))
        .slice(0, 4)
      if (!hasLoadedOnce) {
        activeNoticeIdx.value = 0
        startNoticeTicker()
      }
    }
    hasLoadedOnce = true
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadWorkbenchData()
})

onActivated(() => {
  if (hasLoadedOnce) {
    loadWorkbenchData()
  }
})

onBeforeUnmount(() => {
  if (noticeTimer !== null) {
    window.clearInterval(noticeTimer)
  }
})
</script>

<template>
  <div class="wb-bento">
    <!-- Band 1: Enterprise Announcement Carousel Banner (Dot-Matrix Dark-Left Accent) -->
    <section
      class="bento-card notice-banner"
      aria-label="企业公告动态"
      @mouseenter="noticePaused = true"
      @mouseleave="noticePaused = false"
    >
      <div class="nb-art" aria-hidden="true">
        <svg viewBox="0 0 180 86" class="nb-art-svg" preserveAspectRatio="xMidYMid slice">
          <defs>
            <linearGradient id="nbFade" x1="0" y1="0" x2="1" y2="0">
              <stop offset="0%" stop-color="#111521" stop-opacity="1" />
              <stop offset="68%" stop-color="#171d2d" stop-opacity="0.92" />
              <stop offset="100%" stop-color="#ffffff" stop-opacity="0" />
            </linearGradient>
            <pattern id="nbDots" width="8" height="8" patternUnits="userSpaceOnUse">
              <circle cx="2" cy="2" r="1.05" fill="#9fb8ff" fill-opacity="0.28" />
            </pattern>
          </defs>
          <rect width="180" height="86" fill="url(#nbFade)" />
          <rect width="142" height="86" fill="url(#nbDots)" />
          <circle cx="52" cy="43" r="24" fill="none" stroke="#6d9bff" stroke-opacity="0.48" stroke-width="1.5" stroke-dasharray="3 4" />
          <circle cx="52" cy="43" r="14" fill="none" stroke="#ffffff" stroke-opacity="0.24" stroke-width="1.2" />
          <circle cx="52" cy="43" r="4" fill="#6d9bff" fill-opacity="0.9" />
          <path d="M52 19 A24 24 0 0 1 76 43 L98 43" fill="none" stroke="#9fb8ff" stroke-opacity="0.45" stroke-width="1.4" stroke-dasharray="2 3" />
        </svg>
      </div>

      <button
        type="button"
        class="nb-body"
        @click="router.push('/member1/company-info')"
      >
        <Transition name="notice-fade" mode="out-in">
          <div :key="currentNotice?.id || 'default'" class="nb-copy-wrap">
            <div class="nb-top">
              <span class="nb-chip">{{ noticeTag(currentNotice?.infoType) }}</span>
              <strong class="nb-title">
                {{ currentNotice ? `# ${currentNotice.title}` : '# 重庆水泵厂营销及服务一体化数字工作台' }}
              </strong>
            </div>
            <p class="nb-excerpt">
              {{ currentNotice ? noticeExcerpt(currentNotice.content) : '实时汇聚客户档案、售前报价、合同四级审批、应收 FIFO 核销与 4S 机组运维数据。' }}
            </p>
          </div>
        </Transition>
      </button>

      <div class="nb-right">
        <span class="nb-date">{{ fmtNoticeDate(currentNotice?.publishTime) }}</span>
        <div v-if="notices.length > 1" class="nb-pager" role="tablist" aria-label="切换企业公告">
          <button
            v-for="(n, idx) in notices"
            :key="n.id"
            type="button"
            role="tab"
            :aria-selected="idx === activeNoticeIdx"
            :aria-label="`查看第 ${idx + 1} 条公告`"
            class="nb-dot"
            :class="{ active: idx === activeNoticeIdx }"
            @click="selectNotice(idx)"
          ></button>
        </div>
      </div>
    </section>

    <!-- Band 2: Executive Operations Dot-Matrix Hero Card (3-Zone Horizontal Layout) -->
    <section class="bento-card hero-card" aria-label="年度经营实绩总览">
      <!-- Left: 40-Dot Circular Collection Rate Gauge -->
      <div class="hero-gauge">
        <DotRingGauge
          :percent="biKpis.collectionRate"
          :dot-count="40"
          :size="144"
          top-label="回款达成"
          :value-number="biKpis.collectionRate"
          :decimals="1"
          unit-text="%"
          :bottom-label="`已收 ${fmtWan(biKpis.totalPaidAmount, 0)}`"
        />
      </div>

      <!-- Center: Headline + Pill CTA + Dual Dot-Matrix Progress Bars -->
      <div class="hero-main">
        <div class="hm-head">
          <div class="hm-titles">
            <span class="hm-eyebrow">{{ auth.user?.deptName || '总部管理中心' }} · 经营总览</span>
            <h2 class="hm-title">{{ greetingTitle }}</h2>
          </div>
          <div class="hm-actions">
            <button
              type="button"
              class="text-link"
              @click="router.push('/member3/bi')"
            >
              经营看板
              <ChevronRight :size="14" aria-hidden="true" />
            </button>
            <button
              type="button"
              class="pill-soft-btn"
              @click="router.push('/member3/contracts')"
            >
              合同审批
            </button>
          </div>
        </div>

        <div class="hm-bars">
          <DotProgressBar
            label="合同平均履约"
            :percent="biKpis.avgExecPercent"
            :dot-count="28"
            :value-text="`${biKpis.avgExecPercent.toFixed(0)}%`"
            :sub-text="`在执 ${biKpis.contractCount || contractStats.total} 份`"
            tone="ink"
          />
          <DotProgressBar
            label="审批完结率"
            :percent="biKpis.approvalRate"
            :dot-count="28"
            :value-text="`${biKpis.approvalRate.toFixed(0)}%`"
            :sub-text="contractStats.pendingCount > 0 ? `待审 ${contractStats.pendingCount} 份` : '全部已审结'"
            tone="ink"
          />
        </div>
      </div>

      <!-- Right: Hairline Vertical Divider + 2x2 Clean Monochrome Metric Grid -->
      <div class="hero-metrics">
        <div class="hm-stat">
          <span class="hs-lbl">已审结 / 总合同</span>
          <div class="hs-val-line">
            <span class="hs-val num"><RollingNumber :value="contractStats.approvedCount" :decimals="0" /></span>
            <span class="hs-unit">/ {{ contractStats.total || biKpis.contractCount }}</span>
            <span class="mini-dots" aria-hidden="true">
              <i v-for="(on, idx) in statusDotSlots" :key="idx" :class="{ on }"></i>
            </span>
          </div>
        </div>

        <div class="hm-stat">
          <span class="hs-lbl">签约总额</span>
          <div class="hs-val-line">
            <span class="hs-val num"><RollingNumber :value="(biKpis.totalContractAmount || 0) / 10000" :decimals="1" /></span>
            <span class="hs-unit">万元</span>
          </div>
        </div>

        <div class="hm-stat">
          <span class="hs-lbl">待收余额</span>
          <div class="hs-val-line">
            <span class="hs-val num"><RollingNumber :value="(biKpis.totalUnpaidAmount || 0) / 10000" :decimals="1" /></span>
            <span class="hs-unit">万元</span>
          </div>
        </div>

        <button
          type="button"
          class="hm-stat hm-stat-btn"
          @click="router.push('/member3/receivables')"
        >
          <span class="hs-lbl">逾期应收预警</span>
          <div class="hs-val-line">
            <span class="hs-val num" :class="overdueArCount > 0 ? 'tone-danger' : 'tone-ok'">
              <RollingNumber :value="overdueArCount" :decimals="0" />
            </span>
            <span class="hs-unit">{{ overdueArCount > 0 ? '笔待处理' : '笔 · 正常' }}</span>
          </div>
        </button>
      </div>
    </section>

    <!-- Band 3: Asymmetric 3:2 Bento Workspace -->
    <section class="bento-grid">
      <!-- Left Column (3fr): Live Actionable Business Ledger + Core Business Centers Strip -->
      <div class="bento-card ledger-card">
        <div class="card-head">
          <SegmentedPill
            v-model="feedTab"
            :options="feedOptions"
            aria-label="切换工作台业务台账"
          />
          <button
            type="button"
            class="text-link"
            @click="router.push(feedTab === 'contracts' ? '/member3/contracts' : '/member3/receivables')"
          >
            查看全部
            <ChevronRight :size="14" aria-hidden="true" />
          </button>
        </div>

        <!-- Live Contracts -->
        <div v-if="feedTab === 'contracts'" class="ledger-body">
          <DotSkeleton v-if="loading" :rows="4" :dots-per-row="20" />
          <div v-else-if="!recentContracts.length" class="empty-hint">暂无销售合同记录</div>
          <div v-else class="row-list" @mouseleave="onLedgerListLeave">
            <span class="row-hover-pill" :style="rowHoverStyle" aria-hidden="true"></span>
            <button
              v-for="c in recentContracts"
              :key="c.id"
              type="button"
              class="ledger-row"
              @mouseenter="onLedgerRowEnter"
              @click="router.push('/member3/contracts')"
            >
              <div class="lr-main">
                <div class="lr-meta">
                  <span class="mono lr-code">{{ c.contractNo }}</span>
                  <span class="badge" :class="approvalLabelMap[c.approvalStatus]?.cls || 'badge-neutral'">
                    {{ approvalLabelMap[c.approvalStatus]?.text || c.approvalStatus }}
                  </span>
                </div>
                <div class="lr-title">{{ c.projectName }}</div>
                <div class="lr-sub">{{ c.customerName }} · {{ c.areaName }}</div>
              </div>
              <div class="lr-right">
                <div class="num lr-amt">{{ fmtWan(c.totalAmount, 2) }}</div>
                <div class="lr-dot-prog">
                  <DotProgressBar
                    :percent="c.execProgress?.overallPercent ?? 0"
                    :dot-count="12"
                    :dot-size="4.5"
                    tone="cobalt"
                  />
                  <span class="num lr-pct">{{ c.execProgress?.overallPercent ?? 0 }}%</span>
                </div>
              </div>
            </button>
          </div>
        </div>

        <!-- Overdue Receivables -->
        <div v-else class="ledger-body">
          <DotSkeleton v-if="loading" :rows="3" :dots-per-row="18" />
          <div v-else-if="!overduePlans.length" class="empty-hint">当前无逾期应收款项，回款状态良好</div>
          <div v-else class="row-list" @mouseleave="onLedgerListLeave">
            <span class="row-hover-pill" :style="rowHoverStyle" aria-hidden="true"></span>
            <button
              v-for="p in overduePlans"
              :key="p.id"
              type="button"
              class="ledger-row"
              @mouseenter="onLedgerRowEnter"
              @click="router.push('/member3/receivables')"
            >
              <div class="lr-main">
                <div class="lr-meta">
                  <span class="mono lr-code">{{ p.contractNo }}</span>
                  <span class="badge badge-danger">逾期 {{ p.overdueDays }} 天</span>
                </div>
                <div class="lr-title">{{ p.customerName }}（{{ p.stageName }}）</div>
                <div class="lr-sub">计划应付 {{ p.dueDate }} · 责任人 {{ p.ownerName || '财务部' }}</div>
              </div>
              <div class="lr-right">
                <div class="num lr-amt tone-danger">{{ fmtWan(p.unpaidAmount, 2) }}</div>
                <div class="lr-sub">待核销差额</div>
              </div>
            </button>
          </div>
        </div>

        <!-- Core 4 Business Centers Dock (Integrated Dashed Footer) -->
        <div class="domains-dock" aria-label="四大业务中心直达">
          <button
            v-for="item in domains"
            :key="item.code"
            type="button"
            class="domain-chip"
            @click="router.push(item.route)"
          >
            <span class="dc-kicker">{{ item.member }}</span>
            <span class="dc-val num">{{ item.metricValue }}</span>
            <span class="dc-lbl">{{ item.metricLabel }}</span>
          </button>
        </div>
      </div>

      <!-- Right Column (2fr): Stacked Stepper Workflow Card + Dot-Matrix Trend Card -->
      <div class="bento-side">
        <!-- Right Top: Dashed Vertical Stepper Card (UcunTele-Inspired Onboarding/Action Flow) -->
        <div class="bento-card stepper-card">
          <div class="card-head">
            <h3 class="card-title">快捷业务协同</h3>
            <button
              type="button"
              class="text-link"
              @click="router.push('/member1/customers')"
            >
              客户全景
              <ChevronRight :size="14" aria-hidden="true" />
            </button>
          </div>

          <div class="stepper-list">
            <div class="step-item">
              <div class="step-rail" aria-hidden="true">
                <span class="step-num solid num">1</span>
                <span class="step-line"></span>
              </div>
              <div class="step-copy">
                <span class="step-title">合同起草与四级审批</span>
                <span class="step-desc">
                  {{ contractStats.pendingCount > 0 ? `${contractStats.pendingCount} 份合同流转审批中` : '全部合同已完成会签归档' }}
                </span>
              </div>
              <button
                type="button"
                class="step-btn"
                @click="router.push('/member3/contracts')"
              >
                去办理
              </button>
            </div>

            <div class="step-item">
              <div class="step-rail" aria-hidden="true">
                <span class="step-num num" :class="overdueArCount > 0 ? 'solid' : 'dashed'">2</span>
                <span class="step-line"></span>
              </div>
              <div class="step-copy">
                <span class="step-title">应收回款 FIFO 核销</span>
                <span class="step-desc">待核销余额 {{ fmtWan(biKpis.totalUnpaidAmount, 1) }}</span>
              </div>
              <button
                type="button"
                class="step-btn"
                @click="router.push('/member3/receivables')"
              >
                去核销
              </button>
            </div>

            <div class="step-item">
              <div class="step-rail" aria-hidden="true">
                <span class="step-num dashed num">3</span>
              </div>
              <div class="step-copy">
                <span class="step-title">4S 机组运维与远程诊断</span>
                <span class="step-desc">实时监测运行参数与预防性维保</span>
              </div>
              <button
                type="button"
                class="step-btn dashed"
                @click="router.push('/member4/iot-monitor')"
              >
                看监控
              </button>
            </div>
          </div>
        </div>

        <!-- Right Bottom: Dot-Matrix Trend Card (UcunTele-Inspired 30-Day Style Dot Grid) -->
        <div class="bento-card trend-card">
          <div class="trend-head">
            <div class="th-left">
              <span class="th-eyebrow">{{ trendMode === 'collected' ? '周期回款实绩' : '周期签约金额' }}</span>
              <div class="th-val-row">
                <strong class="th-val num"><RollingNumber :value="trendTotalWan" :decimals="1" :duration="360" /></strong>
                <span class="th-unit">万元</span>
                <span class="th-avg">均期 <RollingNumber :value="trendAvgWan" :decimals="1" :duration="360" /> 万</span>
              </div>
            </div>
            <SegmentedPill
              v-model="trendMode"
              :options="trendOptions"
              size="sm"
              aria-label="切换趋势指标"
            />
          </div>

          <DotMatrixChart
            :points="trendPoints"
            :rows="6"
            unit=" 万"
          />
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.wb-bento {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 1220px;
  margin: 0 auto;
}

/* Shared Micro Typography */
.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}

.card-title {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-primary);
}

.text-link {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  padding: 4px 6px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--accent-hydraulic);
  font-family: var(--font-sans);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  white-space: nowrap;
  transition: background-color var(--dur-fast) var(--ease-apple),
    color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.text-link:hover {
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic-hover);
}

.text-link:active {
  transform: scale(0.97);
}

.pill-soft-btn {
  height: 32px;
  padding: 0 16px;
  border: none;
  border-radius: var(--radius-pill);
  background: var(--surface-subtle);
  color: var(--ink-primary);
  font-family: var(--font-sans);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
  transition: background-color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.pill-soft-btn:hover {
  background: var(--surface-hover);
}

.pill-soft-btn:active {
  transform: scale(0.97);
}

/* Band 1: Announcement Carousel Banner */
.notice-banner {
  position: relative;
  display: flex;
  align-items: center;
  min-height: 82px;
  padding-right: 22px;
  overflow: hidden;
}

.nb-art {
  width: 158px;
  align-self: stretch;
  flex-shrink: 0;
  overflow: hidden;
  pointer-events: none;
}

.nb-art-svg {
  width: 100%;
  height: 100%;
  display: block;
}

.nb-body {
  flex: 1;
  min-width: 0;
  padding: 14px 16px 14px 4px;
  border: none;
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-family: var(--font-sans);
}

.nb-copy-wrap {
  display: flex;
  flex-direction: column;
  gap: 5px;
  min-width: 0;
}

.notice-fade-enter-active {
  transition: opacity 180ms var(--ease-apple), transform 180ms var(--ease-apple);
}

.notice-fade-leave-active {
  transition: opacity 100ms var(--ease-apple), transform 100ms var(--ease-apple);
}

.notice-fade-enter-from {
  opacity: 0;
  transform: translateY(4px);
}

.notice-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

.nb-top {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.nb-chip {
  flex-shrink: 0;
  padding: 2px 9px;
  border-radius: var(--radius-pill);
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  font-size: 11px;
  font-weight: 600;
}

.nb-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nb-body:hover .nb-title {
  color: var(--accent-hydraulic);
}

.nb-excerpt {
  margin: 0;
  font-size: 12px;
  color: var(--ink-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nb-right {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
}

.nb-date {
  font-size: 12px;
  color: var(--ink-muted);
  white-space: nowrap;
  font-variant-numeric: tabular-nums;
}

.nb-pager {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.nb-dot {
  width: 6px;
  height: 6px;
  padding: 0;
  border: none;
  border-radius: 999px;
  background: var(--dot-inactive);
  cursor: pointer;
  transition: width 220ms var(--ease-apple),
    background-color 200ms var(--ease-apple);
}

.nb-dot.active {
  width: 16px;
  background: var(--ink-primary);
}

/* Band 2: Executive Hero Card */
.hero-card {
  display: grid;
  grid-template-columns: auto minmax(0, 1.45fr) minmax(248px, 0.95fr);
  align-items: center;
  gap: 28px;
  padding: 24px 28px;
}

.hero-gauge {
  display: grid;
  place-items: center;
}

.hero-main {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-width: 0;
}

.hm-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
}

.hm-titles {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.hm-eyebrow {
  font-size: 12px;
  color: var(--ink-muted);
}

.hm-title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  line-height: 1.2;
  color: var(--ink-primary);
}

.hm-actions {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.hm-bars {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.hero-metrics {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px 20px;
  padding-left: 26px;
  border-left: 1px solid var(--border-subtle);
}

.hm-stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.hm-stat-btn {
  padding: 4px 6px;
  margin: -4px -6px;
  border: none;
  border-radius: 10px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-family: var(--font-sans);
  transition: background-color var(--dur-fast) var(--ease-apple);
}

.hm-stat-btn:hover {
  background: var(--surface-subtle);
}

.hs-lbl {
  font-size: 12px;
  color: var(--ink-muted);
}

.hs-val-line {
  display: inline-flex;
  align-items: baseline;
  gap: 4px;
  flex-wrap: wrap;
}

.hs-val {
  font-size: 20px;
  font-weight: 700;
  line-height: 1.15;
  color: var(--ink-primary);
}

.hs-val.tone-danger {
  color: var(--signal-crimson);
}

.hs-val.tone-ok {
  color: var(--signal-emerald);
}

.hs-unit {
  font-size: 12px;
  color: var(--ink-muted);
}

.mini-dots {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  margin-left: 4px;
  transform: translateY(-2px);
}

.mini-dots i {
  width: 5px;
  height: 5px;
  border-radius: 999px;
  background: var(--dot-inactive);
  display: block;
}

.mini-dots i.on {
  background: var(--ink-primary);
}

/* Band 3: Asymmetric 3:2 Bento Grid */
.bento-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.48fr) minmax(0, 1fr);
  gap: 16px;
  align-items: stretch;
}

.ledger-card {
  padding: 22px 24px;
  display: flex;
  flex-direction: column;
}

.ledger-body {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.empty-hint {
  padding: 40px 16px;
  text-align: center;
  color: var(--ink-muted);
  font-size: 13px;
}

.row-list {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.row-hover-pill {
  position: absolute;
  top: 0;
  left: -12px;
  right: -12px;
  border-radius: 14px;
  background: var(--surface-subtle);
  pointer-events: none;
  z-index: 0;
  will-change: transform, height, opacity;
  transition: transform 200ms var(--ease-apple),
    height 180ms var(--ease-apple),
    opacity 150ms var(--ease-apple);
}

.ledger-row {
  position: relative;
  z-index: 1;
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 11px 12px;
  margin: 0 -12px;
  width: calc(100% + 24px);
  border: none;
  border-radius: 14px;
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-family: var(--font-sans);
  transition: transform var(--dur-press) var(--ease-apple);
}

.ledger-row:active {
  transform: scale(0.992);
}

.lr-main {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.lr-meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.lr-code {
  font-size: 11px;
  color: var(--ink-muted);
}

.lr-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.lr-sub {
  font-size: 12px;
  color: var(--ink-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.lr-right {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
}

.lr-amt {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-primary);
}

.lr-amt.tone-danger {
  color: var(--signal-crimson);
}

.lr-dot-prog {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  width: 118px;
}

.lr-pct {
  font-size: 11px;
  color: var(--ink-muted);
  min-width: 30px;
  text-align: right;
}

/* Integrated 4-Domain Dock at Bottom of Left Card */
.domains-dock {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed var(--border-hairline);
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}

.domain-chip {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding: 10px 12px;
  border: 1px solid transparent;
  border-radius: 14px;
  background: var(--surface-canvas);
  text-align: left;
  cursor: pointer;
  font-family: var(--font-sans);
  transition: background-color var(--dur-fast) var(--ease-apple),
    border-color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.domain-chip:hover {
  background: var(--accent-hydraulic-soft);
  border-color: oklch(86% 0.05 256);
}

.domain-chip:active {
  transform: scale(0.975);
}

.dc-kicker {
  font-size: 11px;
  font-weight: 600;
  color: var(--ink-secondary);
}

.dc-val {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-primary);
  line-height: 1.2;
}

.dc-lbl {
  font-size: 11px;
  color: var(--ink-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* Right Stacked Column */
.bento-side {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

/* Stepper Workflow Card */
.stepper-card {
  padding: 22px 24px;
}

.stepper-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.step-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.step-rail {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
}

.step-num {
  width: 26px;
  height: 26px;
  border-radius: 999px;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 600;
  background: var(--surface-elevated);
}

.step-num.solid {
  border: 1.5px solid var(--ink-primary);
  color: var(--ink-primary);
}

.step-num.dashed {
  border: 1.5px dashed var(--border-strong);
  color: var(--ink-muted);
}

.step-line {
  position: absolute;
  top: 30px;
  width: 1px;
  height: 16px;
  border-left: 1.5px dashed var(--border-hairline);
}

.step-copy {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.step-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-primary);
}

.step-desc {
  font-size: 12px;
  color: var(--ink-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.step-btn {
  flex-shrink: 0;
  height: 32px;
  padding: 0 14px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border-hairline);
  background: var(--surface-elevated);
  color: var(--ink-primary);
  font-family: var(--font-sans);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
  transition: background-color var(--dur-fast) var(--ease-apple),
    border-color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.step-btn:hover {
  background: var(--surface-subtle);
  border-color: var(--border-strong);
}

.step-btn:active {
  transform: scale(0.96);
}

.step-btn.dashed {
  border-style: dashed;
  color: var(--ink-secondary);
}

/* Trend Dot-Matrix Card */
.trend-card {
  padding: 22px 24px;
  display: flex;
  flex-direction: column;
  gap: 14px;
  flex: 1;
  justify-content: space-between;
}

.trend-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.th-left {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.th-eyebrow {
  font-size: 12px;
  color: var(--ink-muted);
}

.th-val-row {
  display: inline-flex;
  align-items: baseline;
  gap: 5px;
  flex-wrap: wrap;
}

.th-val {
  font-size: 22px;
  font-weight: 700;
  line-height: 1.1;
  color: var(--ink-primary);
}

.th-unit {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-primary);
}

.th-avg {
  font-size: 12px;
  color: var(--ink-muted);
  margin-left: 4px;
}

/* Responsive Breakpoints */
@media (max-width: 1120px) {
  .hero-card {
    grid-template-columns: auto minmax(0, 1fr);
    gap: 22px;
  }

  .hero-metrics {
    grid-column: 1 / -1;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    padding-left: 0;
    padding-top: 18px;
    border-left: none;
    border-top: 1px solid var(--border-subtle);
  }

  .bento-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 720px) {
  .nb-art {
    width: 78px;
  }

  .nb-right {
    display: none;
  }

  .hero-card {
    grid-template-columns: minmax(0, 1fr);
    padding: 20px;
  }

  .hero-metrics {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .domains-dock {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .ledger-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .lr-right {
    width: 100%;
    flex-direction: row;
    align-items: center;
    justify-content: space-between;
  }
}
</style>
