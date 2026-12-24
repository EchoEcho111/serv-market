<script setup lang="ts">
import { nextTick, onMounted, onUnmounted, reactive, ref } from 'vue'
import echarts, { type ECharts } from '@/utils/echarts'
import { fetchBiFullApi } from '@/api/member3'
import { runBiBriefApi, type BiBriefResult } from '@/api/ai'
import { renderMarkdown } from '@/utils/markdown'
import { BarChart3, Copy, RefreshCw, ShieldCheck, Sparkles, TrendingUp, X } from 'lucide-vue-next'

type BiPayload = Awaited<ReturnType<typeof fetchBiFullApi>>

const data = ref<BiPayload | null>(null)
const loading = ref(true)
const filters = reactive({ areaName: 'ALL', handlerDept: 'ALL' })
const aiBrief = ref<BiBriefResult | null>(null)
const aiBriefLoading = ref(false)
const aiCopied = ref(false)

async function generateAiBrief() {
  aiBriefLoading.value = true
  try {
    aiBrief.value = await runBiBriefApi({
      areaName: filters.areaName,
      handlerDept: filters.handlerDept
    })
  } finally {
    aiBriefLoading.value = false
  }
}

async function copyBrief() {
  if (!aiBrief.value) return
  await navigator.clipboard.writeText(aiBrief.value.briefMarkdown)
  aiCopied.value = true
  window.setTimeout(() => {
    aiCopied.value = false
  }, 1800)
}

const trendEl = ref<HTMLDivElement | null>(null)
const areaEl = ref<HTMLDivElement | null>(null)
const deptEl = ref<HTMLDivElement | null>(null)
const agingEl = ref<HTMLDivElement | null>(null)
const execEl = ref<HTMLDivElement | null>(null)

const charts: ECharts[] = []

function disposeCharts() {
  while (charts.length) {
    charts.pop()?.dispose()
  }
}

