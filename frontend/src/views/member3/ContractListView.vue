<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  deleteContractApi,
  getContractDetailApi,
  searchContractsApi,
  type ContractDetailDto,
  type ContractSummaryDto
} from '@/api/member3'
import ContractFormModal from './components/ContractFormModal.vue'
import ApprovalConfigModal from './components/ApprovalConfigModal.vue'
import ContractDetailDrawer from './components/ContractDetailDrawer.vue'
import { CheckCircle, Eye, Pencil, Plus, Search, Send, ShieldAlert, Trash2 } from 'lucide-vue-next'

const rows = ref<ContractSummaryDto[]>([])
const stats = reactive({ total: 0, draftCount: 0, pendingCount: 0, approvedCount: 0, rejectedCount: 0, myPendingCount: 0 })
const loading = ref(true)

const filters = reactive({
  keyword: '',
  approvalStatus: 'ALL',
  areaName: 'ALL',
  handlerDept: 'ALL',
  onlyMyPending: false
})

const showFormModal = ref(false)
const editingContract = ref<ContractDetailDto | null>(null)
const approvalTarget = ref<ContractSummaryDto | null>(null)
const detailContractId = ref<number | null>(null)
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

function showToast(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3200)
}

const statusMap: Record<string, { text: string; cls: string }> = {
  DRAFT: { text: '草稿待提交', cls: 'badge-neutral' },
  PENDING: { text: '四级审批中', cls: 'badge-warn' },
  APPROVED: { text: '已审结生效', cls: 'badge-ok' },
  REJECTED: { text: '已驳回修订', cls: 'badge-danger' }
}

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadList() {
  loading.value = true
  try {
    const res = await searchContractsApi({
      keyword: filters.keyword || undefined,
      approvalStatus: filters.approvalStatus,
      areaName: filters.areaName,
      handlerDept: filters.handlerDept,
      onlyMyPending: filters.onlyMyPending
    })
    rows.value = res.records
    Object.assign(stats, res.stats)
  } finally {
    loading.value = false
  }
}

function quickFilter(status: string, myPending = false) {
  filters.approvalStatus = status
  filters.onlyMyPending = myPending
  loadList()
}

function openCreate() {
  editingContract.value = null
  showFormModal.value = true
}

async function openEdit(c: ContractSummaryDto) {
  editingContract.value = await getContractDetailApi(c.id)
  showFormModal.value = true
}

async function handleDelete(c: ContractSummaryDto) {
  if (!confirm(`确定删除草稿/驳回合同【${c.contractNo}】吗？关联的未核销应收计划将一并清理。`)) return
  try {
    await deleteContractApi(c.id)
    showToast(`合同 ${c.contractNo} 已删除`)
    loadList()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '删除失败', 'err')
  }
}

function onSaved(msg: string) {
  showFormModal.value = false
  showToast(msg)
  loadList()
}

function onSubmitted(msg: string) {
  approvalTarget.value = null
  showToast(msg)
  loadList()
}

function onDrawerUpdated(msg: string) {
  showToast(msg)
  loadList()
}

onMounted(loadList)
</script>

