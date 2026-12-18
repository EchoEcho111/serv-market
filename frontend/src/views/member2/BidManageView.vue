<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  approveBidApi,
  createBidApi,
  deleteBidApi,
  searchBidsApi,
  searchOpportunitiesApi,
  submitBidApi,
  submitBidSummaryApi,
  updateBidApi,
  uploadMember2FileApi,
  type OpportunityRow,
  type SalesBidRow
} from '@/api/member2'
import { Award, CheckCircle2, Download, FileCheck2, Pencil, Plus, Search, Send, Trash2, Upload, X } from 'lucide-vue-next'

const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)
function showToast(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3600)
}

const bids = ref<SalesBidRow[]>([])
const opportunities = ref<OpportunityRow[]>([])
const stats = reactive({ total: 0, draftCount: 0, pendingCount: 0, approvedCount: 0, wonCount: 0, canApprove: false })
const filters = reactive({ keyword: '', approvalStatus: 'ALL', bidResult: 'ALL' })

// 新建/编辑投标弹窗
const showForm = ref(false)
const editingId = ref<number | null>(null)
const bidForm = reactive({
  bidName: '',
  bidType: '公开招标',
  oppId: null as number | null,
  oppNo: '',
  customerId: null as number | null,
  customerName: '',
  projectName: '',
  bidTime: new Date().toISOString().slice(0, 10),
  bidPrice: 1200000,
  techPlanFileName: '',
  techPlanStoredName: '',
  quoteFileName: '',
  quoteStoredName: ''
})

// 领导审批弹窗
const approveTarget = ref<SalesBidRow | null>(null)
const approveOpinion = ref('')

// 投标总结弹窗 (图4.2.6-3)
const summaryTarget = ref<SalesBidRow | null>(null)
const summaryForm = reactive({
  bidResult: 'WON' as 'WON' | 'LOST' | 'FAILED' | 'INVALID',
  summaryText: '',
  summaryFileName: '',
  summaryStoredName: ''
})

const linkEffectHint = computed(() => {
  switch (summaryForm.bidResult) {
    case 'WON':
      return '联动效果：关联销售机会将置为【已中标(WON)】，录入正式合同后自动关闭。'
    case 'LOST':
      return '联动效果：未中标——系统将自动把关联销售机会状态修改为【已关闭(CLOSED)】！'
    case 'INVALID':
      return '联动效果：废标——系统将自动把关联销售机会状态修改为【已关闭(CLOSED)】！'
    case 'FAILED':
      return '联动效果：流标——系统将保留关联销售机会（保持跟进态 TRACKING），便于后续二次投标。'
  }
})

const approvalMap: Record<string, { text: string; cls: string }> = {
  DRAFT: { text: '草稿待提交', cls: 'badge-neutral' },
  PENDING: { text: '待领导审批', cls: 'badge-warn' },
  APPROVED: { text: '已批准可投标', cls: 'badge-ok' },
  REJECTED: { text: '已退回修改', cls: 'badge-danger' }
}

const resultMap: Record<string, { text: string; cls: string }> = {
  NONE: { text: '待开标总结', cls: 'badge-neutral' },
  WON: { text: '已中标', cls: 'badge-ok' },
  LOST: { text: '未中标', cls: 'badge-danger' },
  FAILED: { text: '流标(保留机会)', cls: 'badge-warn' },
  INVALID: { text: '废标(关闭机会)', cls: 'badge-danger' }
}

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadBids() {
  const res = await searchBidsApi({
    keyword: filters.keyword || undefined,
    approvalStatus: filters.approvalStatus,
    bidResult: filters.bidResult
  })
  bids.value = res.records
  Object.assign(stats, res.stats)
}

function openCreate() {
  editingId.value = null
  Object.assign(bidForm, {
    bidName: '',
    bidType: '公开招标',
    oppId: null,
    oppNo: '',
    customerId: null,
    customerName: '',
    projectName: '',
    bidTime: new Date().toISOString().slice(0, 10),
    bidPrice: 1200000,
    techPlanFileName: '',
    techPlanStoredName: '',
    quoteFileName: '',
    quoteStoredName: ''
  })
  showForm.value = true
}

