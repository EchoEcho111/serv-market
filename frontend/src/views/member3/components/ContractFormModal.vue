<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createContractApi,
  fetchCustomersApi,
  fetchLockedStagnantApi,
  fetchOpportunitiesApi,
  updateContractApi,
  uploadContractFileApi,
  type ContractDetailDto,
  type ContractItemDto,
  type CustomerOption,
  type OpportunityOption,
  type PaymentStageDto,
  type PerfRatioDto,
  type StagnantItemOption
} from '@/api/member3'
import { useAuthStore } from '@/stores/auth'
import { CheckCircle2, PackagePlus, Plus, Trash2, Upload, X } from 'lucide-vue-next'

const props = defineProps<{
  editContract?: ContractDetailDto | null
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'saved', msg: string): void
}>()

const auth = useAuthStore()
const activeTab = ref<'basic' | 'items' | 'stages'>('basic')
const saving = ref(false)
const uploading = ref(false)
const errMsg = ref('')

const customers = ref<CustomerOption[]>([])
const opportunities = ref<OpportunityOption[]>([])
const stagnantItems = ref<StagnantItemOption[]>([])

const todayStr = new Date().toISOString().slice(0, 10)
const plusDays = (days: number) => new Date(Date.now() + days * 86400000).toISOString().slice(0, 10)

const form = reactive({
  contractNo: props.editContract?.contractNo || `CQPB-2026-${String(Math.floor(100 + Math.random() * 899))}`,
  projectName: props.editContract?.projectName || '',
  oppId: props.editContract?.oppId ?? (null as number | null),
  oppNo: props.editContract?.oppNo || '',
  customerId: props.editContract?.customerId ?? (null as number | null),
  customerName: props.editContract?.customerName || '',
  orderRep: props.editContract?.orderRep || '',
  orderPhone: props.editContract?.orderPhone || '',
  orderAddr: props.editContract?.orderAddr || '',
  orderZip: props.editContract?.orderZip || '400033',
  areaName: props.editContract?.areaName || '西南片区',
  handlerDept: props.editContract?.handlerDept || '销售处',
  handlerName: props.editContract?.handlerName || auth.user?.realName || '刘晓梅',
  handleDate: props.editContract?.handleDate || todayStr,
  totalAmount: Number(props.editContract?.totalAmount || 1000000),
  signDate: props.editContract?.signDate || todayStr,
  scheduleDate: props.editContract?.scheduleDate || plusDays(10),
  deliveryDate: props.editContract?.deliveryDate || plusDays(90),
  destStation: props.editContract?.destStation || '客户工业专线站',
  freightPay: props.editContract?.freightPay || '供方承担',
  payMethod: props.editContract?.payMethod || '分阶段银行电汇/承兑汇票结算',
  attachmentName: props.editContract?.attachmentName || '',
  attachmentStoredName: props.editContract?.attachmentStoredName || '',
  remark: props.editContract?.remark || ''
})

const items = ref<ContractItemDto[]>(
  props.editContract?.items?.length
    ? props.editContract.items.map((i) => ({ ...i }))
    : [
        {
          itemType: '标准产品',
          productModel: 'DG155-67x9',
          productCategory: '单体设备',
          subCategory: '多级离心泵',
          productName: '高压锅炉给水泵',
          quantity: 1,
          unitPrice: 1000000,
          stagnant: false,
          stagnantItemId: null,
          remark: ''
        }
      ]
)

const perfRatios = ref<PerfRatioDto[]>(
  props.editContract?.perfRatios?.length
    ? props.editContract.perfRatios.map((r) => ({ ...r }))
    : [{ leaderName: form.handlerName, areaName: form.areaName, ratioPercent: 100 }]
)

const paymentStages = ref<PaymentStageDto[]>(
  props.editContract?.arPlans?.length
    ? props.editContract.arPlans.map((p) => ({
        stageNo: p.stageNo,
        stageName: p.stageName,
        dueAmount: Number(p.dueAmount),
        dueDate: p.dueDate,
        ownerName: p.ownerName || form.handlerName,
        remark: p.remark || ''
      }))
    : [
        { stageNo: 1, stageName: '预付款(30%)', dueAmount: 300000, dueDate: plusDays(15), ownerName: form.handlerName },
        { stageNo: 2, stageName: '发货验收款(60%)', dueAmount: 600000, dueDate: plusDays(90), ownerName: form.handlerName },
        { stageNo: 3, stageName: '质保金(10%)', dueAmount: 100000, dueDate: plusDays(270), ownerName: form.handlerName }
      ]
)

