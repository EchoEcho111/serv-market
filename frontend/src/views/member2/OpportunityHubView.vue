<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  addOppTrackApi,
  assignOppUsersApi,
  closeOppApi,
  createOppApi,
  createVisitApi,
  deleteOppApi,
  deleteVisitApi,
  fetchVisitsApi,
  getOppDetailApi,
  searchOpportunitiesApi,
  shareOppAreasApi,
  submitOppApi,
  updateOppApi,
  updateVisitApi,
  uploadMember2FileApi,
  type OpportunityRow,
  type SalesVisitRow
} from '@/api/member2'
import { fetchCustomersApi, fetchUsersApi, type CustomerOption, type SysUserOption } from '@/api/member3'
import {
  ArrowUpRight,
  Ban,
  Download,
  Eye,
  Lock,
  Pencil,
  Plus,
  Search,
  Send,
  Share2,
  Trash2,
  Upload,
  UserPlus,
  X
} from 'lucide-vue-next'

const activeTab = ref<'opps' | 'visits'>('opps')
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)
function showToast(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3200)
}

const allAreas = ['西南片区', '华东片区', '华北片区', '华南片区', '海外片区']
const customers = ref<CustomerOption[]>([])
const users = ref<SysUserOption[]>([])

// 机会状态与列表
const opps = ref<OpportunityRow[]>([])
const oppStats = reactive({ total: 0, draftCount: 0, submittedCount: 0, trackingCount: 0, wonCount: 0, closedCount: 0 })
const oppFilter = reactive({ keyword: '', status: 'ALL', areaName: 'ALL' })

// 来访列表
const visits = ref<SalesVisitRow[]>([])
const visitFilter = reactive({ keyword: '', areaName: 'ALL' })

// 弹窗状态
const showOppModal = ref(false)
const editingOppId = ref<number | null>(null)
const oppForm = reactive({
  oppName: '',
  projectName: '',
  tempCustomer: false,
  customerId: null as number | null,
  customerName: '',
  stage: '初步接触',
  industry: '石油化工',
  areaName: '西南片区',
  budgetAmount: 1000000,
  oppDate: new Date().toISOString().slice(0, 10),
  leadSource: '客户来访',
  remark: ''
})

const showVisitModal = ref(false)
const editingVisitId = ref<number | null>(null)
const visitForm = reactive({
  customerId: null as number | null,
  customerName: '',
  areaName: '西南片区',
  industry: '石油化工',
  address: '',
  region: '西南片区',
  status: '已接待',
  visitDate: new Date().toISOString().slice(0, 10),
  liaisonName: '',
  liaisonDept: '销售处',
  visitMatter: '',
  remark: ''
})

// 跨区传递 / 分配员工 / 关闭机会弹窗
const shareTarget = ref<OpportunityRow | null>(null)
const selectedAreas = ref<string[]>([])

const assignTarget = ref<OpportunityRow | null>(null)
const selectedUsernames = ref<string[]>([])

const closeTarget = ref<OpportunityRow | null>(null)
const closeReason = ref('')

// 详情与持续跟踪抽屉
const detailOpp = ref<OpportunityRow | null>(null)
const trackForm = reactive({
  matter: '',
  visitor: '',
  visitTime: new Date().toISOString().slice(0, 10),
  detailDesc: '',
  attachmentName: '',
  attachmentStoredName: ''
})
const uploadingTrack = ref(false)

const oppStatusMap: Record<string, { text: string; cls: string }> = {
  DRAFT: { text: '草稿可编辑', cls: 'badge-neutral' },
  SUBMITTED: { text: '已提交待分配', cls: 'badge-warn' },
  TRACKING: { text: '跟进中', cls: 'badge-info' },
  WON: { text: '已中标待签单', cls: 'badge-ok' },
  CLOSED: { text: '已关闭', cls: 'badge-danger' }
}

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadOpps() {
  const res = await searchOpportunitiesApi({
    keyword: oppFilter.keyword || undefined,
    status: oppFilter.status,
    areaName: oppFilter.areaName
  })
  opps.value = res.records
  Object.assign(oppStats, res.stats)
}

async function loadVisits() {
  visits.value = await fetchVisitsApi({
    keyword: visitFilter.keyword || undefined,
    areaName: visitFilter.areaName
  })
}

