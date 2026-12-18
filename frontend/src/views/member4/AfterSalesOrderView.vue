<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  addTrackApi,
  assignEvaluatorApi,
  assignHandlerApi,
  auditWarrantyApi,
  completeOrderApi,
  createOrderApi,
  evaluateOrderApi,
  getOrderDetailApi,
  listAfterSalesContractsApi,
  member4DownloadUrl,
  searchOrdersApi,
  uploadMember4FileApi,
  type ServiceOrderRow
} from '@/api/member4'
import { AlertTriangle, CheckCircle2, ClipboardCheck, Download, Eye, Plus, Search, ShieldAlert, Star, Upload, UserCheck, Wrench, X } from 'lucide-vue-next'

const staffList = [
  { username: 'dept_mgr', label: '王建军（成套/售后主管）' },
  { username: 'area_mgr', label: '李明远（西南片区）' },
  { username: 'area_mgr2', label: '周志强（华东片区）' },
  { username: 'sales_clerk', label: '刘晓梅（销售内勤）' }
]

const typeMap: Record<string, { text: string; cls: string }> = {
  FAULT: { text: '故障处理', cls: 'badge-danger' },
  INSTALL: { text: '安装调试', cls: 'badge-info' },
  PAID: { text: '有偿售后', cls: 'badge-neutral' },
  WARRANTY: { text: '无偿三包', cls: 'badge-warn' }
}

const statusMap: Record<string, { text: string; cls: string }> = {
  DRAFT: { text: '待派单', cls: 'badge-neutral' },
  AUDITING: { text: '待三包审批', cls: 'badge-warn' },
  ASSIGNED: { text: '已派单待处理', cls: 'badge-info' },
  PROCESSING: { text: '现场处理中', cls: 'badge-info' },
  DONE_WAIT_CONFIRM: { text: '已完工待领导确认', cls: 'badge-warn' },
  EVALUATING: { text: '待销售回访评价', cls: 'badge-info' },
  CLOSED: { text: '已闭单归档', cls: 'badge-ok' }
}

const filter = reactive({ keyword: '', serviceType: 'ALL', status: 'ALL' })
const orders = ref<ServiceOrderRow[]>([])
const stats = ref({ total: 0, auditingCount: 0, activeCount: 0, waitConfirmCount: 0, evaluatingCount: 0, closedCount: 0, canAuditOrConfirm: false })
const contracts = ref<Array<{ id: number; contractNo: string; projectName: string; customerName: string; areaName: string }>>([])
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

// 新建售后单弹窗
const showCreateModal = ref(false)
const createForm = reactive({
  serviceType: 'FAULT',
  contractNo: '',
  customerName: '',
  region: '西南片区',
  serviceTime: new Date().toISOString().slice(0, 10),
  requestDesc: '',
  assigneeUsername: 'dept_mgr',
  planFileName: '',
  planStoredName: '',
  partsFileName: '',
  partsStoredName: ''
})

// 详情与全状态机抽屉
const detail = ref<ServiceOrderRow | null>(null)
const auditOpinion = ref('')
const assignUser = ref('dept_mgr')
const trackForm = reactive({
  faultReason: '',
  solution: '',
  replacedParts: '',
  externalPart: false,
  externalVendor: '',
  externalModel: ''
})
const completeEqNo = ref('')
const completeNote = ref('')
const evalUser = ref('sales_clerk')
const evalForm = reactive({ evalScore: 5, evalLevel: '非常满意', evalRemark: '' })

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3800)
}

async function loadOrders() {
  const res = await searchOrdersApi({
    keyword: filter.keyword || undefined,
    serviceType: filter.serviceType,
    status: filter.status
  })
  orders.value = res.records
  stats.value = res.stats
}

function onSelectContract(e: Event) {
  const cno = (e.target as HTMLSelectElement).value
  const c = contracts.value.find((x) => x.contractNo === cno)
  if (c) {
    createForm.contractNo = c.contractNo
    createForm.customerName = c.customerName
    createForm.region = c.areaName
  }
}