<template>
  <div class="page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- 状态快速筛选统计带 -->
    <section class="stat-strip">
      <button class="stat-tile panel" :class="{ active: filters.approvalStatus === 'ALL' && !filters.onlyMyPending }" @click="quickFilter('ALL', false)">
        <span class="s-label">全部销售合同</span>
        <strong class="s-val mono">{{ stats.total }}</strong>
      </button>
      <button class="stat-tile panel warn-tile" :class="{ active: filters.onlyMyPending }" @click="quickFilter('ALL', true)">
        <span class="s-label"><ShieldAlert :size="13" /> 待我审批</span>
        <strong class="s-val mono">{{ stats.myPendingCount }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: filters.approvalStatus === 'PENDING' && !filters.onlyMyPending }" @click="quickFilter('PENDING', false)">
        <span class="s-label">四级审批中</span>
        <strong class="s-val mono">{{ stats.pendingCount }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: filters.approvalStatus === 'APPROVED' }" @click="quickFilter('APPROVED', false)">
        <span class="s-label">已审结生效</span>
        <strong class="s-val mono ok-c">{{ stats.approvedCount }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: filters.approvalStatus === 'DRAFT' }" @click="quickFilter('DRAFT', false)">
        <span class="s-label">草稿待提交</span>
        <strong class="s-val mono">{{ stats.draftCount }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: filters.approvalStatus === 'REJECTED' }" @click="quickFilter('REJECTED', false)">
        <span class="s-label">驳回待修订</span>
        <strong class="s-val mono err-c">{{ stats.rejectedCount }}</strong>
      </button>
    </section>

    <!-- 检索与工具栏 -->
    <section class="panel main-panel">
      <div class="toolbar">
        <div class="filters">
          <div class="search-box">
            <Search :size="14" class="s-ic" />
            <input
              v-model="filters.keyword"
              class="input search-inp"
              placeholder="搜索合同号 / 项目名称 / 客户 / 经办人"
              @keyup.enter="loadList"
            />
          </div>
          <select v-model="filters.areaName" class="select" @change="loadList">
            <option value="ALL">全部片区</option>
            <option>西南片区</option>
            <option>华东片区</option>
            <option>华北片区</option>
            <option>华南片区</option>
            <option>海外片区</option>
          </select>
          <select v-model="filters.handlerDept" class="select" @change="loadList">
            <option value="ALL">全部经办部门</option>
            <option>销售处</option>
            <option>成套处</option>
            <option>外贸处</option>
          </select>
          <button class="btn" @click="loadList">查询</button>
        </div>
        <button class="btn btn-primary" @click="openCreate">
          <Plus :size="15" /> 新建销售合同
        </button>
      </div>

      <div class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th>合同号 / 商机</th>
              <th>项目名称 / 订货单位</th>
              <th>片区 / 部门</th>
              <th>合同总额 / 已回款</th>
              <th>四级审批进度</th>
              <th>执行进度</th>
              <th style="width: 240px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="loading">
              <td colspan="7" class="empty">正在加载销售合同数据...</td>
            </tr>
            <tr v-else-if="rows.length === 0">
              <td colspan="7" class="empty">未查询到符合条件的销售合同</td>
            </tr>
            <tr v-for="c in rows" :key="c.id">
              <td>
                <div class="mono bold link-no" @click="detailContractId = c.id">{{ c.contractNo }}</div>
                <div class="sub-line">
                  <span v-if="c.oppNo" class="mono">{{ c.oppNo }}</span>
                  <span v-if="c.stagnantItemCount > 0" class="badge badge-warn" style="margin-left: 4px">含降库品</span>
                </div>
              </td>
              <td>
                <div class="proj">{{ c.projectName }}</div>
                <div class="sub-line">{{ c.customerName }}</div>
              </td>
              <td>
                <div>{{ c.areaName }}</div>
                <div class="sub-line">{{ c.handlerDept }} · {{ c.handlerName }}</div>
              </td>
              <td>
                <div class="mono">{{ fmtMoney(c.totalAmount) }}</div>
                <div class="sub-line mono ok-c">已收 {{ fmtMoney(c.paidAmount) }}</div>
              </td>
              <td>
                <div class="status-cell">
                  <span class="badge" :class="statusMap[c.approvalStatus]?.cls || 'badge-neutral'">
                    {{ statusMap[c.approvalStatus]?.text || c.approvalStatus }}
                  </span>
                  <div class="mini-dots" title="L1片区 → L2部门 → L3公司领导 → L4财务总监">
                    <span
                      v-for="lv in [1, 2, 3, 4]"
                      :key="lv"
                      class="dot"
                      :class="{
                        done: c.approvalStatus === 'APPROVED' || (c.approvalStatus === 'PENDING' && c.currentLevel > lv),
                        now: c.approvalStatus === 'PENDING' && c.currentLevel === lv,
                        rej: c.approvalStatus === 'REJECTED'
                      }"
                    ></span>
                  </div>
                </div>
                <div v-if="c.approvalStatus === 'PENDING' && c.currentApprovers?.length" class="sub-line">
                  待审：{{ c.currentLevelName }}（{{ c.currentApprovers.join('、') }}）
                </div>
              </td>
              <td>
                <div class="prog-cell">
                  <div class="prog-bar">
                    <div class="prog-fill" :style="{ width: (c.execProgress?.overallPercent || 0) + '%' }"></div>
                  </div>
                  <span class="mono prog-num">{{ c.execProgress?.overallPercent || 0 }}%</span>
                </div>
              </td>
              <td>
                <div class="op-row">
                  <button class="btn btn-sm" @click="detailContractId = c.id">
                    <Eye :size="13" /> 详情/审批轨
                  </button>
                  <button
                    v-if="c.canApprove"
                    class="btn btn-sm btn-success"
                    @click="detailContractId = c.id"
                  >
                    <CheckCircle :size="13" /> 立即审批
                  </button>
                  <button
                    v-if="c.approvalStatus === 'DRAFT' || c.approvalStatus === 'REJECTED'"
                    class="btn btn-sm btn-primary"
                    @click="approvalTarget = c"
                  >
                    <Send :size="13" /> 提交审批
                  </button>
                  <button
                    v-if="c.approvalStatus === 'DRAFT' || c.approvalStatus === 'REJECTED'"
                    class="btn btn-sm"
                    title="编辑三页签"
                    @click="openEdit(c)"
                  >
                    <Pencil :size="13" />
                  </button>
                  <button
                    v-if="c.approvalStatus === 'DRAFT' || c.approvalStatus === 'REJECTED'"
                    class="btn btn-sm"
                    title="删除草稿"
                    @click="handleDelete(c)"
                  >
                    <Trash2 :size="13" />
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <Transition name="apple-modal">
      <ContractFormModal
        v-if="showFormModal"
        :edit-contract="editingContract"
        @close="showFormModal = false"
        @saved="onSaved"
      />
    </Transition>

    <Transition name="apple-modal">
      <ApprovalConfigModal
        v-if="approvalTarget"
        :contract-id="approvalTarget.id"
        :contract-no="approvalTarget.contractNo"
        :project-name="approvalTarget.projectName"
        @close="approvalTarget = null"
        @submitted="onSubmitted"
      />
    </Transition>

    <Transition name="apple-modal">
      <ContractDetailDrawer
        v-if="detailContractId !== null"
        :contract-id="detailContractId"
        @close="detailContractId = null"
        @updated="onDrawerUpdated"
      />
    </Transition>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; gap: 16px; }