function openCreateOpp(fromVisit?: SalesVisitRow) {
  editingOppId.value = null
  oppForm.oppName = fromVisit ? `${fromVisit.customerName}来访转化商机` : ''
  oppForm.projectName = fromVisit ? fromVisit.visitMatter.slice(0, 32) : ''
  oppForm.tempCustomer = fromVisit ? !fromVisit.customerId : false
  oppForm.customerId = fromVisit?.customerId ?? null
  oppForm.customerName = fromVisit?.customerName || ''
  oppForm.stage = '初步接触'
  oppForm.industry = fromVisit?.industry || '石油化工'
  oppForm.areaName = fromVisit?.areaName || '西南片区'
  oppForm.budgetAmount = 1200000
  oppForm.oppDate = new Date().toISOString().slice(0, 10)
  oppForm.leadSource = fromVisit ? '客户来访' : '主动拜访'
  oppForm.remark = fromVisit ? `由来访记录 ${fromVisit.visitNo} 一键转化` : ''
  showOppModal.value = true
}

function openEditOpp(o: OpportunityRow) {
  editingOppId.value = o.id
  oppForm.oppName = o.oppName
  oppForm.projectName = o.projectName
  oppForm.tempCustomer = o.tempCustomer
  oppForm.customerId = o.customerId ?? null
  oppForm.customerName = o.customerName
  oppForm.stage = o.stage
  oppForm.industry = o.industry
  oppForm.areaName = o.areaName
  oppForm.budgetAmount = Number(o.budgetAmount)
  oppForm.oppDate = o.oppDate
  oppForm.leadSource = o.leadSource
  oppForm.remark = o.remark || ''
  showOppModal.value = true
}

function onOppSelectCustomer(e: Event) {
  const cid = Number((e.target as HTMLSelectElement).value)
  const c = customers.value.find((x) => x.id === cid)
  if (c) {
    oppForm.customerId = c.id
    oppForm.customerName = c.customerName
    oppForm.industry = c.industry
    oppForm.areaName = c.areaName
  }
}

async function handleSaveOpp() {
  try {
    const payload = { ...oppForm, budgetAmount: Number(oppForm.budgetAmount) }
    if (editingOppId.value) {
      await updateOppApi(editingOppId.value, payload)
      showToast('草稿销售机会已更新')
    } else {
      await createOppApi(payload)
      showToast('新销售机会已登记（草稿态，可继续修改或提交）')
    }
    showOppModal.value = false
    await loadOpps()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function handleSubmitOpp(o: OpportunityRow) {
  try {
    await submitOppApi(o.id)
    showToast(`机会 ${o.oppNo} 已提交至片区负责人并锁定不可改删`)
    await loadOpps()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '提交失败', 'err')
  }
}

async function handleDeleteOpp(o: OpportunityRow) {
  if (!confirm(`确认删除草稿销售机会【${o.oppNo}】吗？`)) return
  try {
    await deleteOppApi(o.id)
    showToast(`机会 ${o.oppNo} 已删除`)
    await loadOpps()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '删除失败', 'err')
  }
}

function openShareModal(o: OpportunityRow) {
  shareTarget.value = o
  selectedAreas.value = o.sharedAreas.map((a) => a.areaName)
}

async function handleShareAreas() {
  if (!shareTarget.value || selectedAreas.value.length === 0) return
  try {
    await shareOppAreasApi(shareTarget.value.id, selectedAreas.value)
    showToast(`机会 ${shareTarget.value.oppNo} 已跨片区共享至：${selectedAreas.value.join('、')}`)
    shareTarget.value = null
    await loadOpps()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '传递片区失败', 'err')
  }
}

function openAssignModal(o: OpportunityRow) {
  assignTarget.value = o
  selectedUsernames.value = o.assignees.map((a) => a.username)
}

async function handleAssignUsers() {
  if (!assignTarget.value || selectedUsernames.value.length === 0) return
  try {
    await assignOppUsersApi(assignTarget.value.id, selectedUsernames.value)
    showToast(`已为机会 ${assignTarget.value.oppNo} 分配 ${selectedUsernames.value.length} 名跟踪员工`)
    assignTarget.value = null
    await loadOpps()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '分配员工失败', 'err')
  }
}