function fmtWan(v: number) {
  return (Number(v || 0) / 10000).toFixed(2)
}

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function renderCharts() {
  disposeCharts()
  if (!data.value) return

  // 1. 月度签约 vs 实际回款双趋势图
  if (trendEl.value) {
    const ch = echarts.init(trendEl.value)
    ch.setOption({
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 10 },
      grid: { left: 52, right: 20, top: 34, bottom: 28 },
      xAxis: { type: 'category', data: data.value.monthlyTrend.map((m) => m.month) },
      yAxis: { type: 'value', name: '万元' },
      series: [
        {
          name: '新签合同额',
          type: 'bar',
          barMaxWidth: 28,
          itemStyle: { color: '#0a5eb0', borderRadius: [4, 4, 0, 0] },
          data: data.value.monthlyTrend.map((m) => Number((m.signedAmount / 10000).toFixed(2)))
        },
        {
          name: '实际到款额',
          type: 'line',
          smooth: true,
          symbolSize: 7,
          lineStyle: { width: 2.5, color: '#147a53' },
          itemStyle: { color: '#147a53' },
          areaStyle: { color: 'rgba(20, 122, 83, 0.12)' },
          data: data.value.monthlyTrend.map((m) => Number((m.collectedAmount / 10000).toFixed(2)))
        }
      ]
    })
    charts.push(ch)
  }

  // 2. 各片区签约业绩与回款率组合图
  if (areaEl.value) {
    const ch = echarts.init(areaEl.value)
    ch.setOption({
      tooltip: { trigger: 'axis' },
      legend: { top: 0, right: 10 },
      grid: { left: 52, right: 48, top: 34, bottom: 28 },
      xAxis: { type: 'category', data: data.value.areaMetrics.map((a) => a.areaName) },
      yAxis: [
        { type: 'value', name: '万元' },
        { type: 'value', name: '回款率%', max: 100 }
      ],
      series: [
        {
          name: '合同额(万)',
          type: 'bar',
          barMaxWidth: 26,
          itemStyle: { color: '#192638', borderRadius: [4, 4, 0, 0] },
          data: data.value.areaMetrics.map((a) => Number((a.totalAmount / 10000).toFixed(2)))
        },
        {
          name: '已回款(万)',
          type: 'bar',
          barMaxWidth: 26,
          itemStyle: { color: '#0a5eb0', borderRadius: [4, 4, 0, 0] },
          data: data.value.areaMetrics.map((a) => Number((a.paidAmount / 10000).toFixed(2)))
        },
        {
          name: '回款率(%)',
          type: 'line',
          yAxisIndex: 1,
          lineStyle: { width: 2, color: '#d9822b' },
          itemStyle: { color: '#d9822b' },
          data: data.value.areaMetrics.map((a) => a.collectionRate)
        }
      ]
    })
    charts.push(ch)
  }

  // 3. 部门结构环形图
  if (deptEl.value) {
    const ch = echarts.init(deptEl.value)
    ch.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: ¥{c} ({d}%)' },
      legend: { bottom: 2, itemWidth: 10, itemHeight: 10, textStyle: { fontSize: 12 } },
      series: [
        {
          type: 'pie',
          radius: ['34%', '68%'],
          center: ['50%', '43%'],
          itemStyle: { borderColor: '#fff', borderWidth: 2 },
          color: ['#0a5eb0', '#147a53', '#d9822b', '#4a5a6e'],
          label: {
            show: true,
            position: 'inside',
            formatter: (p: { percent: number }) => `${Math.round(p.percent)}%`,
            color: '#fff',
            fontSize: 12,
            fontWeight: 700
          },
          labelLine: { show: false },
          data: data.value.deptShares
        }
      ]
    })
    charts.push(ch)
  }

  // 4. 应收账龄风险分布图
  if (agingEl.value) {
    const riskColor: Record<string, string> = {
      LOW: '#147a53',
      NORMAL: '#0a5eb0',
      WARN: '#d9822b',
      HIGH: '#d9532f',
      CRITICAL: '#c02a2a'
    }
    const shortBucket = (b: string) =>
      b.replace('已结清回款', '已结清').replace('未到期应收', '未到期').replace('逾期30天以上', '逾期30天+')
    const ch = echarts.init(agingEl.value)
    ch.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 50, right: 16, top: 34, bottom: 32 },
      xAxis: {
        type: 'category',
        axisLabel: { interval: 0, fontSize: 11 },
        data: data.value.agingBuckets.map((b) => shortBucket(b.bucket))
      },
      yAxis: { type: 'value', name: '万元', nameGap: 12 },
      series: [
        {
          type: 'bar',
          barMaxWidth: 30,
          label: { show: true, position: 'top', fontSize: 11, color: '#4a5a6e', formatter: (p: { value: number }) => (p.value > 0 ? p.value : '') },
          data: data.value.agingBuckets.map((b) => ({
            value: Number((b.amount / 10000).toFixed(2)),
            itemStyle: { color: riskColor[b.risk] || '#0a5eb0', borderRadius: [4, 4, 0, 0] }
          }))
        }
      ]
    })
    charts.push(ch)
  }

  // 5. 生产执行五道工序综合完成度
  if (execEl.value) {
    const ch = echarts.init(execEl.value)
    ch.setOption({
      tooltip: { trigger: 'axis', formatter: '{b}工序综合完成度：{c}%' },
      grid: { left: 54, right: 28, top: 14, bottom: 24 },
      xAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' } },
      yAxis: { type: 'category', inverse: true, data: data.value.execPipeline.map((s) => s.stage) },
      series: [
        {
          type: 'bar',
          barWidth: 18,
          showBackground: true,
          backgroundStyle: { color: '#edf2f7', borderRadius: 4 },
          itemStyle: { color: '#0a5eb0', borderRadius: 4 },
          label: { show: true, position: 'right', formatter: '{c}%' },
          data: data.value.execPipeline.map((s) => s.completionRate)
        }
      ]
    })
    charts.push(ch)
  }
}