const ratioSum = computed(() =>
  Number(perfRatios.value.reduce((acc, r) => acc + Number(r.ratioPercent || 0), 0).toFixed(2))
)
const itemsSum = computed(() =>
  Number(items.value.reduce((acc, i) => acc + Number(i.quantity || 0) * Number(i.unitPrice || 0), 0).toFixed(2))
)
const stageSum = computed(() =>
  Number(paymentStages.value.reduce((acc, s) => acc + Number(s.dueAmount || 0), 0).toFixed(2))
)
const stageDiff = computed(() => Number((Number(form.totalAmount || 0) - stageSum.value).toFixed(2)))

function onSelectOpportunity(e: Event) {
  const id = Number((e.target as HTMLSelectElement).value)
  if (!id) {
    form.oppId = null
    form.oppNo = ''
    return
  }
  const opp = opportunities.value.find((o) => o.id === id)
  if (opp) {
    form.oppId = opp.id
    form.oppNo = opp.oppNo
    if (!form.projectName) form.projectName = opp.projectName
    if (opp.areaName) form.areaName = opp.areaName
    if (opp.budgetAmount > 0) form.totalAmount = Number(opp.budgetAmount)
    if (opp.customerId) {
      applyCustomerById(opp.customerId)
    }
  }
}

function applyCustomerById(cid: number) {
  const cust = customers.value.find((c) => c.id === cid)
  if (cust) {
    form.customerId = cust.id
    form.customerName = cust.customerName
    form.orderRep = cust.orderRep
    form.orderPhone = cust.phone
    form.orderAddr = cust.address
    form.areaName = cust.areaName
  }
}

function onSelectCustomer(e: Event) {
  const cid = Number((e.target as HTMLSelectElement).value)
  if (cid) applyCustomerById(cid)
}

function addItem() {
  items.value.push({
    itemType: '标准产品',
    productModel: '',
    productCategory: '单体设备',
    subCategory: '',
    productName: '',
    quantity: 1,
    unitPrice: 0,
    stagnant: false,
    stagnantItemId: null,
    remark: ''
  })
}

function importStagnant(st: StagnantItemOption) {
  if (items.value.some((i) => i.stagnantItemId === st.id)) return
  items.value.push({
    itemType: '降库产品',
    productModel: st.model,
    productCategory: st.productCategory,
    subCategory: st.material,
    productName: st.name,
    quantity: 1,
    unitPrice: Number(st.stagnantPrice),
    stagnant: true,
    stagnantItemId: st.id,
    remark: `图号${st.drawingNo} · 库龄${st.stockAgeDays}天`
  })
}

function syncTotalFromItems() {
  if (itemsSum.value > 0) {
    form.totalAmount = itemsSum.value
  }
}

function applyStageTemplate(ratios: { name: string; pct: number; days: number }[]) {
  const total = Number(form.totalAmount || 0)
  let allocated = 0
  paymentStages.value = ratios.map((r, idx) => {
    const amt = idx === ratios.length - 1 ? Number((total - allocated).toFixed(2)) : Number(((total * r.pct) / 100).toFixed(2))
    allocated += amt
    return {
      stageNo: idx + 1,
      stageName: r.name,
      dueAmount: amt,
      dueDate: plusDays(r.days),
      ownerName: form.handlerName
    }
  })
}

function addStage() {
  paymentStages.value.push({
    stageNo: paymentStages.value.length + 1,
    stageName: `第${paymentStages.value.length + 1}期款`,
    dueAmount: Math.max(0, stageDiff.value),
    dueDate: plusDays(60),
    ownerName: form.handlerName
  })
}

async function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  uploading.value = true
  try {
    const res = await uploadContractFileApi(file)
    form.attachmentName = res.originalName
    form.attachmentStoredName = res.storedName
  } catch (err: unknown) {
    errMsg.value = err instanceof Error ? err.message : '附件上传失败'
  } finally {
    uploading.value = false
  }
}