function openEdit(b: SalesBidRow) {
  editingId.value = b.id
  Object.assign(bidForm, {
    bidName: b.bidName,
    bidType: b.bidType,
    oppId: b.oppId ?? null,
    oppNo: b.oppNo || '',
    customerId: b.customerId ?? null,
    customerName: b.customerName,
    projectName: b.projectName,
    bidTime: b.bidTime || new Date().toISOString().slice(0, 10),
    bidPrice: Number(b.bidPrice),
    techPlanFileName: b.techPlanFileName || '',
    techPlanStoredName: b.techPlanStoredName || '',
    quoteFileName: b.quoteFileName || '',
    quoteStoredName: b.quoteStoredName || ''
  })
  showForm.value = true
}

function onSelectOpp(e: Event) {
  const id = Number((e.target as HTMLSelectElement).value)
  const o = opportunities.value.find((x) => x.id === id)
  if (o) {
    bidForm.oppId = o.id
    bidForm.oppNo = o.oppNo
    bidForm.customerId = o.customerId ?? null
    bidForm.customerName = o.customerName
    bidForm.projectName = o.projectName
    if (!bidForm.bidName) bidForm.bidName = `${o.projectName}投标申请`
    if (o.budgetAmount > 0) bidForm.bidPrice = Number(o.budgetAmount)
  }
}

async function onUploadFile(e: Event, kind: 'tech' | 'quote' | 'summary') {
  const f = (e.target as HTMLInputElement).files?.[0]
  if (!f) return
  const r = await uploadMember2FileApi(f)
  if (kind === 'tech') {
    bidForm.techPlanFileName = r.originalName
    bidForm.techPlanStoredName = r.storedName
  } else if (kind === 'quote') {
    bidForm.quoteFileName = r.originalName
    bidForm.quoteStoredName = r.storedName
  } else {
    summaryForm.summaryFileName = r.originalName
    summaryForm.summaryStoredName = r.storedName
  }
}

async function handleSaveBid() {
  try {
    const payload = { ...bidForm, bidPrice: Number(bidForm.bidPrice) }
    if (editingId.value) {
      await updateBidApi(editingId.value, payload)
      showToast('投标申请已更新')
    } else {
      await createBidApi(payload)
      showToast('投标申请已保存为草稿')
    }
    showForm.value = false
    await loadBids()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function handleSubmitBid(b: SalesBidRow) {
  await submitBidApi(b.id)
  showToast(`标书 ${b.bidNo} 已提交领导审批`)
  await loadBids()
}

async function handleApprove(action: 'APPROVE' | 'REJECT') {
  if (!approveTarget.value) return
  try {
    await approveBidApi(approveTarget.value.id, action, approveOpinion.value)
    showToast(action === 'APPROVE' ? `标书 ${approveTarget.value.bidNo} 审批通过，可作为正式投标文件` : `标书 ${approveTarget.value.bidNo} 已退回修改`)
    approveTarget.value = null
    approveOpinion.value = ''
    await loadBids()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '审批失败', 'err')
  }
}

function openSummary(b: SalesBidRow) {
  summaryTarget.value = b
  summaryForm.bidResult = b.bidResult === 'NONE' ? 'WON' : b.bidResult
  summaryForm.summaryText = b.summaryText || ''
  summaryForm.summaryFileName = b.summaryFileName || ''
  summaryForm.summaryStoredName = b.summaryStoredName || ''
}

async function handleSaveSummary() {
  if (!summaryTarget.value || !summaryForm.summaryText.trim()) {
    showToast('请填写本次投标总结内容', 'err')
    return
  }
  try {
    const res = await submitBidSummaryApi(summaryTarget.value.id, { ...summaryForm })
    showToast(`投标总结已归档！${res.opportunityLinkNote}`)
    summaryTarget.value = null
    await loadBids()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '归档失败', 'err')
  }
}

async function handleDelete(b: SalesBidRow) {
  if (!confirm(`确定删除投标申请【${b.bidNo}】吗？`)) return
  await deleteBidApi(b.id)
  showToast('投标申请已删除')
  await loadBids()
}

onMounted(async () => {
  const [, oppRes] = await Promise.all([loadBids(), searchOpportunitiesApi({ status: 'ALL' })])
  opportunities.value = oppRes.records.filter((o) => o.status !== 'CLOSED')
})
</script>