.stat-strip { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 10px; }
.stat-tile { padding: 12px 14px; text-align: left; cursor: pointer; display: flex; flex-direction: column; gap: 4px; transition: all 0.15s ease; }
.stat-tile:hover { border-color: var(--accent-hydraulic); transform: translateY(-1px); }
.stat-tile.active { border-color: var(--accent-hydraulic); background: var(--accent-hydraulic-soft); }
.stat-tile.warn-tile { border-color: var(--accent-brass-border); background: var(--accent-brass-soft); }
.s-label { font-size: 12px; color: var(--ink-secondary); display: inline-flex; align-items: center; gap: 4px; }
.s-val { font-size: 20px; font-weight: 800; color: var(--ink-primary); }
.ok-c { color: var(--signal-emerald); }
.err-c { color: var(--signal-crimson); }
.main-panel { padding: 18px 20px; }
.toolbar { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.search-inp { padding-left: 30px; width: 250px; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; color: var(--accent-hydraulic); }
.link-no { cursor: pointer; }
.link-no:hover { text-decoration: underline; }
.proj { font-weight: 600; color: var(--ink-primary); }
.sub-line { font-size: 11px; color: var(--ink-muted); margin-top: 2px; }
.status-cell { display: flex; align-items: center; gap: 8px; }
.mini-dots { display: inline-flex; gap: 4px; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: #d5dde5; }
.dot.done { background: var(--signal-emerald); }
.dot.now { background: var(--accent-brass); box-shadow: 0 0 0 2px rgba(217, 130, 43, 0.25); }
.dot.rej { background: #e8b4b4; }
.prog-cell { display: flex; align-items: center; gap: 8px; min-width: 110px; }
.prog-bar { flex: 1; height: 6px; border-radius: 99px; background: #e5ebf1; overflow: hidden; }
.prog-fill { height: 100%; background: var(--accent-hydraulic); border-radius: 99px; }
.prog-num { font-size: 12px; color: var(--ink-secondary); width: 34px; text-align: right; }
.op-row { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.empty { text-align: center; padding: 28px; color: var(--ink-muted); }
@media (max-width: 1120px) {
  .stat-strip { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
</style>