async function handleSave() {
  errMsg.value = ''
  if (ratioSum.value !== 100) {
    activeTab.value = 'basic'
    errMsg.value = `多负责人业绩占比之和必须为100%，当前为${ratioSum.value}%`
    return
  }
  if (Math.abs(stageDiff.value) > 0.001) {
    activeTab.value = 'stages'
    errMsg.value = `付款阶段应付合计与合同总价相差¥${stageDiff.value}，请调整一致`
    return
  }
  saving.value = true
  try {
    const payload = {
      ...form,
      totalAmount: Number(form.totalAmount),
      items: items.value,
      perfRatios: perfRatios.value,
      paymentStages: paymentStages.value.map((s, idx) => ({ ...s, stageNo: idx + 1 }))
    }
    if (props.editContract) {
      await updateContractApi(props.editContract.id, payload)
      emit('saved', `合同 ${form.contractNo} 已更新并同步应收账计划`)
    } else {
      await createContractApi(payload)
      emit('saved', `合同 ${form.contractNo} 创建成功，已自动生成 ${paymentStages.value.length} 期应收账计划`)
    }
  } catch (err: unknown) {
    errMsg.value = err instanceof Error ? err.message : '保存失败'
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const [cList, oList, sList] = await Promise.all([
    fetchCustomersApi(),
    fetchOpportunitiesApi(),
    fetchLockedStagnantApi()
  ])
  customers.value = cList
  opportunities.value = oList
  stagnantItems.value = sList
})
</script>