<template>
  <div class="bid-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- 投标统计条 -->
    <section class="stat-5">
      <button class="panel st-card" :class="{ active: filters.approvalStatus === 'ALL' }" @click="filters.approvalStatus = 'ALL'; loadBids()">
        <span>全部投标项目</span><strong class="mono">{{ stats.total }}</strong>
      </button>
      <button class="panel st-card" :class="{ active: filters.approvalStatus === 'DRAFT' }" @click="filters.approvalStatus = 'DRAFT'; loadBids()">
        <span>草稿标书</span><strong class="mono">{{ stats.draftCount }}</strong>
      </button>
      <button class="panel st-card warn-border" :class="{ active: filters.approvalStatus === 'PENDING' }" @click="filters.approvalStatus = 'PENDING'; loadBids()">
        <span>待领导审批</span><strong class="mono warn-c">{{ stats.pendingCount }}</strong>
      </button>
      <button class="panel st-card" :class="{ active: filters.approvalStatus === 'APPROVED' }" @click="filters.approvalStatus = 'APPROVED'; loadBids()">
        <span>已批准正式标书</span><strong class="mono blue-c">{{ stats.approvedCount }}</strong>
      </button>
      <button class="panel st-card" :class="{ active: filters.bidResult === 'WON' }" @click="filters.approvalStatus = 'ALL'; filters.bidResult = filters.bidResult === 'WON' ? 'ALL' : 'WON'; loadBids()">
        <span>已中标项目</span><strong class="mono ok-c">{{ stats.wonCount }}</strong>
      </button>
    </section>

    <section class="panel main-panel">
      <div class="toolbar">
        <div class="filters">
          <div class="search-box">
            <Search :size="14" class="s-ic" />
            <input v-model="filters.keyword" class="input s-inp" placeholder="搜索投标编号 / 名称 / 客户 / 项目" @keyup.enter="loadBids" />
          </div>
          <select v-model="filters.bidResult" class="select" @change="loadBids">
            <option value="ALL">全部投标结果</option>
            <option value="NONE">待开标总结</option>
            <option value="WON">已中标</option>
            <option value="LOST">未中标</option>
            <option value="FAILED">流标</option>
            <option value="INVALID">废标</option>
          </select>
          <button class="btn" @click="loadBids">查询</button>
        </div>
        <button class="btn btn-primary" @click="openCreate"><Plus :size="14" /> 新建投标申请</button>
      </div>

      <table class="data-table">
        <thead>
          <tr>
            <th>投标编号 / 类型</th>
            <th>标书名称 / 关联机会</th>
            <th>投标客户 / 项目</th>
            <th>投标报价 / 日期</th>
            <th>标书附件</th>
            <th>审批状态 / 结果</th>
            <th style="width: 240px">操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="b in bids" :key="b.id">
            <td>
              <div class="mono bold blue-c">{{ b.bidNo }}</div>
              <div class="sub">{{ b.bidType }}</div>
            </td>
            <td>
              <div class="bold">{{ b.bidName }}</div>
              <div class="sub mono" v-if="b.oppNo">关联机会：{{ b.oppNo }}</div>
            </td>
            <td>
              <div>{{ b.customerName }}</div>
              <div class="sub">{{ b.projectName }}</div>
            </td>
            <td>
              <div class="mono bold">{{ fmtMoney(b.bidPrice) }}</div>
              <div class="mono sub">{{ b.bidTime }}</div>
            </td>
            <td>
              <div class="sub" v-if="b.techPlanFileName">
                方案：
                <a v-if="b.techPlanStoredName" :href="`/api/member2/files/${b.techPlanStoredName}?filename=${encodeURIComponent(b.techPlanFileName)}`" target="_blank">{{ b.techPlanFileName }}</a>
                <span v-else>{{ b.techPlanFileName }}</span>
              </div>
              <div class="sub" v-if="b.quoteFileName">
                报价：
                <a v-if="b.quoteStoredName" :href="`/api/member2/files/${b.quoteStoredName}?filename=${encodeURIComponent(b.quoteFileName)}`" target="_blank">{{ b.quoteFileName }}</a>
                <span v-else>{{ b.quoteFileName }}</span>
              </div>
            </td>
            <td>
              <div class="chip-col">
                <span class="badge" :class="approvalMap[b.approvalStatus]?.cls || 'badge-neutral'">
                  {{ approvalMap[b.approvalStatus]?.text || b.approvalStatus }}
                </span>
                <span class="badge" :class="resultMap[b.bidResult]?.cls || 'badge-neutral'">
                  {{ resultMap[b.bidResult]?.text || b.bidResult }}
                </span>
              </div>
              <div v-if="b.approveOpinion" class="sub" style="margin-top: 3px">{{ b.approverName }}：{{ b.approveOpinion }}</div>
            </td>
            <td>
              <div class="op-row">
                <button v-if="b.approvalStatus === 'DRAFT' || b.approvalStatus === 'REJECTED'" class="btn btn-sm btn-primary" @click="handleSubmitBid(b)">
                  <Send :size="13" /> 提交审批
                </button>
                <button v-if="b.approvalStatus === 'PENDING' && stats.canApprove" class="btn btn-sm btn-success" @click="approveTarget = b; approveOpinion = ''">
                  <CheckCircle2 :size="13" /> 审批/退回
                </button>
                <button v-if="b.approvalStatus === 'APPROVED'" class="btn btn-sm btn-primary" @click="openSummary(b)">
                  <Award :size="13" /> 投标总结
                </button>
                <button v-if="b.approvalStatus === 'DRAFT' || b.approvalStatus === 'REJECTED'" class="btn btn-sm" @click="openEdit(b)"><Pencil :size="13" /></button>
                <button v-if="b.approvalStatus === 'DRAFT' || b.approvalStatus === 'REJECTED'" class="btn btn-sm" @click="handleDelete(b)"><Trash2 :size="13" /></button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </section>

    <!-- 新建/编辑投标弹窗 (图4.2.6-2) -->
    <div v-if="showForm" class="modal-backdrop" @click.self="showForm = false">
      <div class="modal-box" style="max-width: 700px">
        <div class="modal-head">
          <h3>{{ editingId ? '编辑投标申请' : '新建投标申请与标书上传' }}</h3>
          <button class="btn btn-sm" @click="showForm = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="grid-2">
            <div class="f-item">
              <label>投标名称 *</label>
              <input v-model="bidForm.bidName" class="input" />
            </div>
            <div class="f-item">
              <label>投标类型</label>
              <select v-model="bidForm.bidType" class="select">
                <option>公开招标</option><option>邀请招标</option><option>机会投标</option><option>竞争性谈判</option>
              </select>
            </div>
            <div class="f-item span-2">
              <label>关联销售机会（自动联动总结归档状态）</label>
              <select class="select" :value="bidForm.oppId || ''" @change="onSelectOpp">
                <option value="">-- 选择在途销售机会 --</option>
                <option v-for="o in opportunities" :key="o.id" :value="o.id">{{ o.oppNo }} · {{ o.oppName }}（{{ o.customerName }}）</option>
              </select>
            </div>
            <div class="f-item">
              <label>投标客户 *</label>
              <input v-model="bidForm.customerName" class="input" />
            </div>
            <div class="f-item">
              <label>项目名称 *</label>
              <input v-model="bidForm.projectName" class="input" />
            </div>
            <div class="f-item">
              <label>拟投标报价(元) *</label>
              <input v-model.number="bidForm.bidPrice" type="number" step="0.01" class="input mono" />
            </div>
            <div class="f-item">
              <label>预计开标日期</label>
              <input v-model="bidForm.bidTime" type="date" class="input mono" />
            </div>
            <div class="f-item">
              <label>技术方案附件</label>
              <div class="up-row">
                <label class="btn btn-sm"><Upload :size="13" /> 上传技术方案<input type="file" hidden @change="onUploadFile($event, 'tech')" /></label>
                <span class="sub mono">{{ bidForm.techPlanFileName || '未上传' }}</span>
              </div>
            </div>
            <div class="f-item">
              <label>报价单附件</label>
              <div class="up-row">
                <label class="btn btn-sm"><Upload :size="13" /> 上传报价单<input type="file" hidden @change="onUploadFile($event, 'quote')" /></label>
                <span class="sub mono">{{ bidForm.quoteFileName || '未上传' }}</span>
              </div>
            </div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showForm = false">取消</button>
          <button class="btn btn-primary" @click="handleSaveBid">保存投标申请</button>
        </div>
      </div>
    </div>

    <!-- 领导审批/退回弹窗 -->
    <div v-if="approveTarget" class="modal-backdrop" @click.self="approveTarget = null">
      <div class="modal-box" style="max-width: 500px">
        <div class="modal-head">
          <h3><FileCheck2 :size="15" style="vertical-align: -2px" /> 投标方案与价格审批</h3>
          <button class="btn btn-sm" @click="approveTarget = null"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="sub" style="margin-bottom: 10px">
            标书：<strong class="mono">{{ approveTarget.bidNo }}</strong> · {{ approveTarget.bidName }}（报价 <strong class="mono">{{ fmtMoney(approveTarget.bidPrice) }}</strong>）
          </div>
          <div class="f-item">
            <label>领导审批意见</label>
            <textarea v-model="approveOpinion" rows="3" class="textarea" placeholder="审批通过后该标书方可作为正式投标文件；退回请填写调整建议"></textarea>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn btn-danger" @click="handleApprove('REJECT')">退回修改</button>
          <button class="btn btn-success" @click="handleApprove('APPROVE')">批准作为正式标书</button>
        </div>
      </div>
    </div>

    <!-- 投标总结归档与自动联动机会弹窗 (图4.2.6-3) -->
    <div v-if="summaryTarget" class="modal-backdrop" @click.self="summaryTarget = null">
      <div class="modal-box" style="max-width: 580px">
        <div class="modal-head">
          <h3>投标总结归档 · {{ summaryTarget.bidNo }}</h3>
          <button class="btn btn-sm" @click="summaryTarget = null"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="radio-bar">
            <label v-for="opt in [
              { k: 'WON', l: '已中标' },
              { k: 'LOST', l: '未中标' },
              { k: 'FAILED', l: '流标' },
              { k: 'INVALID', l: '废标' }
            ]" :key="opt.k" class="radio-pill" :class="{ active: summaryForm.bidResult === opt.k }">
              <input v-model="summaryForm.bidResult" type="radio" :value="opt.k" hidden />
              <span>{{ opt.l }}</span>
            </label>
          </div>

          <div class="link-hint" :class="summaryForm.bidResult === 'LOST' || summaryForm.bidResult === 'INVALID' ? 'warn-hint' : 'ok-hint'">
            {{ linkEffectHint }}
          </div>

          <div class="f-item" style="margin-top: 12px">
            <label>本次投标总结内容 *</label>
            <textarea v-model="summaryForm.summaryText" rows="4" class="textarea" placeholder="总结价格竞争力、技术评分、竞品差距及改进建议"></textarea>
          </div>

          <div class="up-row" style="margin-top: 10px">
            <label class="btn btn-sm"><Upload :size="13" /> 上传中标通知书/复盘附件<input type="file" hidden @change="onUploadFile($event, 'summary')" /></label>
            <span class="sub mono">{{ summaryForm.summaryFileName || '可选附件' }}</span>
            <a v-if="summaryForm.summaryStoredName" class="btn btn-sm" :href="`/api/member2/files/${summaryForm.summaryStoredName}?filename=${encodeURIComponent(summaryForm.summaryFileName)}`" target="_blank">
              <Download :size="12" /> 下载
            </a>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="summaryTarget = null">取消</button>
          <button class="btn btn-primary" @click="handleSaveSummary">保存总结并联动销售机会</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.bid-page { display: flex; flex-direction: column; gap: 16px; }
