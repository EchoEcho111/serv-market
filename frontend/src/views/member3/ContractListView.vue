<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { fetchContracts, type ContractSummary } from '@/api/servMarket'

const rows = ref<ContractSummary[]>([])
const loading = ref(true)

const statusMap: Record<string, { text: string; cls: string }> = {
  DRAFT: { text: '草稿待提交', cls: 'badge-neutral' },
  PENDING: { text: '四级审批中', cls: 'badge-warn' },
  APPROVED: { text: '已审结生效', cls: 'badge-ok' },
  REJECTED: { text: '已驳回', cls: 'badge-danger' }
}

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

onMounted(async () => {
  try {
    rows.value = await fetchContracts()
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="panel wrap">
    <div class="toolbar">
      <div>
        <h2 class="sec-title">4.3 合同基本信息与执行动态（JPA主干实时数据）</h2>
        <p class="sec-sub">已对接Spring Boot+Spring Data JPA接口 <span class="mono">GET /api/member3/contracts</span>，下一步将在此完善三页签录入、四级动态审批节点配置与执行进度追踪。</p>
      </div>
      <span class="badge badge-info mono">共 {{ rows.length }} 份合同</span>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr>
            <th>合同编号</th>
            <th>项目名称 / 订货单位</th>
            <th>片区 / 部门</th>
            <th>合同总额</th>
            <th>已回款</th>
            <th>审批状态</th>
            <th>生产执行进度</th>
          </tr>
        </thead>
        <tbody>
          <tr v-if="loading">
            <td colspan="7" class="empty">正在从JPA后端加载合同数据...</td>
          </tr>
          <tr v-for="c in rows" :key="c.id">
            <td class="mono bold">{{ c.contractNo }}</td>
            <td>
              <div class="proj">{{ c.projectName }}</div>
              <div class="cust">{{ c.customerName }}</div>
            </td>
            <td>{{ c.areaName }} · {{ c.handlerDept }}</td>
            <td class="mono">{{ fmtMoney(c.totalAmount) }}</td>
            <td class="mono ok-text">{{ fmtMoney(c.paidAmount) }}</td>
            <td>
              <span class="badge" :class="statusMap[c.approvalStatus]?.cls || 'badge-neutral'">
                {{ statusMap[c.approvalStatus]?.text || c.approvalStatus }}
              </span>
            </td>
            <td>
              <div class="prog-cell">
                <div class="prog-bar">
                  <div class="prog-fill" :style="{ width: (c.execProgress?.overallPercent || 0) + '%' }"></div>
                </div>
                <span class="mono prog-num">{{ c.execProgress?.overallPercent || 0 }}%</span>
              </div>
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
.bold { font-weight: 700; color: var(--accent-hydraulic); }
.proj { font-weight: 600; color: var(--ink-primary); }
.cust { font-size: 12px; color: var(--ink-muted); }
.ok-text { color: var(--signal-emerald); font-weight: 600; }
.prog-cell { display: flex; align-items: center; gap: 8px; min-width: 120px; }
.prog-bar { flex: 1; height: 6px; border-radius: 99px; background: #e5ebf1; overflow: hidden; }
.prog-fill { height: 100%; background: var(--accent-hydraulic); border-radius: 99px; }
.prog-num { font-size: 12px; color: var(--ink-secondary); width: 34px; text-align: right; }
.empty { text-align: center; padding: 24px; color: var(--ink-muted); }
</style>
