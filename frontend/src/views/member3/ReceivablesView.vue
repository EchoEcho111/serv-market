<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import {
  ackRemindApi,
  downloadArCsvApi,
  fetchArDashboardApi,
  fetchReceiptsApi,
  fetchRemindsApi,
  previewFifoApi,
  recordReceiptApi,
  scanOverdueApi,
  searchContractsApi,
  updateArDueDateApi,
  type ArPlanRow,
  type ArReceiptRow,
  type ArRemindRow,
  type ContractComparisonRow,
  type ContractSummaryDto,
  type FifoPreviewResult
} from '@/api/member3'
import {
  AlertTriangle,
  BellRing,
  CalendarClock,
  CheckCircle2,
  Download,
  RefreshCw,
  Search,
  Sparkles,
  Wallet,
  X
} from 'lucide-vue-next'

const activeTab = ref<'plans' | 'receipt' | 'compare'>('plans')
const loading = ref(true)
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

function showToast(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3400)
}

const filters = reactive({
  dimension: 'ALL',
  dimensionValue: 'ALL',
  status: 'ALL',
  keyword: ''
})

const summary = reactive({
  planCount: 0,
  contractTotalAmount: 0,
  dueToDatePlanned: 0,
  dueToDatePaid: 0,
  actualPaidAmount: 0,
  remainingReceivable: 0,
  overdueDeviation: 0,
  overdueCount: 0,
  collectionRate: 0,
  unreadRemindCount: 0
})

const plans = ref<ArPlanRow[]>([])
const comparisons = ref<ContractComparisonRow[]>([])
const receipts = ref<ArReceiptRow[]>([])
const reminds = ref<ArRemindRow[]>([])
const allContracts = ref<ContractSummaryDto[]>([])

// 授权修改应付时间弹窗
const editingPlan = ref<ArPlanRow | null>(null)
const dueForm = reactive({ dueDate: '', ownerName: '', reason: '' })
const savingDue = ref(false)

// 4.5.2 到款录入与FIFO预览
const receiptForm = reactive({
  contractId: 0,
  receiveDate: new Date().toISOString().slice(0, 10),
  receiveAmount: 0,
  paymentMethod: '银行电汇',
  remark: ''
})
const fifoPreview = ref<FifoPreviewResult | null>(null)
const recordingReceipt = ref(false)
const scanning = ref(false)

const unpaidContracts = computed(() => allContracts.value.filter((c) => Number(c.unpaidAmount) > 0))
const selectedReceiptContract = computed(() => allContracts.value.find((c) => c.id === receiptForm.contractId) || null)

const dimensionOptions = computed(() => {
  if (filters.dimension === 'DEPT') return ['销售处', '成套处', '外贸处']
  if (filters.dimension === 'AREA') return ['西南片区', '华东片区', '华北片区', '华南片区', '海外片区']
  if (filters.dimension === 'CONTRACT') return allContracts.value.map((c) => c.contractNo)
  return []
})

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function fmtWan(v: number) {
  return (Number(v || 0) / 10000).toFixed(2) + ' 万'
}

async function loadAll() {
  loading.value = true
  try {
    const [dash, rcList, rmList, conRes] = await Promise.all([
      fetchArDashboardApi({
        dimension: filters.dimension,
        dimensionValue: filters.dimension === 'ALL' ? undefined : filters.dimensionValue,
        status: filters.status,
        keyword: filters.keyword || undefined
      }),
      fetchReceiptsApi(),
      fetchRemindsApi(),
      searchContractsApi({ approvalStatus: 'ALL' })
    ])
    Object.assign(summary, dash.summary)
    plans.value = dash.plans
    comparisons.value = dash.contractComparisons
    receipts.value = rcList
    reminds.value = rmList
    allContracts.value = conRes.records
    if (!receiptForm.contractId && unpaidContracts.value.length) {
      receiptForm.contractId = unpaidContracts.value[0].id
      receiptForm.receiveAmount = Math.min(500000, Number(unpaidContracts.value[0].unpaidAmount))
    }
  } finally {
    loading.value = false
  }
}