.stat-5 { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 10px; }
.st-card { padding: 12px 14px; text-align: left; cursor: pointer; display: flex; flex-direction: column; gap: 4px; font-size: 12px; color: var(--ink-secondary); }
.st-card strong { font-size: 20px; font-weight: 800; color: var(--ink-primary); }
.st-card.active { border-color: var(--accent-hydraulic); background: var(--accent-hydraulic-soft); }
.warn-border { border-left: 3px solid var(--accent-brass); }
.ok-c { color: var(--signal-emerald) !important; }
.warn-c { color: var(--signal-amber) !important; }
.blue-c { color: var(--accent-hydraulic) !important; }
.main-panel { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.filters { display: flex; gap: 8px; flex-wrap: wrap; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 240px; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.chip-col { display: flex; flex-direction: column; gap: 4px; align-items: flex-start; }
.op-row { display: flex; gap: 6px; flex-wrap: wrap; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.up-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.radio-bar { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-bottom: 10px; }
.radio-pill { text-align: center; padding: 9px 10px; border-radius: 6px; border: 1px solid var(--border-strong); cursor: pointer; font-size: 13px; font-weight: 600; color: var(--ink-secondary); }
.radio-pill.active { background: var(--accent-hydraulic); border-color: var(--accent-hydraulic); color: #fff; }
.link-hint { padding: 9px 12px; border-radius: 6px; font-size: 12px; font-weight: 600; }
.ok-hint { background: var(--signal-emerald-soft); color: var(--signal-emerald); }
.warn-hint { background: var(--signal-crimson-soft); color: var(--signal-crimson); }
@media (max-width: 1120px) { .stat-5 { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
</style>
