<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import { fetchBiOverview, type BiOverview } from '@/api/servMarket'

const data = ref<BiOverview | null>(null)
const areaChartEl = ref<HTMLDivElement | null>(null)
const deptChartEl = ref<HTMLDivElement | null>(null)
let areaChart: echarts.ECharts | null = null
let deptChart: echarts.ECharts | null = null

function fmtWan(v: number) {
  return (Number(v || 0) / 10000).toFixed(2) + ' 万元'
}

onMounted(async () => {
  data.value = await fetchBiOverview()
  if (areaChartEl.value && data.value) {
    areaChart = echarts.init(areaChartEl.value)
    areaChart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 56, right: 20, top: 24, bottom: 32 },
      xAxis: { type: 'category', data: Object.keys(data.value.amountByArea) },
      yAxis: { type: 'value', name: '元' },
      series: [
        {
          type: 'bar',
          barWidth: 36,
          itemStyle: { color: '#0a5eb0', borderRadius: [4, 4, 0, 0] },
          data: Object.values(data.value.amountByArea)
        }
      ]
    })
  }
  if (deptChartEl.value && data.value) {
    deptChart = echarts.init(deptChartEl.value)
    deptChart.setOption({
      tooltip: { trigger: 'item' },
      legend: { bottom: 0 },
      series: [
        {
          type: 'pie',
          radius: ['46%', '72%'],
          center: ['50%', '44%'],
          itemStyle: { borderColor: '#fff', borderWidth: 2 },
          color: ['#0a5eb0', '#147a53', '#d9822b', '#4a5a6e'],
          data: Object.entries(data.value.amountByDept).map(([name, value]) => ({ name, value }))
        }
      ]
    })
  }
})

onUnmounted(() => {
  areaChart?.dispose()
  deptChart?.dispose()
})
</script>

<template>
  <div class="bi-page">
    <div v-if="data" class="kpi-grid">
      <div class="panel kpi">
        <div class="kpi-label">合同签约总额</div>
        <div class="kpi-val mono">{{ fmtWan(data.totalContractAmount) }}</div>
        <div class="kpi-foot">在库合同 {{ data.contractCount }} 份</div>
      </div>
      <div class="panel kpi">
        <div class="kpi-label">累计实际回款</div>
        <div class="kpi-val mono ok">{{ fmtWan(data.totalPaidAmount) }}</div>
        <div class="kpi-foot">综合回款率 {{ data.collectionRate }}%</div>
      </div>
      <div class="panel kpi">
        <div class="kpi-label">待收余额</div>
        <div class="kpi-val mono">{{ fmtWan(data.totalUnpaidAmount) }}</div>
        <div class="kpi-foot">按合同付款阶段跟踪</div>
      </div>
      <div class="panel kpi">
        <div class="kpi-label">逾期风险金额</div>
        <div class="kpi-val mono danger">{{ fmtWan(data.overdueAmount) }}</div>
        <div class="kpi-foot">逾期计划 {{ data.overduePlanCount }} 笔</div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="panel chart-card">
        <h3 class="chart-title">各销售片区签约金额对比（JPA实时聚合）</h3>
        <div ref="areaChartEl" class="chart-box"></div>
      </div>
      <div class="panel chart-card">
        <h3 class="chart-title">按部门（销售处/成套处/外贸处）合同结构占比</h3>
        <div ref="deptChartEl" class="chart-box"></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.bi-page { display: flex; flex-direction: column; gap: 16px; }
.kpi-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.kpi { padding: 18px; }
.kpi-label { font-size: 12px; color: var(--ink-muted); margin-bottom: 8px; }
.kpi-val { font-size: 22px; font-weight: 800; color: var(--ink-primary); margin-bottom: 6px; }
.kpi-val.ok { color: var(--signal-emerald); }
.kpi-val.danger { color: var(--signal-crimson); }
.kpi-foot { font-size: 12px; color: var(--ink-secondary); }
.chart-grid { display: grid; grid-template-columns: 1.3fr 1fr; gap: 14px; }
.chart-card { padding: 18px 20px; }
.chart-title { margin: 0 0 12px; font-size: 14px; font-weight: 700; }
.chart-box { height: 300px; width: 100%; }
@media (max-width: 1024px) {
  .kpi-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .chart-grid { grid-template-columns: 1fr; }
}
</style>