async function onUploadCreateFile(e: Event, kind: 'plan' | 'parts') {
  const f = (e.target as HTMLInputElement).files?.[0]
  if (!f) return
  const r = await uploadMember4FileApi(f)
  if (kind === 'plan') {
    createForm.planFileName = r.originalName
    createForm.planStoredName = r.storedName
  } else {
    createForm.partsFileName = r.originalName
    createForm.partsStoredName = r.storedName
  }
  notify(`已上传附件 ${r.originalName}`)
}

async function submitCreateOrder() {
  try {
    await createOrderApi({
      ...createForm,
      assigneeUsername: createForm.serviceType === 'WARRANTY' ? null : createForm.assigneeUsername
    })
    showCreateModal.value = false
    notify(createForm.serviceType === 'WARRANTY' ? '无偿三包工单已创建，已自动进入领导费用审批流' : '售后工单已创建并派工')
    await loadOrders()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '创建失败', 'err')
  }
}

async function openDrawer(o: ServiceOrderRow) {
  detail.value = await getOrderDetailApi(o.id)
  auditOpinion.value = ''
  completeEqNo.value = detail.value.equipmentNo || detail.value.candidateEquipments?.[0]?.equipmentNo || ''
  completeNote.value = ''
}

async function handleAudit(action: 'APPROVE' | 'REJECT') {
  if (!detail.value) return
  try {
    detail.value = await auditWarrantyApi(detail.value.id, action, auditOpinion.value)
    notify(action === 'APPROVE' ? '无偿三包审批通过，现可执行派单' : '无偿三包申请已退回关闭')
    await loadOrders()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '审批失败', 'err')
  }
}

async function handleAssign() {
  if (!detail.value) return
  try {
    detail.value = await assignHandlerApi(detail.value.id, assignUser.value)
    notify('已成功指派售后受理人员')
    await loadOrders()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '派单失败', 'err')
  }
}

async function handleAddTrack() {
  if (!detail.value || !trackForm.faultReason.trim() || !trackForm.solution.trim()) {
    notify('请填写故障原因与处理方案', 'err')
    return
  }
  try {
    detail.value = await addTrackApi(detail.value.id, { ...trackForm })
    Object.assign(trackForm, { faultReason: '', solution: '', replacedParts: '', externalPart: false, externalVendor: '', externalModel: '' })
    notify('现场执行跟踪记录已保存')
    await loadOrders()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function handleComplete() {
  if (!detail.value || !completeEqNo.value) {
    notify('完工必须选择具体设备编号', 'err')
    return
  }
  try {
    detail.value = await completeOrderApi(detail.value.id, completeEqNo.value, completeNote.value)
    notify('已提交完工，维修履历自动写入4S台账，待片区领导确认分配回访')
    await loadOrders()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '提交失败', 'err')
  }
}

async function handleAssignEval() {
  if (!detail.value) return
  try {
    detail.value = await assignEvaluatorApi(detail.value.id, evalUser.value)
    notify('片区领导已确认完工并指派回访销售员')
    await loadOrders()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '指派失败', 'err')
  }
}

async function handleEvaluate() {
  if (!detail.value) return
  try {
    detail.value = await evaluateOrderApi(detail.value.id, { ...evalForm })
    notify('客户满意度回访评价已保存，工单自动闭单归档')
    await loadOrders()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '评价失败', 'err')
  }
}

onMounted(async () => {
  contracts.value = await listAfterSalesContractsApi()
  await loadOrders()
})
</script>