async function handleCloseOpp() {
  if (!closeTarget.value || !closeReason.value.trim()) {
    showToast('请填写关闭原因', 'err')
    return
  }
  try {
    await closeOppApi(closeTarget.value.id, closeReason.value)
    showToast(`机会 ${closeTarget.value.oppNo} 已关闭`)
    closeTarget.value = null
    closeReason.value = ''
    await loadOpps()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '关闭失败', 'err')
  }
}

async function openDetailDrawer(o: OpportunityRow) {
  detailOpp.value = await getOppDetailApi(o.id)
}

async function onTrackFile(e: Event) {
  const f = (e.target as HTMLInputElement).files?.[0]
  if (!f) return
  uploadingTrack.value = true
  try {
    const r = await uploadMember2FileApi(f)
    trackForm.attachmentName = r.originalName
    trackForm.attachmentStoredName = r.storedName
  } finally {
    uploadingTrack.value = false
  }
}

async function handleAddTrack() {
  if (!detailOpp.value || !trackForm.matter.trim() || !trackForm.detailDesc.trim()) {
    showToast('请填写跟进事宜与情况说明', 'err')
    return
  }
  try {
    detailOpp.value = await addOppTrackApi(detailOpp.value.id, { ...trackForm })
    trackForm.matter = ''
    trackForm.detailDesc = ''
    trackForm.attachmentName = ''
    trackForm.attachmentStoredName = ''
    showToast('机会状态跟踪记录已保存')
    await loadOpps()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '录入跟踪失败', 'err')
  }
}

// 来访CRUD
function openCreateVisit() {
  editingVisitId.value = null
  Object.assign(visitForm, {
    customerId: null,
    customerName: '',
    areaName: '西南片区',
    industry: '石油化工',
    address: '',
    region: '西南片区',
    status: '已接待',
    visitDate: new Date().toISOString().slice(0, 10),
    liaisonName: '',
    liaisonDept: '销售处',
    visitMatter: '',
    remark: ''
  })
  showVisitModal.value = true
}

function openEditVisit(v: SalesVisitRow) {
  editingVisitId.value = v.id
  Object.assign(visitForm, {
    customerId: v.customerId ?? null,
    customerName: v.customerName,
    areaName: v.areaName || '西南片区',
    industry: v.industry || '',
    address: v.address || '',
    region: v.region || '',
    status: v.status,
    visitDate: v.visitDate,
    liaisonName: v.liaisonName || '',
    liaisonDept: v.liaisonDept || '销售处',
    visitMatter: v.visitMatter,
    remark: v.remark || ''
  })
  showVisitModal.value = true
}

function onVisitSelectCustomer(e: Event) {
  const cid = Number((e.target as HTMLSelectElement).value)
  const c = customers.value.find((x) => x.id === cid)
  if (c) {
    visitForm.customerId = c.id
    visitForm.customerName = c.customerName
    visitForm.areaName = c.areaName
    visitForm.region = c.areaName
    visitForm.industry = c.industry
    visitForm.address = c.address
  }
}

async function handleSaveVisit() {
  try {
    if (editingVisitId.value) {
      await updateVisitApi(editingVisitId.value, { ...visitForm })
      showToast('来访记录已更新')
    } else {
      await createVisitApi({ ...visitForm })
      showToast('客户来访登记成功')
    }
    showVisitModal.value = false
    await loadVisits()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '保存来访失败', 'err')
  }
}

async function handleDeleteVisit(v: SalesVisitRow) {
  if (!confirm(`确定删除来访记录【${v.visitNo}】吗？`)) return
  await deleteVisitApi(v.id)
  showToast('来访记录已删除')
  await loadVisits()
}

onMounted(async () => {
  const [cList, uList] = await Promise.all([fetchCustomersApi(), fetchUsersApi()])
  customers.value = cList
  users.value = uList
  await Promise.all([loadOpps(), loadVisits()])
})
</script>