<template>
  <div class="modal-backdrop" @click.self="emit('close')">
    <div class="modal-box" style="max-width: 980px">
      <div class="modal-head">
        <div>
          <h3>{{ editContract ? `编辑销售合同 · ${editContract.contractNo}` : '新建销售合同（三页签一体化录入）' }}</h3>
          <div class="sub-hint">对照技术附件图4.3.1-2/3/4：支持关联销售机会、导入降库品、100%业绩占比核验及自动同步应收账计划</div>
        </div>
        <button class="btn btn-sm" @click="emit('close')"><X :size="15" /></button>
      </div>

      <div class="tab-bar">
        <button class="tab-btn" :class="{ active: activeTab === 'basic' }" @click="activeTab = 'basic'">
          <span>1. 合同信息与业绩占比</span>
          <span class="tab-dot" :class="ratioSum === 100 ? 'ok' : 'err'">{{ ratioSum }}%</span>
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'items' }" @click="activeTab = 'items'">
          <span>2. 产品细目（含降库品）</span>
          <span class="tab-dot info">{{ items.length }}项</span>
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'stages' }" @click="activeTab = 'stages'">
          <span>3. 付款阶段（同步应收计划）</span>
          <span class="tab-dot" :class="Math.abs(stageDiff) < 0.01 ? 'ok' : 'err'">
            {{ Math.abs(stageDiff) < 0.01 ? '已配平' : '差' + stageDiff }}
          </span>
        </button>
      </div>

      <div class="modal-body">
        <div v-if="errMsg" class="err-banner">{{ errMsg }}</div>

        <!-- TAB 1: 基本信息 + 附件 + 占比划分 -->
        <div v-show="activeTab === 'basic'" class="tab-pane">
          <div class="grid-4">
            <div class="f-item">
              <label>关联销售机会（成员2）</label>
              <select class="select" :value="form.oppId || ''" @change="onSelectOpportunity">
                <option value="">-- 可选：拉取商机自动填充 --</option>
                <option v-for="o in opportunities" :key="o.id" :value="o.id">
                  {{ o.oppNo }} · {{ o.oppName }}
                </option>
              </select>
            </div>
            <div class="f-item">
              <label>合同号 *</label>
              <input v-model="form.contractNo" class="input mono" required />
            </div>
            <div class="f-item">
              <label>合同总价(元) *</label>
              <input v-model.number="form.totalAmount" type="number" step="0.01" class="input mono" required />
            </div>
            <div class="f-item">
              <label>签订日期</label>
              <input v-model="form.signDate" type="date" class="input mono" />
            </div>

            <div class="f-item span-2">
              <label>项目名称 *</label>
              <input v-model="form.projectName" class="input" placeholder="如：川维二期高压给水泵成套改造" required />
            </div>
            <div class="f-item">
              <label>排产日期</label>
              <input v-model="form.scheduleDate" type="date" class="input mono" />
            </div>
            <div class="f-item">
              <label>交货日期</label>
              <input v-model="form.deliveryDate" type="date" class="input mono" />
            </div>

            <div class="f-item span-2">
              <label>订货单位（成员1正式客户档案）*</label>
              <select class="select" :value="form.customerId || ''" @change="onSelectCustomer">
                <option value="">-- 选择正式订货单位 --</option>
                <option v-for="c in customers" :key="c.id" :value="c.id">
                  {{ c.customerCode }} · {{ c.customerName }}（{{ c.areaName }}）
                </option>
              </select>
            </div>
            <div class="f-item">
              <label>订货片区 *</label>
              <select v-model="form.areaName" class="select">
                <option>西南片区</option>
                <option>华东片区</option>
                <option>华北片区</option>
                <option>华南片区</option>
                <option>海外片区</option>
              </select>
            </div>
            <div class="f-item">
              <label>经办部门 *</label>
              <select v-model="form.handlerDept" class="select">
                <option>销售处</option>
                <option>成套处</option>
                <option>外贸处</option>
              </select>
            </div>

            <div class="f-item">
              <label>订货代表</label>
              <input v-model="form.orderRep" class="input" />
            </div>
            <div class="f-item">
              <label>订货电话</label>
              <input v-model="form.orderPhone" class="input mono" />
            </div>
            <div class="f-item">
              <label>货物到站</label>
              <input v-model="form.destStation" class="input" />
            </div>
            <div class="f-item">
              <label>运费支付</label>
              <input v-model="form.freightPay" class="input" />
            </div>

            <div class="f-item span-2">
              <label>付款方式说明</label>
              <input v-model="form.payMethod" class="input" />
            </div>
            <div class="f-item span-2">
              <label>合同正式附件（PDF/Word/扫描件）</label>
              <div class="upload-row">
                <label class="btn btn-sm">
                  <Upload :size="13" />
                  <span>{{ uploading ? '上传中...' : '选择并上传附件' }}</span>
                  <input type="file" hidden @change="onFileChange" />
                </label>
                <span class="file-name mono">{{ form.attachmentName || '尚未上传附件' }}</span>
              </div>
            </div>
          </div>

          <div class="sub-section">
            <div class="sub-head">
              <div>
                <strong>负责人片区业绩占比划分</strong>
                <span class="ratio-pill mono" :class="ratioSum === 100 ? 'ok' : 'err'">
                  当前合计 {{ ratioSum }}% / 100%
                </span>
              </div>
              <button type="button" class="btn btn-sm" @click="perfRatios.push({ leaderName: '', areaName: form.areaName, ratioPercent: Math.max(0, 100 - ratioSum) })">
                <Plus :size="13" /> 添加负责人
              </button>
            </div>
            <table class="data-table compact">
              <thead>
                <tr>
                  <th>负责人</th>
                  <th>所属片区</th>
                  <th style="width: 140px">占比划分(%)</th>
                  <th style="width: 60px">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(r, idx) in perfRatios" :key="idx">
                  <td><input v-model="r.leaderName" class="input full" placeholder="姓名" /></td>
                  <td><input v-model="r.areaName" class="input full" /></td>
                  <td><input v-model.number="r.ratioPercent" type="number" step="0.01" class="input full mono" /></td>
                  <td>
                    <button v-if="perfRatios.length > 1" type="button" class="btn btn-sm" @click="perfRatios.splice(idx, 1)">
                      <Trash2 :size="13" />
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <!-- TAB 2: 产品细目 + 降库品一键导入 -->
        <div v-show="activeTab === 'items'" class="tab-pane">
          <div v-if="stagnantItems.length" class="stagnant-drawer">
            <div class="stag-head">
              <PackagePlus :size="15" />
              <strong>成员2已降库锁定产品（点击一键纳入本合同细目）</strong>
            </div>
            <div class="stag-list">
              <button
                v-for="st in stagnantItems"
                :key="st.id"
                type="button"
                class="stag-chip"
                @click="importStagnant(st)"
              >
                <span class="badge badge-warn">降库</span>
                <span>{{ st.name }} ({{ st.model }})</span>
                <span class="mono">¥{{ Number(st.stagnantPrice).toLocaleString() }}</span>
              </button>
            </div>
          </div>

          <div class="sub-head" style="margin-top: 12px">
            <div>
              <strong>合同产品细目表</strong>
              <span class="mono sum-tag">细目汇总：¥{{ itemsSum.toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</span>
              <button type="button" class="btn btn-sm btn-ghost" @click="syncTotalFromItems">同步至合同总价</button>
            </div>
            <button type="button" class="btn btn-sm" @click="addItem"><Plus :size="13" /> 添加产品行</button>
          </div>

          <table class="data-table compact">
            <thead>
              <tr>
                <th style="width: 72px">类型</th>
                <th style="width: 120px">产品型号</th>
                <th style="width: 118px">产品类型</th>
                <th>产品名称</th>
                <th style="width: 75px">数量</th>
                <th style="width: 120px">单价(元)</th>
                <th>备注</th>
                <th style="width: 50px"></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(it, idx) in items" :key="idx">
                <td>
                  <span class="badge" :class="it.stagnant ? 'badge-warn' : 'badge-neutral'">
                    {{ it.stagnant ? '降库' : '标准' }}
                  </span>
                </td>
                <td><input v-model="it.productModel" class="input full mono" placeholder="型号" /></td>
                <td>
                  <select v-model="it.productCategory" class="select full">
                    <option>单体设备</option>
                    <option>设备成套</option>
                    <option>备品备件</option>
                  </select>
                </td>
                <td><input v-model="it.productName" class="input full" placeholder="名称" /></td>
                <td><input v-model.number="it.quantity" type="number" min="1" class="input full mono" /></td>
                <td><input v-model.number="it.unitPrice" type="number" step="0.01" class="input full mono" /></td>
                <td><input v-model="it.remark" class="input full" /></td>
                <td>
                  <button v-if="items.length > 1" type="button" class="btn btn-sm" @click="items.splice(idx, 1)">
                    <Trash2 :size="13" />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- TAB 3: 付款阶段（同步应收计划） -->
        <div v-show="activeTab === 'stages'" class="tab-pane">
          <div class="stage-banner">
            <div class="stage-summary">
              <span>合同总价：<strong class="mono">¥{{ Number(form.totalAmount).toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</strong></span>
              <span>阶段合计：<strong class="mono">¥{{ stageSum.toLocaleString('zh-CN', { minimumFractionDigits: 2 }) }}</strong></span>
              <span :class="Math.abs(stageDiff) < 0.01 ? 'ok-txt' : 'err-txt'">
                <CheckCircle2 v-if="Math.abs(stageDiff) < 0.01" :size="14" style="vertical-align: -2px" />
                {{ Math.abs(stageDiff) < 0.01 ? '金额已精确配平' : `未分配差额：¥${stageDiff.toLocaleString()}` }}
              </span>
            </div>
            <div class="tpl-btns">
              <button
                type="button"
                class="btn btn-sm"
                @click="applyStageTemplate([
                  { name: '预付款(30%)', pct: 30, days: 15 },
                  { name: '进度款(30%)', pct: 30, days: 60 },
                  { name: '发货验收款(30%)', pct: 30, days: 100 },
                  { name: '质保金(10%)', pct: 10, days: 280 }
                ])"
              >
                快捷3-3-3-1拆分
              </button>
              <button
                type="button"
                class="btn btn-sm"
                @click="applyStageTemplate([
                  { name: '首付款(50%)', pct: 50, days: 10 },
                  { name: '发货款(40%)', pct: 40, days: 80 },
                  { name: '质保金(10%)', pct: 10, days: 260 }
                ])"
              >
                快捷5-4-1拆分
              </button>
              <button type="button" class="btn btn-sm btn-primary" @click="addStage">
                <Plus :size="13" /> 添加付款阶段
              </button>
            </div>
          </div>

          <table class="data-table compact">
            <thead>
              <tr>
                <th style="width: 60px">期次</th>
                <th>付款阶段名称</th>
                <th style="width: 150px">应付金额(元)</th>
                <th style="width: 150px">计划应付日期</th>
                <th style="width: 110px">催款责任人</th>
                <th>备注</th>
                <th style="width: 50px"></th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(s, idx) in paymentStages" :key="idx">
                <td class="mono">第{{ idx + 1 }}期</td>
                <td><input v-model="s.stageName" class="input full" /></td>
                <td><input v-model.number="s.dueAmount" type="number" step="0.01" class="input full mono" /></td>
                <td><input v-model="s.dueDate" type="date" class="input full mono" /></td>
                <td><input v-model="s.ownerName" class="input full" /></td>
                <td><input v-model="s.remark" class="input full" /></td>
                <td>
                  <button v-if="paymentStages.length > 1" type="button" class="btn btn-sm" @click="paymentStages.splice(idx, 1)">
                    <Trash2 :size="13" />
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <div class="modal-foot">
        <button type="button" class="btn" @click="emit('close')">取消</button>
        <button type="button" class="btn btn-primary" :disabled="saving" @click="handleSave">
          {{ saving ? '正在事务保存...' : editContract ? '保存修改并同步应收计划' : '保存合同并生成应收计划' }}
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.sub-hint { font-size: 12px; color: var(--ink-muted); margin-top: 2px; }
.tab-bar { display: flex; gap: 4px; padding: 10px 22px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); }
.tab-btn { display: inline-flex; align-items: center; gap: 8px; padding: 9px 14px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-dot { font-size: 11px; padding: 1px 6px; border-radius: 99px; font-family: var(--font-mono); }
.tab-dot.ok { background: var(--signal-emerald-soft); color: var(--signal-emerald); }
.tab-dot.err { background: var(--signal-crimson-soft); color: var(--signal-crimson); }
.tab-dot.info { background: var(--accent-hydraulic-soft); color: var(--accent-hydraulic); }
.err-banner { margin-bottom: 14px; padding: 10px 14px; border-radius: 6px; background: var(--signal-crimson-soft); color: var(--signal-crimson); font-size: 13px; font-weight: 600; }
.grid-4 { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.upload-row { display: flex; align-items: center; gap: 10px; }
.file-name { font-size: 12px; color: var(--ink-secondary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sub-section { margin-top: 18px; padding-top: 14px; border-top: 1px solid var(--border-hairline); }
.sub-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; gap: 10px; }
.ratio-pill { margin-left: 10px; font-size: 12px; padding: 2px 8px; border-radius: 99px; }
.ratio-pill.ok { background: var(--signal-emerald-soft); color: var(--signal-emerald); }
.ratio-pill.err { background: var(--signal-crimson-soft); color: var(--signal-crimson); }
.sum-tag { margin-left: 12px; font-size: 12px; color: var(--accent-hydraulic); font-weight: 700; }
.compact td, .compact th { padding: 7px 8px; }
.full { width: 100%; }
.stagnant-drawer { padding: 12px 14px; border-radius: 6px; background: #fffaf2; border: 1px solid #f0d7b5; }
.stag-head { display: flex; align-items: center; gap: 6px; color: var(--signal-amber); font-size: 13px; margin-bottom: 8px; }
.stag-list { display: flex; flex-wrap: wrap; gap: 8px; }
.stag-chip { display: inline-flex; align-items: center; gap: 8px; padding: 6px 10px; border-radius: 6px; border: 1px solid #e6c69c; background: #fff; cursor: pointer; font-size: 12px; }
.stag-chip:hover { border-color: var(--accent-brass); background: #fff6e8; }
.stage-banner { display: flex; align-items: center; justify-content: space-between; flex-wrap: wrap; gap: 10px; padding: 12px 14px; background: var(--surface-subtle); border: 1px solid var(--border-hairline); border-radius: 6px; margin-bottom: 12px; }
.stage-summary { display: flex; gap: 18px; font-size: 13px; flex-wrap: wrap; }
.ok-txt { color: var(--signal-emerald); font-weight: 700; }
.err-txt { color: var(--signal-crimson); font-weight: 700; }
.tpl-btns { display: flex; gap: 8px; flex-wrap: wrap; }
</style>