<template>
  <div class="as-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- 7态状态带 -->
    <section class="stat-6">
      <button class="panel st" :class="{ active: filter.status === 'ALL' }" @click="filter.status = 'ALL'; loadOrders()">
        <span>全部工单</span><strong class="mono">{{ stats.total }}</strong>
      </button>
      <button class="panel st" :class="{ active: filter.status === 'AUDITING' }" @click="filter.status = 'AUDITING'; loadOrders()">
        <span>待三包审批</span><strong class="mono warn-c">{{ stats.auditingCount }}</strong>
      </button>
      <button class="panel st" :class="{ active: filter.status === 'PROCESSING' }" @click="filter.status = 'PROCESSING'; loadOrders()">
        <span>受理/执行中</span><strong class="mono blue-c">{{ stats.activeCount }}</strong>
      </button>
      <button class="panel st" :class="{ active: filter.status === 'DONE_WAIT_CONFIRM' }" @click="filter.status = 'DONE_WAIT_CONFIRM'; loadOrders()">
        <span>完工待确认</span><strong class="mono warn-c">{{ stats.waitConfirmCount }}</strong>
      </button>
      <button class="panel st" :class="{ active: filter.status === 'EVALUATING' }" @click="filter.status = 'EVALUATING'; loadOrders()">
        <span>待销售回访</span><strong class="mono blue-c">{{ stats.evaluatingCount }}</strong>
      </button>
      <button class="panel st" :class="{ active: filter.status === 'CLOSED' }" @click="filter.status = 'CLOSED'; loadOrders()">
        <span>已评价闭单</span><strong class="mono ok-c">{{ stats.closedCount }}</strong>
      </button>
    </section>

    <section class="panel box">
      <div class="toolbar">
        <div class="filters">
          <div class="search-box">
            <Search :size="14" class="s-ic" />
            <input v-model="filter.keyword" class="input s-inp" placeholder="搜索工单号 / 合同号 / 客户 / 故障描述" @keyup.enter="loadOrders" />
          </div>
          <select v-model="filter.serviceType" class="select" @change="loadOrders">
            <option value="ALL">全部售后类型</option>
            <option value="FAULT">故障处理</option>
            <option value="INSTALL">安装调试</option>
            <option value="PAID">有偿售后</option>
            <option value="WARRANTY">无偿三包（需审批）</option>
          </select>
          <button class="btn" @click="loadOrders">查询</button>
        </div>
        <button class="btn btn-primary" @click="showCreateModal = true">
          <Plus :size="14" /> 受理新建售后单
        </button>
      </div>

      <div class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th style="min-width: 130px">售后单号 / 类型</th>
              <th>关联主合同 / 客户单位</th>
              <th>售后请求摘要</th>
              <th style="min-width: 120px">受理人 / 设备</th>
              <th style="min-width: 145px">流程状态 / 评价</th>
              <th style="width: 145px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="o in orders" :key="o.id">
              <td class="nowrap">
                <div class="mono bold blue-c link" @click="openDrawer(o)">{{ o.orderNo }}</div>
                <span class="badge" :class="typeMap[o.serviceType]?.cls || 'badge-neutral'">{{ typeMap[o.serviceType]?.text || o.serviceType }}</span>
              </td>
              <td>
                <div class="bold">{{ o.customerName }}</div>
                <div class="sub mono">{{ o.contractNo || '无关联合同' }} · {{ o.region }} · {{ o.serviceTime }}</div>
              </td>
              <td style="max-width: 300px; font-size: 12px">{{ o.requestDesc }}</td>
              <td class="nowrap">
                <div>{{ o.assigneeName || '待指派' }}</div>
                <div class="sub mono">{{ o.equipmentNo || `跟踪 ${o.trackCount} 条` }}</div>
              </td>
              <td class="nowrap">
                <span class="badge" :class="statusMap[o.status]?.cls || 'badge-neutral'">{{ statusMap[o.status]?.text || o.status }}</span>
                <div v-if="o.evalLevel" class="sub ok-c">★{{ o.evalScore }} · {{ o.evalLevel }}</div>
                <div v-else-if="o.evaluatorName" class="sub">回访人：{{ o.evaluatorName }}</div>
              </td>
              <td class="nowrap">
                <button class="btn btn-sm btn-primary" @click="openDrawer(o)">
                  <Eye :size="13" /> 流程处置
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- 7态工单流程处置抽屉 -->
    <div v-if="detail" class="drawer-backdrop" @click.self="detail = null">
      <div class="drawer-box" style="width: min(740px, 96vw)">
        <div class="modal-head">
          <div>
            <div class="mono blue-c" style="font-size: 12px">{{ detail.orderNo }} · {{ detail.contractNo || '独立售后' }} · {{ typeMap[detail.serviceType]?.text }}</div>
            <h3 style="margin: 2px 0 0">{{ detail.customerName }}</h3>
          </div>
          <button class="btn btn-sm" @click="detail = null"><X :size="15" /></button>
        </div>

        <div class="modal-body drawer-bg">
          <!-- 状态进度条 -->
          <div class="panel block">
            <div class="flow-steps">
              <span class="step" :class="{ on: detail.status === 'AUDITING' }">①三包审核</span>
              <span>→</span>
              <span class="step" :class="{ on: detail.status === 'DRAFT' || detail.status === 'ASSIGNED' }">②派单受理</span>
              <span>→</span>
              <span class="step" :class="{ on: detail.status === 'PROCESSING' }">③现场执行跟踪</span>
              <span>→</span>
              <span class="step" :class="{ on: detail.status === 'DONE_WAIT_CONFIRM' }">④完工选设备确认</span>
              <span>→</span>
              <span class="step" :class="{ on: detail.status === 'EVALUATING' }">⑤销售回访</span>
              <span>→</span>
              <span class="step" :class="{ on: detail.status === 'CLOSED' }">⑥闭单归档</span>
            </div>
            <p style="margin: 10px 0 4px; font-size: 13px"><strong>故障/请求描述：</strong>{{ detail.requestDesc }}</p>
            <div class="op-row" style="margin-top: 6px">
              <a v-if="detail.planStoredName" :href="member4DownloadUrl(detail.planStoredName)" class="badge badge-info"><Download :size="11" /> {{ detail.planFileName }}</a>
              <span v-else-if="detail.planFileName" class="badge badge-neutral">📄 {{ detail.planFileName }}</span>
              <span v-if="detail.partsFileName" class="badge badge-neutral">📦 {{ detail.partsFileName }}</span>
            </div>
          </div>

          <!-- 步骤A：无偿三包审批面板 -->
          <div v-if="detail.status === 'AUDITING'" class="panel block warn-box">
            <div class="b-title"><ShieldAlert :size="15" /> 无偿三包费用审批闸门（未通过审核禁止派单）</div>
            <div class="f-item" style="margin-bottom: 8px">
              <label>领导审批意见</label>
              <input v-model="auditOpinion" class="input" placeholder="如：核验质保期有效，同意无偿三包" />
            </div>
            <div class="op-row">
              <button class="btn btn-sm btn-primary" :disabled="!stats.canAuditOrConfirm" @click="handleAudit('APPROVE')">批准三包并放行派单</button>
              <button class="btn btn-sm" :disabled="!stats.canAuditOrConfirm" @click="handleAudit('REJECT')">退回申请</button>
              <span v-if="!stats.canAuditOrConfirm" class="sub warn-c">提示：请使用右上角角色切换器切换至片区/部门/公司领导执行审批</span>
            </div>
          </div>

          <!-- 步骤B：指派受理人员 -->
          <div v-if="detail.status === 'DRAFT'" class="panel block">
            <div class="b-title"><Wrench :size="14" /> 指派售后受理工程师</div>
            <div class="op-row">
              <select v-model="assignUser" class="select">
                <option v-for="s in staffList" :key="s.username" :value="s.username">{{ s.label }}</option>
              </select>
              <button class="btn btn-sm btn-primary" @click="handleAssign">确认派单</button>
            </div>
          </div>

          <!-- 步骤C：现场跟踪记录录入 + 完工提交选设备 -->
          <div v-if="detail.status === 'ASSIGNED' || detail.status === 'PROCESSING'" class="panel block">
            <div class="b-title">录入现场维修跟踪（含外供零件质量追溯）</div>
            <div class="grid-2">
              <div class="f-item span-2"><label>故障原因分析 *</label><input v-model="trackForm.faultReason" class="input" placeholder="如：平衡盘磨损或外供轴承保持架裂纹" /></div>
              <div class="f-item span-2"><label>现场处置方案 *</label><textarea v-model="trackForm.solution" rows="2" class="textarea"></textarea></div>
              <div class="f-item"><label>更换配件清单</label><input v-model="trackForm.replacedParts" class="input" placeholder="如：MF-140A机封×1" /></div>
              <div class="f-item" style="justify-content: flex-end">
                <label class="chk-lbl"><input v-model="trackForm.externalPart" type="checkbox" /> 涉及外供零件故障（强制质量追溯）</label>
              </div>
              <template v-if="trackForm.externalPart">
                <div class="f-item"><label>外供厂家 *</label><input v-model="trackForm.externalVendor" class="input" placeholder="如：SKF / ABB" /></div>
                <div class="f-item"><label>外供设备/零件型号</label><input v-model="trackForm.externalModel" class="input" /></div>
              </template>
            </div>
            <div style="margin-top: 8px; display: flex; justify-content: flex-end">
              <button class="btn btn-sm btn-primary" @click="handleAddTrack">追加跟踪记录</button>
            </div>

            <div class="divider"></div>
            <div class="b-title"><CheckCircle2 :size="14" /> 售后完工提交（必选具体合同设备编号并同步4S台账）</div>
            <div class="grid-2">
              <div class="f-item">
                <label>关联4S设备编号 *</label>
                <select v-model="completeEqNo" class="select">
                  <option v-for="eq in detail.candidateEquipments || []" :key="eq.id" :value="eq.equipmentNo">
                    {{ eq.equipmentNo }} · {{ eq.equipmentName }}
                  </option>
                </select>
              </div>
              <div class="f-item"><label>完工试车备注</label><input v-model="completeNote" class="input" placeholder="如：72小时满载试车无异常" /></div>
            </div>
            <div style="margin-top: 8px; display: flex; justify-content: flex-end">
              <button class="btn btn-sm btn-primary" @click="handleComplete">提交完工 → 通知片区领导</button>
            </div>
          </div>

          <!-- 步骤D：片区领导确认并分配回访销售员 -->
          <div v-if="detail.status === 'DONE_WAIT_CONFIRM'" class="panel block warn-box">
            <div class="b-title"><UserCheck :size="15" /> 片区领导完工确认与回访指派（设备：{{ detail.equipmentNo }}）</div>
            <div class="op-row">
              <select v-model="evalUser" class="select">
                <option v-for="s in staffList" :key="s.username" :value="s.username">{{ s.label }}</option>
              </select>
              <button class="btn btn-sm btn-primary" :disabled="!stats.canAuditOrConfirm" @click="handleAssignEval">确认完工并指派销售回访</button>
            </div>
          </div>

          <!-- 步骤E：销售员回访评价自动闭单 -->
          <div v-if="detail.status === 'EVALUATING'" class="panel block ok-box">
            <div class="b-title"><Star :size="15" /> 客户满意度回访评价（提交后工单自动关闭）</div>
            <div class="grid-2">
              <div class="f-item">
                <label>客户满意度等级 *</label>
                <select v-model="evalForm.evalLevel" class="select">
                  <option>非常满意</option><option>满意</option><option>一般</option><option>不满意</option>
                </select>
              </div>
              <div class="f-item">
                <label>服务评分(1-5星)</label>
                <input v-model.number="evalForm.evalScore" type="number" min="1" max="5" class="input mono" />
              </div>
              <div class="f-item span-2"><label>回访客户反馈意见</label><textarea v-model="evalForm.evalRemark" rows="2" class="textarea"></textarea></div>
            </div>
            <div style="margin-top: 8px; display: flex; justify-content: flex-end">
              <button class="btn btn-sm btn-primary" @click="handleEvaluate"><ClipboardCheck :size="13" /> 提交评价并自动闭单</button>
            </div>
          </div>

          <!-- 闭单评价展示 -->
          <div v-if="detail.status === 'CLOSED' && detail.evalLevel" class="panel block ok-box">
            <div class="b-title">客户回访闭单归档结果</div>
            <div style="font-size: 13px">满意度：<strong>{{ detail.evalLevel }}（{{ detail.evalScore }}星）</strong> · 回访人：{{ detail.evaluatorName }} · 归档设备：<span class="mono">{{ detail.equipmentNo }}</span></div>
            <div class="sub" style="margin-top: 4px">{{ detail.evalRemark }}</div>
          </div>

          <!-- 现场跟踪履历 -->
          <div class="panel block">
            <div class="b-title">现场执行跟踪与外供件追溯履历（{{ detail.tracks?.length || 0 }} 条）</div>
            <div v-if="!detail.tracks?.length" class="sub">暂无现场跟踪记录</div>
            <div v-for="t in detail.tracks" :key="t.id" class="track-card">
              <div class="tr-head">
                <strong>{{ t.handlerName }}</strong>
                <span class="mono sub">{{ t.trackTime?.replace('T', ' ').slice(0, 16) }}</span>
              </div>
              <div style="font-size: 12px; margin-top: 4px"><strong>原因：</strong>{{ t.faultReason }}</div>
              <div style="font-size: 12px; margin-top: 2px"><strong>方案：</strong>{{ t.solution }}</div>
              <div v-if="t.replacedParts" class="sub" style="margin-top: 3px">更换件：{{ t.replacedParts }}</div>
              <div v-if="t.externalPart" class="ext-tag">
                <AlertTriangle :size="12" /> 外供零件质量追溯：{{ t.externalVendor }}（{{ t.externalModel || '标准型号' }}）
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 新建售后单弹窗 -->
    <div v-if="showCreateModal" class="modal-backdrop" @click.self="showCreateModal = false">
      <div class="modal-box" style="max-width: 660px">
        <div class="modal-head">
          <h3>售后信息录入及分配（自动带出关联主合同）</h3>
          <button class="btn btn-sm" @click="showCreateModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body grid-2">
          <div class="f-item">
            <label>售后类型 *</label>
            <select v-model="createForm.serviceType" class="select">
              <option value="FAULT">故障处理（可直接派工）</option>
              <option value="INSTALL">安装调试（可直接派工）</option>
              <option value="PAID">有偿售后（可直接派工）</option>
              <option value="WARRANTY">无偿三包（强制触发费用审批）</option>
            </select>
          </div>
          <div class="f-item">
            <label>关联销售主合同（自动带出业主与片区）</label>
            <select class="select" :value="createForm.contractNo" @change="onSelectContract">
              <option value="">-- 选择主合同 --</option>
              <option v-for="c in contracts" :key="c.id" :value="c.contractNo">{{ c.contractNo }} · {{ c.projectName }}</option>
            </select>
          </div>
          <div class="f-item"><label>客户单位 *</label><input v-model="createForm.customerName" class="input" /></div>
          <div class="f-item"><label>所在片区</label><input v-model="createForm.region" class="input" /></div>
          <div class="f-item"><label>售后时间</label><input v-model="createForm.serviceTime" type="date" class="input mono" /></div>
          <div class="f-item" v-if="createForm.serviceType !== 'WARRANTY'">
            <label>直接指派受理人</label>
            <select v-model="createForm.assigneeUsername" class="select">
              <option v-for="s in staffList" :key="s.username" :value="s.username">{{ s.label }}</option>
            </select>
          </div>
          <div class="f-item span-2" v-else>
            <div class="warn-tip">提示：选择“无偿三包”后，系统将锁定派单按钮并自动推送至领导费用审批流，审核通过后方可派工。</div>
          </div>
          <div class="f-item span-2"><label>客户故障/服务请求描述 *</label><textarea v-model="createForm.requestDesc" rows="3" class="textarea"></textarea></div>
          <div class="f-item">
            <label>维修方案附件</label>
            <label class="btn btn-sm"><Upload :size="12" /> {{ createForm.planFileName || '上传维修方案' }}<input type="file" hidden @change="onUploadCreateFile($event, 'plan')" /></label>
          </div>
          <div class="f-item">
            <label>换件清单附件</label>
            <label class="btn btn-sm"><Upload :size="12" /> {{ createForm.partsFileName || '上传换件清单' }}<input type="file" hidden @change="onUploadCreateFile($event, 'parts')" /></label>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showCreateModal = false">取消</button>
          <button class="btn btn-primary" @click="submitCreateOrder">保存并生成售后单</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.as-page { display: flex; flex-direction: column; gap: 16px; }