async function loadBi() {
  loading.value = true
  try {
    data.value = await fetchBiFullApi({
      areaName: filters.areaName,
      handlerDept: filters.handlerDept
    })
    await nextTick()
    renderCharts()
  } finally {
    loading.value = false
  }
}

function handleResize() {
  charts.forEach((c) => c.resize())
}

onMounted(() => {
  loadBi()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  disposeCharts()
})
</script>

<template>
  <div class="bi-page">
    <!-- 指挥大屏筛选顶条 -->
    <section class="panel bi-header">
      <div>
        <h2>重庆水泵厂经营决策分析看板</h2>
        <p>实时聚合合同签约、四级审批、降库增效、生产履约与应收账龄数据，支持按销售片区与业务部门动态下钻。</p>
      </div>
      <div class="bi-filters">
        <select v-model="filters.areaName" class="select" @change="loadBi">
          <option value="ALL">全部片区</option>
          <option v-for="a in data?.areaOptions || []" :key="a" :value="a">{{ a }}</option>
        </select>
        <select v-model="filters.handlerDept" class="select" @change="loadBi">
          <option value="ALL">全部部门</option>
          <option v-for="d in data?.deptOptions || []" :key="d" :value="d">{{ d }}</option>
        </select>
        <button class="btn" :disabled="aiBriefLoading" @click="generateAiBrief">
          <Sparkles :size="14" /> {{ aiBriefLoading ? 'AI 分析中…' : 'AI 经营简报' }}
        </button>
        <button class="btn btn-primary" :disabled="loading" @click="loadBi">
          <RefreshCw :size="14" :class="{ spin: loading }" /> 实时刷新
        </button>
      </div>
    </section>

    <!-- AI 经营诊断简报展开区 -->
    <section v-if="aiBrief" class="panel ai-brief-panel">
      <div class="abp-head">
        <div class="abp-title">
          <Sparkles :size="15" />
          <strong>AI 经营决策复盘简报</strong>
          <span class="badge badge-info mono">{{ aiBrief.modelUsed }}</span>
          <span class="abp-time mono">{{ aiBrief.generatedAt }}</span>
        </div>
        <div class="abp-ops">
          <button type="button" class="btn btn-sm" @click="copyBrief">
            <Copy :size="12" /> {{ aiCopied ? '已复制' : '复制简报' }}
          </button>
          <button type="button" class="btn btn-sm" @click="aiBrief = null"><X :size="13" /></button>
        </div>
      </div>
      <div class="abp-body" v-html="renderMarkdown(aiBrief.briefMarkdown)"></div>
    </section>

    <!-- 8维KPI遥测带 -->
    <section v-if="data" class="kpi-8">
      <div class="panel k-card accent-blue">
        <span class="k-lbl">合同签约总额</span>
        <strong class="k-num mono">{{ fmtWan(data.kpis.totalContractAmount) }} <small>万</small></strong>
        <span class="k-foot">共 {{ data.kpis.contractCount }} 份销售合同</span>
      </div>
      <div class="panel k-card accent-green">
        <span class="k-lbl">累计实际回款</span>
        <strong class="k-num mono ok-c">{{ fmtWan(data.kpis.totalPaidAmount) }} <small>万</small></strong>
        <span class="k-foot">综合回款率 {{ data.kpis.collectionRate }}%</span>
      </div>
      <div class="panel k-card">
        <span class="k-lbl">待收应收余额</span>
        <strong class="k-num mono">{{ fmtWan(data.kpis.totalUnpaidAmount) }} <small>万</small></strong>
        <span class="k-foot">按合同阶段动态跟踪</span>
      </div>
      <div class="panel k-card accent-red">
        <span class="k-lbl">逾期风险金额</span>
        <strong class="k-num mono err-c">{{ fmtWan(data.kpis.overdueAmount) }} <small>万</small></strong>
        <span class="k-foot">逾期计划 {{ data.kpis.overduePlanCount }} 笔</span>
      </div>
      <div class="panel k-card">
        <span class="k-lbl"><ShieldCheck :size="13" /> 四级审批通过率</span>
        <strong class="k-num mono">{{ data.kpis.approvalRate }}%</strong>
        <span class="k-foot">四级动态流转合规率</span>
      </div>
      <div class="panel k-card accent-amber">
        <span class="k-lbl"><TrendingUp :size="13" /> 降库呆滞品贡献</span>
        <strong class="k-num mono warn-c">{{ fmtWan(data.kpis.stagnantContribution) }} <small>万</small></strong>
        <span class="k-foot">呆滞库存转化合同额</span>
      </div>
      <div class="panel k-card">
        <span class="k-lbl">全厂平均生产履约</span>
        <strong class="k-num mono">{{ data.kpis.avgExecPercent }}%</strong>
        <span class="k-foot">设计→装配五工序加权</span>
      </div>
      <div class="panel k-card">
        <span class="k-lbl"><BarChart3 :size="13" /> 审批状态分布</span>
        <div class="mini-dist">
          <span v-for="ad in data.approvalDist" :key="ad.code" class="md-pill">
            {{ ad.code === 'DRAFT' ? '草稿' : ad.code === 'PENDING' ? '审批中' : ad.code === 'APPROVED' ? '已审结' : '已驳回' }}
            <strong class="mono">{{ ad.count }}</strong>
          </span>
        </div>
      </div>
    </section>

    <!-- 第一排图表：月度趋势 + 片区业绩组合 -->
    <section class="chart-row-2">
      <div class="panel chart-card">
        <h3>近6个月合同签约额 vs 实绩回款趋势</h3>
        <div ref="trendEl" class="chart-box"></div>
      </div>
      <div class="panel chart-card">
        <h3>各销售片区签约业绩与综合回款率对比</h3>
        <div ref="areaEl" class="chart-box"></div>
      </div>
    </section>

    <!-- 第二排图表：部门结构 + 应收账龄风险 + 生产五工序完成度 -->
    <section class="chart-row-3">
      <div class="panel chart-card">
        <h3>按业务部门合同金额占比</h3>
        <div ref="deptEl" class="chart-box-sm"></div>
      </div>
      <div class="panel chart-card">
        <h3>应收账款账龄风险结构（万元）</h3>
        <div ref="agingEl" class="chart-box-sm"></div>
      </div>
      <div class="panel chart-card">
        <h3>生产制造五工序综合完成度</h3>
        <div ref="execEl" class="chart-box-sm"></div>
      </div>
    </section>

    <!-- 客户信用等级与回款健康度排行榜 -->
    <section v-if="data" class="panel rank-card">
      <div class="rank-head">
        <h3>重点客户签约额、信用等级与回款健康度排行榜</h3>
        <span class="badge badge-info mono">共 {{ data.customerRanking.length }} 家合作客户</span>
      </div>
      <table class="data-table">
        <thead>
          <tr>
            <th style="width: 55px">排名</th>
            <th>客户单位名称</th>
            <th>片区 / 行业</th>
            <th>信用等级</th>
            <th>合同数</th>
            <th>累计签约总额</th>
            <th>已回款金额</th>
            <th>当前未收欠款</th>
            <th style="width: 160px">回款健康度</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(c, idx) in data.customerRanking" :key="c.customerName">
            <td class="mono bold">#{{ idx + 1 }}</td>
            <td class="bold">{{ c.customerName }}</td>
            <td>{{ c.areaName }} · {{ c.industry }}</td>
            <td><span class="badge badge-ok mono">{{ c.creditLevel }}</span></td>
            <td class="mono">{{ c.contractCount }}</td>
            <td class="mono">{{ fmtMoney(c.totalAmount) }}</td>
            <td class="mono ok-c">{{ fmtMoney(c.paidAmount) }}</td>
            <td class="mono" :class="c.unpaidAmount > 0 ? 'err-c' : 'ok-c'">{{ fmtMoney(c.unpaidAmount) }}</td>
            <td>
              <div class="prog-cell">
                <div class="prog-bar"><div class="prog-fill" :style="{ width: c.collectionRate + '%' }"></div></div>
                <span class="mono">{{ c.collectionRate }}%</span>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </section>
  </div>