function onDimensionChange() {
  filters.dimensionValue = 'ALL'
  loadAll()
}

function openDueModal(p: ArPlanRow) {
  editingPlan.value = p
  dueForm.dueDate = p.dueDate
  dueForm.ownerName = p.ownerName || ''
  dueForm.reason = ''
}

async function handleSaveDueDate() {
  if (!editingPlan.value) return
  if (!dueForm.reason.trim()) {
    showToast('请填写调整应付时间的审批/沟通原因', 'err')
    return
  }
  savingDue.value = true
  try {
    await updateArDueDateApi(editingPlan.value.id, { ...dueForm })
    showToast(`应收计划 ${editingPlan.value.arNo} 应付时间已调整为 ${dueForm.dueDate}`)
    editingPlan.value = null
    loadAll()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '调整失败', 'err')
  } finally {
    savingDue.value = false
  }
}

async function refreshFifoPreview() {
  if (!receiptForm.contractId || !receiptForm.receiveAmount || receiptForm.receiveAmount <= 0) {
    fifoPreview.value = null
    return
  }
  try {
    fifoPreview.value = await previewFifoApi(receiptForm.contractId, Number(receiptForm.receiveAmount))
  } catch {
    fifoPreview.value = null
  }
}

watch([() => receiptForm.contractId, () => receiptForm.receiveAmount], () => {
  if (activeTab.value === 'receipt') refreshFifoPreview()
})

watch(activeTab, (t) => {
  if (t === 'receipt') refreshFifoPreview()
})

async function handleRecordReceipt() {
  if (!receiptForm.contractId || receiptForm.receiveAmount <= 0) {
    showToast('请选择合同并输入大于0的到款金额', 'err')
    return
  }
  recordingReceipt.value = true
  try {
    const res = await recordReceiptApi({
      contractId: receiptForm.contractId,
      receiveDate: receiptForm.receiveDate,
      receiveAmount: Number(receiptForm.receiveAmount),
      paymentMethod: receiptForm.paymentMethod,
      remark: receiptForm.remark
    })
    showToast(`核销成功！${res.receipt.allocSummary}`)
    receiptForm.remark = ''
    await loadAll()
    await refreshFifoPreview()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '到款核销失败', 'err')
  } finally {
    recordingReceipt.value = false
  }
}

async function handleScanOverdue() {
  scanning.value = true
  try {
    const res = await scanOverdueApi()
    showToast(`扫描完成：新标记逾期 ${res.markedOverdueCount} 笔，新生成催款提醒 ${res.generatedRemindCount} 条`)
    await loadAll()
  } finally {
    scanning.value = false
  }
}

async function handleAckRemind(rm: ArRemindRow) {
  await ackRemindApi(rm.id, '内勤已发送正式催款函并电话确认付款排期')
  showToast(`已确认催款提醒 ${rm.arNo}`)
  loadAll()
}

async function handleExport() {
  await downloadArCsvApi({
    dimension: filters.dimension,
    dimensionValue: filters.dimension === 'ALL' ? undefined : filters.dimensionValue,
    status: filters.status,
    keyword: filters.keyword || undefined
  })
  showToast('已导出多维应收账统计报表（Excel可直接打开）')
}

onMounted(loadAll)
</script>