.stat-6 { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 10px; }
.st { padding: 12px 14px; text-align: left; cursor: pointer; display: flex; flex-direction: column; gap: 4px; font-size: 12px; color: var(--ink-secondary); }
.st strong { font-size: 20px; font-weight: 800; color: var(--ink-primary); }
.st.active { border-color: var(--accent-hydraulic); background: var(--accent-hydraulic-soft); }
.ok-c { color: var(--signal-emerald) !important; }
.warn-c { color: var(--signal-amber) !important; }
.blue-c { color: var(--accent-hydraulic) !important; }
.box { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 250px; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.nowrap { white-space: nowrap; }
.link { cursor: pointer; }
.link:hover { text-decoration: underline; }
.op-row { display: flex; gap: 8px; align-items: center; flex-wrap: wrap; }
.drawer-bg { background: var(--surface-canvas); display: flex; flex-direction: column; gap: 12px; }
.block { padding: 14px 16px; }
.b-title { font-size: 13px; font-weight: 700; display: flex; align-items: center; gap: 6px; margin-bottom: 10px; }
.flow-steps { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; font-size: 11px; color: var(--ink-muted); }
.step { padding: 3px 8px; border-radius: 4px; background: var(--surface-subtle); border: 1px solid var(--border-hairline); }
.step.on { background: var(--accent-hydraulic); color: #fff; border-color: var(--accent-hydraulic); font-weight: 700; }
.warn-box { border-left: 3px solid var(--signal-amber); }
.ok-box { border-left: 3px solid var(--signal-emerald); }
.warn-tip { padding: 8px 12px; border-radius: 6px; background: var(--signal-amber-soft); color: var(--signal-amber); font-size: 12px; font-weight: 600; }
.divider { height: 1px; background: var(--border-hairline); margin: 14px 0; }
.track-card { padding: 10px 12px; border: 1px solid var(--border-hairline); border-radius: 6px; background: var(--surface-subtle); margin-bottom: 8px; }
.tr-head { display: flex; justify-content: space-between; align-items: center; font-size: 12px; }
.ext-tag { display: inline-flex; align-items: center; gap: 5px; margin-top: 6px; padding: 3px 8px; border-radius: 4px; background: var(--signal-crimson-soft); color: var(--signal-crimson); font-size: 11px; font-weight: 600; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.chk-lbl { display: inline-flex; flex-direction: row !important; align-items: center; gap: 6px; cursor: pointer; }
@media (max-width: 1120px) { .stat-6 { grid-template-columns: repeat(3, minmax(0, 1fr)); } }
</style>
