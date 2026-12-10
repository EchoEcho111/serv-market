<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchArPlans, type ArPlan } from '@/api/servMarket'

const plans = ref<ArPlan[]>([])
const loading = ref(true)

const statusBadge: Record<string, { text: string; cls: string }> = {
  PAID: { text: '已结清', cls: 'badge-ok' },
  PARTIAL: { text: '部分到款', cls: 'badge-warn' },
  UNPAID: { text: '待回款', cls: 'badge-neutral' },
  OVERDUE: { text: '已逾期催款', cls: 'badge-danger' }
}

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

onMounted(async () => {
  try {
    plans.value = await fetchArPlans()
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="panel wrap">
    <div class="toolbar">
      <div>
        <h2 class="sec-title">4.5 应收账计划与逾期预警（JPA主干实时数据）</h2>
        <p class="sec-sub">逾期未结清应收项自动标红提示；下一步将扩展到款录入FIFO自动核销、应付时间授权修改与多维统计导出。</p>
      </div>
      <span class="badge badge-danger mono">逾期 {{ plans.filter((p) => p.arStatus === 'OVERDUE').length }} 笔</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr>
            <th>应收账编号</th>
            <th>合同号 / 项目名称</th>
            <th>付款阶段</th>
            <th>应付金额</th>
            <th>已付金额</th>
            <th>计划应付时间</th>
            <th>责任人</th>
            <th>应收状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="8" class="empty">正在加载应收账计划...</td>
          </tr>
          <tr v-for="p in plans" :key="p.id" :class="{ 'row-overdue': p.arStatus === 'OVERDUE' }">
            <td class="mono">{{ p.arNo }}</td>
            <td>
              <div class="mono bold">{{ p.contractNo }}</div>
              <div class="sub">{{ p.contractName }}</div>
            </td>
            <td>{{ p.stageName }}</td>
            <td class="mono">{{ fmtMoney(p.dueAmount) }}</td>
            <td class="mono">{{ fmtMoney(p.paidAmount) }}</td>
            <td class="mono">{{ p.dueDate }}</td>
            <td>{{ p.ownerName }}</td>
            <td>
              <span class="badge" :class="statusBadge[p.arStatus]?.cls || 'badge-neutral'">
                {{ statusBadge[p.arStatus]?.text || p.arStatus }}
              </span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.wrap { padding: 20px; }
.toolbar { display: flex; align-items: flex-start; justify-content: space-between; gap: 16px; margin-bottom: 16px; }
.sec-title { margin: 0 0 4px; font-size: 16px; font-weight: 700; }
.sec-sub { margin: 0; font-size: 12px; color: var(--ink-muted); }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; color: var(--ink-primary); }
.sub { font-size: 12px; color: var(--ink-muted); }
.empty { text-align: center; padding: 24px; color: var(--ink-muted); }
</style>