<template>
  <div class="ar-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- 顶部资金实绩对比KPI带 -->
    <section class="kpi-strip">
      <div class="panel kpi">
        <span class="k-lbl">筛选范围合同总金额</span>
        <strong class="k-val mono">{{ fmtWan(summary.contractTotalAmount) }}</strong>
        <span class="k-sub">共 {{ summary.planCount }} 期应收账计划</span>
      </div>
      <div class="panel kpi">
        <span class="k-lbl">截至今日计划应收</span>
        <strong class="k-val mono">{{ fmtWan(summary.dueToDatePlanned) }}</strong>
        <span class="k-sub">按应付日期动态汇总</span>
      </div>
      <div class="panel kpi">
        <span class="k-lbl">累计实际已收金额</span>
        <strong class="k-val mono ok-c">{{ fmtWan(summary.actualPaidAmount) }}</strong>
        <span class="k-sub">综合回款率 {{ summary.collectionRate }}%</span>
      </div>
      <div class="panel kpi">
        <span class="k-lbl">当前未收应收余额</span>
        <strong class="k-val mono">{{ fmtWan(summary.remainingReceivable) }}</strong>
        <span class="k-sub">含未到期及已逾期款项</span>
      </div>
      <div class="panel kpi danger-kpi">
        <span class="k-lbl"><AlertTriangle :size="13" /> 逾期实绩偏差金额</span>
        <strong class="k-val mono err-c">{{ fmtWan(summary.overdueDeviation) }}</strong>
        <span class="k-sub">逾期 {{ summary.overdueCount }} 笔 · 待处理提醒 {{ summary.unreadRemindCount }} 条</span>
      </div>
    </section>

    <!-- 三大业务功能页签 -->
    <section class="panel main-box">
      <div class="tabs-header">
        <div class="tab-btns">
          <button class="tab-btn" :class="{ active: activeTab === 'plans' }" @click="activeTab = 'plans'">
            应收账多维查询与催款提醒
          </button>
          <button class="tab-btn" :class="{ active: activeTab === 'receipt' }" @click="activeTab = 'receipt'">
            <Wallet :size="14" /> 到款录入与FIFO自动消账
          </button>
          <button class="tab-btn" :class="{ active: activeTab === 'compare' }" @click="activeTab = 'compare'">
            按合同实绩偏差对比视图
          </button>
        </div>
        <div class="head-actions">
          <button class="btn btn-sm" :disabled="scanning" @click="handleScanOverdue">
            <RefreshCw :size="13" :class="{ spin: scanning }" /> 扫描逾期提醒
          </button>
          <button class="btn btn-sm btn-primary" @click="handleExport">
            <Download :size="13" /> 导出Excel/CSV
          </button>
        </div>
      </div>

      <!-- TAB 1: 多维查询 + 提醒板 -->
      <div v-show="activeTab === 'plans'" class="tab-body">
        <div class="filter-bar">
          <div class="dim-switch">
            <button v-for="d in [{ k: 'ALL', l: '全厂' }, { k: 'DEPT', l: '按部门' }, { k: 'AREA', l: '按片区' }, { k: 'CONTRACT', l: '按合同' }]" :key="d.k"
              class="dim-btn" :class="{ active: filters.dimension === d.k }"
              @click="filters.dimension = d.k; onDimensionChange()"
            >{{ d.l }}</button>
          </div>
          <select v-if="filters.dimension !== 'ALL'" v-model="filters.dimensionValue" class="select" @change="loadAll">
            <option value="ALL">全部{{ filters.dimension === 'DEPT' ? '部门' : filters.dimension === 'AREA' ? '片区' : '合同' }}</option>
            <option v-for="opt in dimensionOptions" :key="opt" :value="opt">{{ opt }}</option>
          </select>
          <select v-model="filters.status" class="select" @change="loadAll">
            <option value="ALL">全部状态</option>
            <option value="OVERDUE">仅看已逾期（标红）</option>
            <option value="PARTIAL">部分到款</option>
            <option value="UNPAID">待回款</option>
            <option value="PAID">已结清</option>
          </select>
          <div class="search-box">
            <Search :size="14" class="s-ic" />
            <input v-model="filters.keyword" class="input s-inp" placeholder="搜索应收号/合同/客户/责任人" @keyup.enter="loadAll" />
          </div>
          <button class="btn btn-sm" @click="loadAll">检索</button>
        </div>

        <!-- 到期与逾期自动催款提醒横幅列表 -->
        <div v-if="reminds.some((r) => !r.acknowledged)" class="remind-panel">
          <div class="rem-title"><BellRing :size="15" /> 系统自动到期/逾期催款提醒（共 {{ reminds.filter((r) => !r.acknowledged).length }} 条待跟进）</div>
          <div class="rem-list">
            <div v-for="rm in reminds.filter((r) => !r.acknowledged)" :key="rm.id" class="rem-item" :class="rm.remindType === 'OVERDUE' ? 'is-over' : 'is-soon'">
              <span class="badge" :class="rm.remindType === 'OVERDUE' ? 'badge-danger' : 'badge-warn'">
                {{ rm.remindType === 'OVERDUE' ? `逾期${rm.overdueDays}天` : '7日内到期' }}
              </span>
              <span class="rem-msg">{{ rm.remindMsg }}</span>
              <span class="rem-owner">责任人：{{ rm.receiverName }}</span>
              <button class="btn btn-sm" @click="handleAckRemind(rm)">确认已催款</button>
            </div>
          </div>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>应收账编号</th>
                <th>合同号 / 客户单位</th>
                <th>片区 / 部门</th>
                <th>付款阶段</th>
                <th>应付金额</th>
                <th>已付 / 未收偏差</th>
                <th>计划应付日</th>
                <th>状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="p in plans" :key="p.id" :class="{ 'row-overdue': p.arStatus === 'OVERDUE' }">
                <td class="mono">{{ p.arNo }}</td>
                <td>
                  <div class="mono bold">{{ p.contractNo }}</div>
                  <div class="sub">{{ p.customerName }}</div>
                </td>
                <td>{{ p.areaName }} · {{ p.handlerDept }}</td>
                <td>{{ p.stageName }}</td>
                <td class="mono">{{ fmtMoney(p.dueAmount) }}</td>
                <td>
                  <div class="mono ok-c">{{ fmtMoney(p.paidAmount) }}</div>
                  <div v-if="p.unpaidAmount > 0" class="mono sub err-c">差额 {{ fmtMoney(p.unpaidAmount) }}</div>
                </td>
                <td>
                  <div class="mono">{{ p.dueDate }}</div>
                  <div v-if="p.lastModifiedBy" class="sub" :title="p.lastModifiedReason">
                    已调期({{ p.lastModifiedBy }})
                  </div>
                </td>
                <td>
                  <span class="badge" :class="p.arStatus === 'PAID' ? 'badge-ok' : p.arStatus === 'OVERDUE' ? 'badge-danger' : p.arStatus === 'PARTIAL' ? 'badge-warn' : 'badge-neutral'">
                    {{ p.arStatus === 'PAID' ? '已结清' : p.arStatus === 'OVERDUE' ? `逾期${p.overdueDays}天` : p.arStatus === 'PARTIAL' ? '部分到款' : '待回款' }}
                  </span>
                </td>
                <td>
                  <button v-if="p.arStatus !== 'PAID'" class="btn btn-sm" @click="openDueModal(p)">
                    <CalendarClock :size="13" /> 调整应付日
                  </button>
                  <span v-else class="mono sub">{{ p.actualPayDate }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: 到款录入 + 实时FIFO消账预览模拟器 + 流水台账 -->
      <div v-show="activeTab === 'receipt'" class="tab-body">
        <div class="fifo-layout">
          <div class="panel form-card">
            <h3>录入合同到款</h3>
            <p class="sub">录入回款后，系统在事务内自动按应付款时间由早到晚依次核销对应阶段，并同步更新合同已付额与客户欠款。</p>

            <div class="f-stack">
              <div class="f-item">
                <label>选择待回款合同 *</label>
                <select v-model.number="receiptForm.contractId" class="select">
                  <option :value="0">-- 请选择存在未收余额的合同 --</option>
                  <option v-for="c in unpaidContracts" :key="c.id" :value="c.id">
                    {{ c.contractNo }} · {{ c.projectName }}（未收 {{ fmtMoney(c.unpaidAmount) }}）
                  </option>
                </select>
              </div>

              <div v-if="selectedReceiptContract" class="con-brief">
                <div><span>订货单位</span><strong>{{ selectedReceiptContract.customerName }}</strong></div>
                <div><span>合同总额</span><strong class="mono">{{ fmtMoney(selectedReceiptContract.totalAmount) }}</strong></div>
                <div><span>剩余未收金额</span><strong class="mono err-c">{{ fmtMoney(selectedReceiptContract.unpaidAmount) }}</strong></div>
              </div>

              <div class="grid-2">
                <div class="f-item">
                  <label>本次到款金额(元) *</label>
                  <input v-model.number="receiptForm.receiveAmount" type="number" step="0.01" class="input mono" />
                </div>
                <div class="f-item">
                  <label>到款时间 *</label>
                  <input v-model="receiptForm.receiveDate" type="date" class="input mono" />
                </div>
              </div>

              <div class="grid-2">
                <div class="f-item">
                  <label>结算方式</label>
                  <select v-model="receiptForm.paymentMethod" class="select">
                    <option>银行电汇</option>
                    <option>银行承兑汇票</option>
                    <option>信用证</option>
                    <option>网银转账</option>
                  </select>
                </div>
                <div class="f-item">
                  <label>凭证/备注</label>
                  <input v-model="receiptForm.remark" class="input" placeholder="如：工行水单号20261217001" />
                </div>
              </div>

              <button
                class="btn btn-primary"
                style="height: 38px; margin-top: 6px"
                :disabled="recordingReceipt || !receiptForm.contractId || (fifoPreview?.overpaid ?? false)"
                @click="handleRecordReceipt"
              >
                <CheckCircle2 :size="15" />
                <span>{{ recordingReceipt ? '正在执行FIFO事务核销...' : '确认入账并按应付款顺序自动消账' }}</span>
              </button>
            </div>
          </div>

          <!-- 实时FIFO自动消账演算模拟器 -->
          <div class="panel preview-card">
            <div class="prev-head">
              <Sparkles :size="16" class="ic-blue" />
              <h3>FIFO自动消账实时预览演算</h3>
              <span class="badge badge-info mono">按应付日期 ASC 顺次冲销</span>
            </div>

            <div v-if="!fifoPreview" class="prev-empty">请在左侧选择合同并输入到款金额，系统将实时预览各付款阶段核销结果。</div>
            <div v-else>
              <div v-if="fifoPreview.overpaid" class="err-alert">
                输入金额（{{ fmtMoney(fifoPreview.inputAmount) }}）超过合同当前未收余额（{{ fmtMoney(fifoPreview.beforeUnpaidTotal) }}），系统已拦截超额核销！
              </div>
              <div class="prev-kpi">
                <span>核销前未收：<strong class="mono">{{ fmtMoney(fifoPreview.beforeUnpaidTotal) }}</strong></span>
                <span>本次冲销：<strong class="mono ok-c">-{{ fmtMoney(Math.min(fifoPreview.inputAmount, fifoPreview.beforeUnpaidTotal)) }}</strong></span>
                <span>核销后剩余：<strong class="mono">{{ fmtMoney(fifoPreview.afterUnpaidTotal) }}</strong></span>
              </div>

              <div class="step-list">
                <div v-for="st in fifoPreview.steps" :key="st.arNo" class="fifo-step">
                  <div class="fs-top">
                    <span class="mono bold">第{{ st.stageNo }}期 · {{ st.stageName }}</span>
                    <span class="mono sub">应付日 {{ st.dueDate }}</span>
                    <span class="badge" :class="st.afterStatus === 'PAID' ? 'badge-ok' : 'badge-warn'">
                      {{ st.afterStatus === 'PAID' ? '本笔全部结清' : '本笔部分核销' }}
                    </span>
                  </div>
                  <div class="fs-nums mono">
                    原欠 {{ fmtMoney(st.beforeUnpaid) }} → 本次冲销 <strong class="ok-c">{{ fmtMoney(st.allocatedAmount) }}</strong> → 剩余 {{ fmtMoney(st.afterUnpaid) }}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 到款核销历史台账 -->
        <div class="receipt-history">
          <h4>全厂到款录入与FIFO核销流水台账（共 {{ receipts.length }} 笔）</h4>
          <table class="data-table">
            <thead>
              <tr>
                <th>收款单号</th>
                <th>合同号 / 客户</th>
                <th>到款日期</th>
                <th>到款金额</th>
                <th>结算方式</th>
                <th>FIFO自动消账明细摘要</th>
                <th>录入内勤</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="rc in receipts" :key="rc.id">
                <td class="mono">{{ rc.receiptNo }}</td>
                <td>
                  <div class="mono bold">{{ rc.contractNo }}</div>
                  <div class="sub">{{ rc.customerName }}</div>
                </td>
                <td class="mono">{{ rc.receiveDate }}</td>
                <td class="mono ok-c bold">+{{ fmtMoney(rc.receiveAmount) }}</td>
                <td><span class="badge badge-neutral">{{ rc.paymentMethod }}</span></td>
                <td>{{ rc.allocSummary }}</td>
                <td>{{ rc.operatorName }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 3: 按合同计划与实绩对比 -->
      <div v-show="activeTab === 'compare'" class="tab-body">
        <table class="data-table">
          <thead>
            <tr>
              <th>合同号 / 项目名称</th>
              <th>片区 / 部门</th>
              <th>合同总金额</th>
              <th>截至今日应收</th>
              <th>实际已收金额</th>
              <th>实绩偏差金额</th>
              <th>结清期数</th>
              <th>回款进度</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="c in comparisons" :key="c.contractId" :class="{ 'row-overdue': c.overdueCount > 0 }">
              <td>
                <div class="mono bold">{{ c.contractNo }}</div>
                <div class="sub">{{ c.contractName }} · {{ c.customerName }}</div>
              </td>
              <td>{{ c.areaName }} · {{ c.handlerDept }}</td>
              <td class="mono">{{ fmtMoney(c.contractTotalAmount) }}</td>
              <td class="mono">{{ fmtMoney(c.currentReceivableAmount) }}</td>
              <td class="mono ok-c">{{ fmtMoney(c.actualPaidAmount) }}</td>
              <td class="mono" :class="c.actualDeviationAmount > 0 ? 'err-c bold' : 'ok-c'">
                {{ fmtMoney(c.actualDeviationAmount) }}
              </td>
              <td class="mono">{{ c.settledStageCount }} / {{ c.stageCount }} 期</td>
              <td>
                <div class="prog-cell">
                  <div class="prog-bar"><div class="prog-fill" :style="{ width: c.collectionRate + '%' }"></div></div>
                  <span class="mono">{{ c.collectionRate }}%</span>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- 授权调整应付时间弹窗 -->
    <Transition name="apple-modal">
      <div v-if="editingPlan" class="modal-backdrop" @click.self="editingPlan = null">
        <div class="modal-box" style="max-width: 480px">
          <div class="modal-head">
            <h3>授权修改应收账应付时间</h3>
          <button class="btn btn-sm" @click="editingPlan = null"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="sub" style="margin-bottom: 12px">
            计划编号：<strong class="mono">{{ editingPlan.arNo }}</strong>（{{ editingPlan.stageName }} · {{ fmtMoney(editingPlan.dueAmount) }}）
          </div>
          <div class="f-stack">
            <div class="f-item">
              <label>新计划应付时间 *</label>
              <input v-model="dueForm.dueDate" type="date" class="input mono" />
            </div>
            <div class="f-item">
              <label>催款责任人</label>
              <input v-model="dueForm.ownerName" class="input" />
            </div>
            <div class="f-item">
              <label>调整原因（审计留痕）*</label>
              <textarea v-model="dueForm.reason" rows="2" class="textarea" placeholder="如：客户项目现场延期，经商务补充协议展期15天"></textarea>
            </div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="editingPlan = null">取消</button>
          <button class="btn btn-primary" :disabled="savingDue" @click="handleSaveDueDate">
            {{ savingDue ? '保存中...' : '确认修改应付时间' }}
          </button>
        </div>
      </div>
    </div>
    </Transition>
  </div>
</template>

<style scoped>
.ar-page { display: flex; flex-direction: column; gap: 16px; }
.kpi-strip { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 12px; }
.kpi { padding: 15px 16px; display: flex; flex-direction: column; gap: 4px; }
.danger-kpi { border-color: var(--signal-crimson-border); background: var(--signal-crimson-soft); }
.k-lbl { font-size: 12px; color: var(--ink-muted); display: inline-flex; align-items: center; gap: 4px; }
.k-val { font-size: 20px; font-weight: 800; color: var(--ink-primary); }
.k-sub { font-size: 11px; color: var(--ink-secondary); }
.ok-c { color: var(--signal-emerald); }
.err-c { color: var(--signal-crimson); }
.main-box { overflow: hidden; }
.tabs-header { display: flex; align-items: center; justify-content: space-between; padding: 10px 18px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); gap: 12px; flex-wrap: wrap; }
.tab-btns { display: flex; gap: 4px; }
.tab-btn { display: inline-flex; align-items: center; gap: 6px; padding: 10px 14px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.head-actions { display: flex; gap: 8px; padding-bottom: 8px; }
.tab-body { padding: 18px 20px; }
.filter-bar { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.dim-switch { display: inline-flex; border: 1px solid var(--border-strong); border-radius: 5px; overflow: hidden; }
.dim-btn { padding: 6px 12px; border: none; background: #fff; font-size: 12px; font-weight: 600; color: var(--ink-secondary); cursor: pointer; }
.dim-btn.active { background: var(--accent-hydraulic); color: #fff; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 220px; }
.remind-panel { margin-bottom: 14px; padding: 12px 14px; border-radius: 6px; background: #fff8f8; border: 1px solid #f2c6c6; }
.rem-title { display: flex; align-items: center; gap: 6px; font-size: 13px; font-weight: 700; color: var(--signal-crimson); margin-bottom: 8px; }
.rem-list { display: flex; flex-direction: column; gap: 6px; }
.rem-item { display: flex; align-items: center; gap: 10px; font-size: 12px; padding: 6px 10px; background: #fff; border-radius: 5px; border: 1px solid #f3dada; flex-wrap: wrap; }
.rem-msg { flex: 1; color: var(--ink-primary); }
.rem-owner { color: var(--ink-muted); }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.fifo-layout { display: grid; grid-template-columns: 1fr 1.15fr; gap: 16px; margin-bottom: 20px; }
.form-card, .preview-card { padding: 18px; }
.form-card h3, .preview-card h3 { margin: 0 0 6px; font-size: 15px; }
.f-stack { display: flex; flex-direction: column; gap: 12px; margin-top: 12px; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.con-brief { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; padding: 10px; border-radius: 6px; background: var(--surface-subtle); border: 1px solid var(--border-hairline); }
.con-brief > div { display: flex; flex-direction: column; gap: 2px; }
.con-brief span { font-size: 11px; color: var(--ink-muted); }
.con-brief strong { font-size: 12px; }
.prev-head { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; }
.ic-blue { color: var(--accent-hydraulic); }
.prev-empty { padding: 36px 12px; text-align: center; color: var(--ink-muted); font-size: 13px; }
.err-alert { padding: 10px 12px; border-radius: 6px; background: var(--signal-crimson-soft); color: var(--signal-crimson); font-size: 12px; font-weight: 600; margin-bottom: 12px; }
.prev-kpi { display: flex; gap: 16px; flex-wrap: wrap; padding: 10px 12px; border-radius: 6px; background: var(--surface-subtle); font-size: 12px; margin-bottom: 12px; }
.step-list { display: flex; flex-direction: column; gap: 8px; }
.fifo-step { padding: 10px 12px; border-radius: 6px; border: 1px solid var(--border-hairline); background: #fafcfe; }
.fs-top { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-bottom: 4px; }
.fs-nums { font-size: 12px; color: var(--ink-secondary); }
.receipt-history h4 { margin: 0 0 10px; font-size: 14px; }
.prog-cell { display: flex; align-items: center; gap: 8px; min-width: 110px; }
.prog-bar { flex: 1; height: 6px; border-radius: 99px; background: #e5ebf1; overflow: hidden; }
.prog-fill { height: 100%; background: var(--signal-emerald); border-radius: 99px; }
.spin { animation: spin 0.8s linear infinite; }
@keyframes spin { to { transform: rotate(360deg); } }
@media (max-width: 1180px) {
  .kpi-strip { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .fifo-layout { grid-template-columns: 1fr; }
}
</style>