</template>

<style scoped>
.bi-page { display: flex; flex-direction: column; gap: 16px; }
.bi-header { padding: 18px 22px; display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.eyebrow { font-size: 11px; font-weight: 700; color: var(--accent-hydraulic); letter-spacing: 0.08em; }
.bi-header h2 { margin: 4px 0; font-size: 18px; }
.bi-header p { margin: 0; font-size: 13px; color: var(--ink-secondary); }
.bi-filters { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.ai-brief-panel { padding: 16px 20px; border-left: 3px solid var(--accent-hydraulic); }
.abp-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; flex-wrap: wrap; padding-bottom: 10px; border-bottom: 1px dashed var(--border-hairline); margin-bottom: 10px; }
.abp-title { display: inline-flex; align-items: center; gap: 8px; color: var(--ink-primary); }
.abp-time { font-size: 11px; color: var(--ink-muted); }
.abp-ops { display: flex; gap: 6px; }
.abp-body { font-size: 13px; line-height: 1.65; color: var(--ink-primary); }
.abp-body :deep(h3), .abp-body :deep(h4) { margin: 8px 0 6px; font-size: 14px; }
.abp-body :deep(p) { margin: 0 0 6px; }
.abp-body :deep(ul), .abp-body :deep(ol) { margin: 4px 0 8px; padding-left: 18px; }
.kpi-8 { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.k-card { padding: 15px 16px; display: flex; flex-direction: column; gap: 4px; }
.accent-blue { border-top: 3px solid var(--accent-hydraulic); }
.accent-green { border-top: 3px solid var(--signal-emerald); }
.accent-red { border-top: 3px solid var(--signal-crimson); }
.accent-amber { border-top: 3px solid var(--accent-brass); }
.k-lbl { font-size: 12px; color: var(--ink-muted); display: inline-flex; align-items: center; gap: 4px; }
.k-num { font-size: 22px; font-weight: 800; color: var(--ink-primary); }
.k-num small { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.k-foot { font-size: 11px; color: var(--ink-secondary); }
.ok-c { color: var(--signal-emerald); }
.err-c { color: var(--signal-crimson); }
.warn-c { color: var(--signal-amber); }
.mini-dist { display: grid; grid-template-columns: repeat(2, 1fr); gap: 4px; margin-top: 4px; }
.md-pill { font-size: 11px; padding: 3px 6px; border-radius: 4px; background: var(--surface-subtle); display: flex; justify-content: space-between; }
.chart-row-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; }
.chart-row-3 { display: grid; grid-template-columns: 1fr 1.25fr 1fr; gap: 14px; }
.chart-card { padding: 16px 18px; }
.chart-card h3 { margin: 0 0 10px; font-size: 14px; font-weight: 700; }
.chart-box { height: 290px; width: 100%; }
.chart-box-sm { height: 250px; width: 100%; }
.rank-card { padding: 18px 20px; }
.rank-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 12px; }
.rank-head h3 { margin: 0; font-size: 15px; }
.bold { font-weight: 700; }
.prog-cell { display: flex; align-items: center; gap: 8px; }
.prog-bar { flex: 1; height: 6px; border-radius: 99px; background: #e5ebf1; overflow: hidden; }
.prog-fill { height: 100%; background: var(--accent-hydraulic); border-radius: 99px; }
.spin { animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
@media (max-width: 1200px) {
  .kpi-8 { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .chart-row-2, .chart-row-3 { grid-template-columns: 1fr; }
}
</style>