<template>
  <div class="hub-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- 商机状态漏斗KPI带 -->
    <section class="stat-strip">
      <button class="stat-tile panel" :class="{ active: oppFilter.status === 'ALL' }" @click="oppFilter.status = 'ALL'; activeTab = 'opps'; loadOpps()">
        <span class="s-lbl">全部商机</span><strong class="s-val mono">{{ oppStats.total }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: oppFilter.status === 'DRAFT' }" @click="oppFilter.status = 'DRAFT'; activeTab = 'opps'; loadOpps()">
        <span class="s-lbl">草稿可改删</span><strong class="s-val mono">{{ oppStats.draftCount }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: oppFilter.status === 'SUBMITTED' }" @click="oppFilter.status = 'SUBMITTED'; activeTab = 'opps'; loadOpps()">
        <span class="s-lbl">已提交待分配</span><strong class="s-val mono warn-c">{{ oppStats.submittedCount }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: oppFilter.status === 'TRACKING' }" @click="oppFilter.status = 'TRACKING'; activeTab = 'opps'; loadOpps()">
        <span class="s-lbl">跨区跟进中</span><strong class="s-val mono blue-c">{{ oppStats.trackingCount }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: oppFilter.status === 'WON' }" @click="oppFilter.status = 'WON'; activeTab = 'opps'; loadOpps()">
        <span class="s-lbl">已中标待签单</span><strong class="s-val mono ok-c">{{ oppStats.wonCount }}</strong>
      </button>
      <button class="stat-tile panel" :class="{ active: oppFilter.status === 'CLOSED' }" @click="oppFilter.status = 'CLOSED'; activeTab = 'opps'; loadOpps()">
        <span class="s-lbl">已关闭归档</span><strong class="s-val mono">{{ oppStats.closedCount }}</strong>
      </button>
    </section>

    <section class="panel main-box">
      <div class="tabs-bar">
        <button class="tab-btn" :class="{ active: activeTab === 'opps' }" @click="activeTab = 'opps'">
          销售机会登记、跨区传递与跟踪（{{ oppStats.total }}）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'visits' }" @click="activeTab = 'visits'">
          客户来访登记管理（{{ visits.length }}）
        </button>
      </div>

      <!-- TAB 1: 4.2.2 销售机会管理 -->
      <div v-show="activeTab === 'opps'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <div class="search-box">
              <Search :size="14" class="s-ic" />
              <input v-model="oppFilter.keyword" class="input s-inp" placeholder="搜索机会号 / 名称 / 项目 / 客户" @keyup.enter="loadOpps" />
            </div>
            <select v-model="oppFilter.areaName" class="select" @change="loadOpps">
              <option value="ALL">全部片区（含跨区共享）</option>
              <option v-for="a in allAreas" :key="a" :value="a">{{ a }}</option>
            </select>
            <button class="btn" @click="loadOpps">查询</button>
          </div>
          <button class="btn btn-primary" @click="openCreateOpp()">
            <Plus :size="14" /> 登记销售机会
          </button>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>机会编号 / 阶段</th>
                <th>机会名称 / 客户</th>
                <th>所属及共享片区</th>
                <th>跟踪员工</th>
                <th>预算金额</th>
                <th>状态 / 跟踪数</th>
                <th style="width: 280px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="o in opps" :key="o.id">
                <td>
                  <div class="mono bold link" @click="openDetailDrawer(o)">{{ o.oppNo }}</div>
                  <div class="sub">{{ o.stage }} · {{ o.leadSource }}</div>
                </td>
                <td>
                  <div class="bold">{{ o.oppName }}</div>
                  <div class="sub">
                    {{ o.customerName }}
                    <span v-if="o.tempCustomer" class="badge badge-warn" style="margin-left: 4px">临时客户</span>
                  </div>
                </td>
                <td>
                  <div class="chip-wrap">
                    <span v-for="a in o.sharedAreas" :key="a.id" class="badge" :class="a.originArea ? 'badge-info' : 'badge-warn'">
                      {{ a.areaName }}{{ a.originArea ? '' : '(共享)' }}
                    </span>
                  </div>
                </td>
                <td>
                  <div class="chip-wrap">
                    <span v-for="u in o.assignees" :key="u.id" class="badge badge-neutral">{{ u.realName }}</span>
                    <span v-if="!o.assignees.length" class="sub">待分配</span>
                  </div>
                </td>
                <td class="mono">{{ fmtMoney(o.budgetAmount) }}</td>
                <td>
                  <span class="badge" :class="oppStatusMap[o.status]?.cls || 'badge-neutral'">
                    <Lock v-if="o.status !== 'DRAFT'" :size="11" />
                    {{ oppStatusMap[o.status]?.text || o.status }}
                  </span>
                  <div class="sub mono">跟踪 {{ o.trackCount }} 条</div>
                </td>
                <td>
                  <div class="op-row">
                    <button class="btn btn-sm" @click="openDetailDrawer(o)"><Eye :size="13" /> 跟踪/详情</button>
                    <button v-if="o.status === 'DRAFT'" class="btn btn-sm btn-primary" @click="handleSubmitOpp(o)">
                      <Send :size="13" /> 提交锁定
                    </button>
                    <button v-if="o.status === 'DRAFT'" class="btn btn-sm" title="编辑" @click="openEditOpp(o)"><Pencil :size="13" /></button>
                    <button v-if="o.status === 'DRAFT'" class="btn btn-sm" title="删除" @click="handleDeleteOpp(o)"><Trash2 :size="13" /></button>
                    <button v-if="o.status !== 'CLOSED'" class="btn btn-sm" title="传递片区" @click="openShareModal(o)">
                      <Share2 :size="13" /> 传递片区
                    </button>
                    <button v-if="o.status !== 'CLOSED'" class="btn btn-sm" title="分配员工" @click="openAssignModal(o)">
                      <UserPlus :size="13" /> 分配
                    </button>
                    <button v-if="o.status !== 'CLOSED'" class="btn btn-sm" title="关闭机会" @click="closeTarget = o; closeReason = ''">
                      <Ban :size="13" />
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: 4.2.1 客户来访管理 -->
      <div v-show="activeTab === 'visits'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <div class="search-box">
              <Search :size="14" class="s-ic" />
              <input v-model="visitFilter.keyword" class="input s-inp" placeholder="搜索来访号 / 单位 / 事宜 / 联络员" @keyup.enter="loadVisits" />
            </div>
            <select v-model="visitFilter.areaName" class="select" @change="loadVisits">
              <option value="ALL">全部片区</option>
              <option v-for="a in allAreas" :key="a" :value="a">{{ a }}</option>
            </select>
            <button class="btn" @click="loadVisits">查询</button>
          </div>
          <button class="btn btn-primary" @click="openCreateVisit">
            <Plus :size="14" /> 登记客户来访
          </button>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th style="min-width: 145px">来访编号 / 日期</th>
                <th>来访单位 / 行业</th>
                <th>所属片区 / 地址</th>
                <th style="min-width: 115px">联络员 / 部门</th>
                <th>来访事宜</th>
                <th style="min-width: 82px">状态</th>
                <th style="width: 216px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="v in visits" :key="v.id">
                <td class="nowrap">
                  <div class="mono bold">{{ v.visitNo }}</div>
                  <div class="sub mono">{{ v.visitDate }}</div>
                </td>
                <td>
                  <div class="bold">{{ v.customerName }}</div>
                  <div class="sub">{{ v.industry || '-' }}</div>
                </td>
                <td>
                  <div>{{ v.areaName || '-' }}</div>
                  <div class="sub">{{ v.address || '-' }}</div>
                </td>
                <td class="nowrap">{{ v.liaisonName }} · {{ v.liaisonDept }}</td>
                <td>{{ v.visitMatter }}</td>
                <td class="nowrap"><span class="badge badge-info">{{ v.status }}</span></td>
                <td>
                  <div class="op-row op-nowrap">
                    <button class="btn btn-sm btn-primary" @click="openCreateOpp(v)">
                      <ArrowUpRight :size="13" /> 转销售机会
                    </button>
                    <button class="btn btn-sm" title="编辑" @click="openEditVisit(v)"><Pencil :size="13" /></button>
                    <button class="btn btn-sm" title="删除" @click="handleDeleteVisit(v)"><Trash2 :size="13" /></button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <!-- 机会登记/编辑弹窗 -->
    <div v-if="showOppModal" class="modal-backdrop" @click.self="showOppModal = false">
      <div class="modal-box" style="max-width: 720px">
        <div class="modal-head">
          <h3>{{ editingOppId ? '编辑草稿销售机会' : '新建销售机会登记' }}</h3>
          <button class="btn btn-sm" @click="showOppModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="grid-2">
            <div class="f-item">
              <label>机会名称 *</label>
              <input v-model="oppForm.oppName" class="input" placeholder="如：川维二期锅炉给水泵技改" />
            </div>
            <div class="f-item">
              <label>项目名称 *</label>
              <input v-model="oppForm.projectName" class="input" />
            </div>
            <div class="f-item span-2">
              <label class="chk-lbl">
                <input v-model="oppForm.tempCustomer" type="checkbox" />
                <span>商机信息较模糊，启用“临时客户名称”（签订正式合同时再关联正式客户档案）</span>
              </label>
            </div>
            <div v-if="!oppForm.tempCustomer" class="f-item span-2">
              <label>选择正式客户 *</label>
              <select class="select" :value="oppForm.customerId || ''" @change="onOppSelectCustomer">
                <option value="">-- 请选择客户 --</option>
                <option v-for="c in customers" :key="c.id" :value="c.id">{{ c.customerCode }} · {{ c.customerName }}</option>
              </select>
            </div>
            <div v-else class="f-item span-2">
              <label>临时客户名称 *</label>
              <input v-model="oppForm.customerName" class="input" placeholder="输入临时客户单位名称" />
            </div>
            <div class="f-item">
              <label>所属片区 *</label>
              <select v-model="oppForm.areaName" class="select">
                <option v-for="a in allAreas" :key="a" :value="a">{{ a }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>所属行业</label>
              <input v-model="oppForm.industry" class="input" />
            </div>
            <div class="f-item">
              <label>当前阶段</label>
              <select v-model="oppForm.stage" class="select">
                <option>初步接触</option><option>需求确认</option><option>方案报价</option><option>商务投标</option>
              </select>
            </div>
            <div class="f-item">
              <label>预计预算(元)</label>
              <input v-model.number="oppForm.budgetAmount" type="number" step="0.01" class="input mono" />
            </div>
            <div class="f-item">
              <label>线索来源</label>
              <select v-model="oppForm.leadSource" class="select">
                <option>客户来访</option><option>主动拜访</option><option>老客户复购</option><option>行业展会</option><option>招标公告</option>
              </select>
            </div>
            <div class="f-item">
              <label>销售机会日期</label>
              <input v-model="oppForm.oppDate" type="date" class="input mono" />
            </div>
            <div class="f-item span-2">
              <label>备注</label>
              <textarea v-model="oppForm.remark" rows="2" class="textarea"></textarea>
            </div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showOppModal = false">取消</button>
          <button class="btn btn-primary" @click="handleSaveOpp">保存销售机会</button>
        </div>
      </div>
    </div>

    <!-- 跨片区传递弹窗 -->
    <div v-if="shareTarget" class="modal-backdrop" @click.self="shareTarget = null">
      <div class="modal-box" style="max-width: 460px">
        <div class="modal-head">
          <h3>跨片区多选传递共享</h3>
          <button class="btn btn-sm" @click="shareTarget = null"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <p class="sub">机会：<strong class="mono">{{ shareTarget.oppNo }}</strong>（{{ shareTarget.oppName }}）。勾选目标片区后，相关片区领导与跟踪员工均可共享查询跟踪记录：</p>
          <div class="chk-grid">
            <label v-for="a in allAreas" :key="a" class="chk-card">
              <input v-model="selectedAreas" type="checkbox" :value="a" />
              <span>{{ a }}</span>
            </label>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="shareTarget = null">取消</button>
          <button class="btn btn-primary" @click="handleShareAreas">确定传递共享</button>
        </div>
      </div>
    </div>

    <!-- 分配多员工弹窗 -->
    <div v-if="assignTarget" class="modal-backdrop" @click.self="assignTarget = null">
      <div class="modal-box" style="max-width: 480px">
        <div class="modal-head">
          <h3>分配跟踪员工（支持多选）</h3>
          <button class="btn btn-sm" @click="assignTarget = null"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <p class="sub">为机会 <strong class="mono">{{ assignTarget.oppNo }}</strong> 勾选一名或多名跟踪人员：</p>
          <div class="chk-grid">
            <label v-for="u in users" :key="u.username" class="chk-card">
              <input v-model="selectedUsernames" type="checkbox" :value="u.username" />
              <span>{{ u.realName }}（{{ u.deptName }} · {{ u.areaName }}）</span>
            </label>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="assignTarget = null">取消</button>
          <button class="btn btn-primary" @click="handleAssignUsers">确认分配</button>
        </div>
      </div>
    </div>

    <!-- 关闭机会弹窗 -->
    <div v-if="closeTarget" class="modal-backdrop" @click.self="closeTarget = null">
      <div class="modal-box" style="max-width: 440px">
        <div class="modal-head">
          <h3>关闭销售机会 · {{ closeTarget.oppNo }}</h3>
          <button class="btn btn-sm" @click="closeTarget = null"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="f-item">
            <label>关闭原因 *</label>
            <textarea v-model="closeReason" rows="3" class="textarea" placeholder="如：客户项目取消、采购竞品或评估价值较低"></textarea>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="closeTarget = null">取消</button>
          <button class="btn btn-danger" @click="handleCloseOpp">确认关闭机会</button>
        </div>
      </div>
    </div>

    <!-- 机会全景与持续跟踪侧滑抽屉 (4.2.2.3) -->
    <div v-if="detailOpp" class="drawer-backdrop" @click.self="detailOpp = null">
      <div class="drawer-box">
        <div class="modal-head">
          <div>
            <span class="badge badge-info mono">{{ detailOpp.oppNo }}</span>
            <h3 style="margin-top: 4px">{{ detailOpp.oppName }}</h3>
            <div class="sub">{{ detailOpp.customerName }} · 预算 {{ fmtMoney(detailOpp.budgetAmount) }}</div>
          </div>
          <button class="btn btn-sm" @click="detailOpp = null"><X :size="15" /></button>
        </div>
        <div class="modal-body drawer-bg">
          <div class="panel block">
            <div class="b-title">跨片区共享与跟踪团队</div>
            <div class="chip-wrap" style="margin-bottom: 8px">
              <span class="sub">共享片区：</span>
              <span v-for="a in detailOpp.sharedAreas" :key="a.id" class="badge" :class="a.originArea ? 'badge-info' : 'badge-warn'">
                {{ a.areaName }}
              </span>
            </div>
            <div class="chip-wrap">
              <span class="sub">跟踪人员：</span>
              <span v-for="u in detailOpp.assignees" :key="u.id" class="badge badge-neutral">{{ u.realName }}</span>
              <span v-if="!detailOpp.assignees.length" class="sub">暂无分配员工</span>
            </div>
            <div v-if="detailOpp.closeReason" class="close-note">关闭说明：{{ detailOpp.closeReason }}</div>
          </div>

          <div v-if="detailOpp.status !== 'CLOSED'" class="panel block">
            <div class="b-title">录入最新机会状态跟踪</div>
            <div class="grid-2">
              <div class="f-item">
                <label>跟进事宜 *</label>
                <input v-model="trackForm.matter" class="input" placeholder="如：现场工况踏勘与技术澄清" />
              </div>
              <div class="f-item">
                <label>拜访时间 *</label>
                <input v-model="trackForm.visitTime" type="date" class="input mono" />
              </div>
              <div class="f-item span-2">
                <label>情况说明 *</label>
                <textarea v-model="trackForm.detailDesc" rows="2" class="textarea" placeholder="记录客户反馈、竞品动态与下一步计划"></textarea>
              </div>
              <div class="f-item span-2 upload-line">
                <label class="btn btn-sm">
                  <Upload :size="13" /> {{ uploadingTrack ? '上传中...' : '上传跟踪附件' }}
                  <input type="file" hidden @change="onTrackFile" />
                </label>
                <span class="sub mono">{{ trackForm.attachmentName || '可选：会议纪要/参数表' }}</span>
                <button class="btn btn-sm btn-primary" style="margin-left: auto" @click="handleAddTrack">保存跟踪记录</button>
              </div>
            </div>
          </div>

          <div class="panel block">
            <div class="b-title">历史机会跟踪时间轴（{{ detailOpp.tracks?.length || 0 }}条）</div>
            <div v-if="!detailOpp.tracks?.length" class="sub">暂无跟踪记录</div>
            <div v-for="t in detailOpp.tracks" :key="t.id" class="track-card">
              <div class="tr-head">
                <strong>{{ t.matter }}</strong>
                <span class="mono sub">{{ t.visitTime }} · {{ t.visitor }}</span>
              </div>
              <p class="tr-desc">{{ t.detailDesc }}</p>
              <a
                v-if="t.attachmentStoredName"
                class="btn btn-sm"
                :href="`/api/member2/files/${t.attachmentStoredName}?filename=${encodeURIComponent(t.attachmentName || '')}`"
                target="_blank"
              >
                <Download :size="12" /> {{ t.attachmentName }}
              </a>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 来访登记弹窗 -->
    <div v-if="showVisitModal" class="modal-backdrop" @click.self="showVisitModal = false">
      <div class="modal-box" style="max-width: 640px">
        <div class="modal-head">
          <h3>{{ editingVisitId ? '编辑客户来访信息' : '新增客户来访登记' }}</h3>
          <button class="btn btn-sm" @click="showVisitModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="grid-2">
            <div class="f-item span-2">
              <label>选择已有客户档案（自动带出信息）</label>
              <select class="select" :value="visitForm.customerId || ''" @change="onVisitSelectCustomer">
                <option value="">-- 可选：或直接在下方手工输入新来访单位 --</option>
                <option v-for="c in customers" :key="c.id" :value="c.id">{{ c.customerCode }} · {{ c.customerName }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>单位名称 *</label>
              <input v-model="visitForm.customerName" class="input" />
            </div>
            <div class="f-item">
              <label>来访日期 *</label>
              <input v-model="visitForm.visitDate" type="date" class="input mono" />
            </div>
            <div class="f-item">
              <label>所属片区</label>
              <select v-model="visitForm.areaName" class="select">
                <option v-for="a in allAreas" :key="a" :value="a">{{ a }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>所属行业</label>
              <input v-model="visitForm.industry" class="input" />
            </div>
            <div class="f-item">
              <label>联络员</label>
              <input v-model="visitForm.liaisonName" class="input" />
            </div>
            <div class="f-item">
              <label>联络员所属部门</label>
              <select v-model="visitForm.liaisonDept" class="select">
                <option>销售处</option><option>成套处</option><option>外贸处</option>
              </select>
            </div>
            <div class="f-item span-2">
              <label>来访事宜 *</label>
              <textarea v-model="visitForm.visitMatter" rows="2" class="textarea"></textarea>
            </div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showVisitModal = false">取消</button>
          <button class="btn btn-primary" @click="handleSaveVisit">保存来访信息</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.hub-page { display: flex; flex-direction: column; gap: 16px; }
.stat-strip { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 10px; }
.stat-tile { padding: 12px 14px; text-align: left; cursor: pointer; display: flex; flex-direction: column; gap: 4px; }
.stat-tile.active { border-color: var(--accent-hydraulic); background: var(--accent-hydraulic-soft); }
.s-lbl { font-size: 12px; color: var(--ink-secondary); }
.s-val { font-size: 20px; font-weight: 800; }
.ok-c { color: var(--signal-emerald); }
.warn-c { color: var(--signal-amber); }
.blue-c { color: var(--accent-hydraulic); }
.main-box { overflow: hidden; }
.tabs-bar { display: flex; gap: 4px; padding: 10px 18px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); }
.tab-btn { padding: 10px 16px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-body { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 240px; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.link { color: var(--accent-hydraulic); cursor: pointer; }
.link:hover { text-decoration: underline; }
.sub { font-size: 11px; color: var(--ink-muted); }
.chip-wrap { display: flex; flex-wrap: wrap; gap: 4px; align-items: center; }
.op-row { display: flex; gap: 5px; flex-wrap: wrap; }
.op-nowrap { flex-wrap: nowrap; align-items: center; }
.nowrap { white-space: nowrap; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.chk-lbl { flex-direction: row !important; align-items: center; gap: 8px; cursor: pointer; }
.chk-grid { display: flex; flex-direction: column; gap: 8px; margin-top: 10px; }
.chk-card { display: flex; align-items: center; gap: 8px; padding: 8px 12px; border: 1px solid var(--border-hairline); border-radius: 6px; cursor: pointer; font-size: 13px; }
.drawer-bg { background: var(--surface-canvas); display: flex; flex-direction: column; gap: 14px; }
.block { padding: 14px 16px; }
.b-title { font-size: 13px; font-weight: 700; margin-bottom: 10px; }
.close-note { margin-top: 8px; padding: 8px 10px; border-radius: 4px; background: var(--signal-crimson-soft); color: var(--signal-crimson); font-size: 12px; }
.upload-line { flex-direction: row !important; align-items: center; gap: 10px; }
.track-card { padding: 10px 12px; border: 1px solid var(--border-hairline); border-radius: 6px; background: var(--surface-subtle); margin-bottom: 8px; }
.tr-head { display: flex; justify-content: space-between; align-items: center; gap: 8px; font-size: 13px; }
.tr-desc { margin: 6px 0; font-size: 12px; color: var(--ink-secondary); }
@media (max-width: 1120px) { .stat-strip { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
</style>
