<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  consumeStagnantPartApi,
  createReturnPumpApi,
  getPumpDetailApi,
  listAfterSalesContractsApi,
  recommendStagnantPartsApi,
  searchReturnPumpsApi,
  type EquipmentRow,
  type ReturnPumpRow
} from '@/api/member4'
import { CheckCircle2, FileSearch, PackageCheck, Plus, Search, Wrench, X } from 'lucide-vue-next'

const activeTab = ref<'return' | 'detail' | 'reduce'>('return')
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

// 4.6.2/4.6.3 返厂泵与维修进度
const rpFilter = reactive({ keyword: '', repairType: 'ALL' })
const returnPumps = ref<ReturnPumpRow[]>([])
const showRpModal = ref(false)
const rpForm = reactive({
  contractNo: 'CQPB-2026-001',
  contractName: '',
  customerName: '',
  pumpName: '',
  pumpModel: '',
  repairType: '三包',
  planInfo: '',
  progressStage: '拆解检测',
  progressPercent: 30
})

// 4.6.5 维修泵合同配置透视
const contracts = ref<Array<{ id: number; contractNo: string; projectName: string; customerName: string }>>([])
const selectedContractNo = ref('CQPB-2026-001')
const pumpDetail = ref<{
  contractNo: string
  projectName: string
  customerName: string
  areaName: string
  totalAmount: number
  paidAmount: number
  payMethod?: string
  signDate?: string
  deliveryDate?: string
  items: Array<{ id: number; productCode: string; productName: string; productCategory: string; modelType: string; quantity: number; unitPrice: number; stagnant: boolean }>
  payments: Array<{ arNo: string; stageName: string; dueAmount: number; paidAmount: number; dueDate: string; arStatus: string }>
  equipments: EquipmentRow[]
} | null>(null)

// 4.6.6 质保外呆滞零件替代推荐
const partKeyword = ref('')
const outOfWarranty = ref(true)
const stagnantParts = ref<Array<{
  id: number
  drawingNo: string
  name: string
  model: string
  productCategory: string
  material: string
  stockAgeDays: number
  stagnantPrice: number
  status: string
  recommendedReason: string
  expectedArrivalDays: number
}>>([])

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3600)
}

function fmtMoney(v?: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadReturnPumps() {
  returnPumps.value = await searchReturnPumpsApi({ keyword: rpFilter.keyword || undefined, repairType: rpFilter.repairType })
}

async function saveReturnPump() {
  try {
    await createReturnPumpApi({ ...rpForm })
    showRpModal.value = false
    notify('返厂泵与维修进度台账已新增')
    await loadReturnPumps()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function loadPumpDetail() {
  if (!selectedContractNo.value) return
  pumpDetail.value = await getPumpDetailApi(selectedContractNo.value)
}

async function loadStagnantParts() {
  stagnantParts.value = await recommendStagnantPartsApi({
    keyword: partKeyword.value || undefined,
    outOfWarranty: outOfWarranty.value
  })
}

async function handleConsume(id: number, drawingNo: string) {
  if (!confirm(`确认领用呆滞替代零件【${drawingNo}】并同步核销呆滞库存吗？`)) return
  try {
    await consumeStagnantPartApi(id, selectedContractNo.value)
    notify(`呆滞零件 ${drawingNo} 领用核销成功！`)
    await loadStagnantParts()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '核销失败', 'err')
  }
}

onMounted(async () => {
  contracts.value = await listAfterSalesContractsApi()
  if (contracts.value.length) {
    selectedContractNo.value = contracts.value[0].contractNo
    rpForm.contractNo = contracts.value[0].contractNo
    rpForm.contractName = contracts.value[0].projectName
    rpForm.customerName = contracts.value[0].customerName
  }
  await Promise.all([loadReturnPumps(), loadPumpDetail(), loadStagnantParts()])
})
</script>

<template>
  <div class="rep-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <section class="panel main-box">
      <div class="tabs-bar">
        <button class="tab-btn" :class="{ active: activeTab === 'return' }" @click="activeTab = 'return'">
          <Wrench :size="14" /> 返厂泵与维修进度查询（{{ returnPumps.length }}）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'detail' }" @click="activeTab = 'detail'">
          <FileSearch :size="14" /> 维修泵合同配置与付款透视
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'reduce' }" @click="activeTab = 'reduce'">
          <PackageCheck :size="14" /> 质保外售后零件呆滞降库推荐（{{ stagnantParts.length }}）
        </button>
      </div>

      <!-- TAB 1: 返厂泵与维修进度 -->
      <div v-show="activeTab === 'return'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <div class="search-box">
              <Search :size="14" class="s-ic" />
              <input v-model="rpFilter.keyword" class="input s-inp" placeholder="搜索合同号 / 返厂泵名 / 型号" @keyup.enter="loadReturnPumps" />
            </div>
            <select v-model="rpFilter.repairType" class="select" @change="loadReturnPumps">
              <option value="ALL">全部合同类型</option>
              <option value="三包">三包返厂</option>
              <option value="有偿">有偿大修</option>
            </select>
            <button class="btn" @click="loadReturnPumps">查询</button>
          </div>
          <button class="btn btn-primary" @click="showRpModal = true"><Plus :size="14" /> 登记返厂泵</button>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th style="min-width: 130px">合同编号 / 类型</th>
                <th>返厂泵名称 / 型号</th>
                <th>运行部计划与排产节点</th>
                <th style="min-width: 150px">当前维修进度</th>
                <th>拆解报告 / 换件清单</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="rp in returnPumps" :key="rp.id">
                <td class="nowrap">
                  <div class="mono bold blue-c">{{ rp.contractNo }}</div>
                  <span class="badge" :class="rp.repairType === '三包' ? 'badge-warn' : 'badge-info'">{{ rp.repairType }}</span>
                </td>
                <td>
                  <div class="bold">{{ rp.pumpName }}</div>
                  <div class="sub mono">{{ rp.pumpModel }} · 返厂 {{ rp.returnTime }}</div>
                  <div class="sub">{{ rp.customerName }}</div>
                </td>
                <td style="font-size: 12px">
                  <div>{{ rp.planInfo || '-' }}</div>
                  <div class="sub mono">扣套 {{ rp.assemblyTime || '-' }} · 预计发货 {{ rp.expectedShipTime || '-' }}</div>
                </td>
                <td>
                  <div class="prog-top">
                    <span class="badge badge-info">{{ rp.progressStage }}</span>
                    <strong class="mono">{{ rp.progressPercent }}%</strong>
                  </div>
                  <div class="prog-track"><div class="prog-fill" :style="{ width: rp.progressPercent + '%' }"></div></div>
                </td>
                <td class="sub">
                  <div v-if="rp.teardownFileName">📄 {{ rp.teardownFileName }}</div>
                  <div v-if="rp.partsFileName">📦 {{ rp.partsFileName }}</div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: 4.6.5 维修泵合同配置透视 -->
      <div v-show="activeTab === 'detail'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <label class="bold" style="font-size: 13px">选择关联成员3主合同：</label>
            <select v-model="selectedContractNo" class="select" @change="loadPumpDetail">
              <option v-for="c in contracts" :key="c.id" :value="c.contractNo">{{ c.contractNo }} · {{ c.projectName }}</option>
            </select>
            <button class="btn btn-primary" @click="loadPumpDetail">穿透查询合同配置</button>
          </div>
        </div>

        <template v-if="pumpDetail">
          <div class="kpi-4" style="margin-bottom: 14px">
            <div class="panel kpi"><span>业主单位</span><strong>{{ pumpDetail.customerName }}</strong></div>
            <div class="panel kpi"><span>合同总额 / 已回款</span><strong class="mono">{{ fmtMoney(pumpDetail.totalAmount) }} / <span class="ok-c">{{ fmtMoney(pumpDetail.paidAmount) }}</span></strong></div>
            <div class="panel kpi"><span>签约 / 交货日期</span><strong class="mono">{{ pumpDetail.signDate || '-' }} / {{ pumpDetail.deliveryDate || '-' }}</strong></div>
            <div class="panel kpi"><span>关联4S在册设备</span><strong class="mono blue-c">{{ pumpDetail.equipments.length }} 台/套</strong></div>
          </div>

          <div class="sec-t">① 合同产品明细配置（实时关联销售合同）</div>
          <div class="table-wrap" style="margin-bottom: 14px">
            <table class="data-table">
              <thead><tr><th>型号编码</th><th>产品名称</th><th>大类 / 子类</th><th>数量</th><th>单价</th><th>来源</th></tr></thead>
              <tbody>
                <tr v-for="it in pumpDetail.items" :key="it.id">
                  <td class="mono bold nowrap">{{ it.productCode }}</td>
                  <td class="bold">{{ it.productName }}</td>
                  <td class="nowrap">{{ it.productCategory }} · {{ it.modelType }}</td>
                  <td class="mono">{{ it.quantity }}</td>
                  <td class="mono">{{ fmtMoney(it.unitPrice) }}</td>
                  <td class="nowrap"><span class="badge" :class="it.stagnant ? 'badge-warn' : 'badge-neutral'">{{ it.stagnant ? '呆滞降库品' : '标准排产' }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="sec-t">② 合同应收与付款履约情况（辅助判断售后费用策略）</div>
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>应收单号</th><th>期次</th><th>应收金额</th><th>已收金额</th><th>到期日</th><th>状态</th></tr></thead>
              <tbody>
                <tr v-for="p in pumpDetail.payments" :key="p.arNo">
                  <td class="mono nowrap">{{ p.arNo }}</td>
                  <td class="bold">{{ p.stageName }}</td>
                  <td class="mono">{{ fmtMoney(p.dueAmount) }}</td>
                  <td class="mono ok-c">{{ fmtMoney(p.paidAmount) }}</td>
                  <td class="mono nowrap">{{ p.dueDate }}</td>
                  <td class="nowrap"><span class="badge" :class="p.arStatus === 'PAID' ? 'badge-ok' : p.arStatus === 'OVERDUE' ? 'badge-danger' : 'badge-warn'">{{ p.arStatus }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </template>
      </div>

      <!-- TAB 3: 4.6.6 质保外零件呆滞库替代推荐 -->
      <div v-show="activeTab === 'reduce'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <input v-model="partKeyword" class="input" style="width: 240px" placeholder="搜索所需零件图号 / 型号 / 材质" @keyup.enter="loadStagnantParts" />
            <label class="chk-lbl"><input v-model="outOfWarranty" type="checkbox" @change="loadStagnantParts" /> 质保期外（优先推荐呆滞库存替代降本）</label>
            <button class="btn btn-primary" @click="loadStagnantParts">匹配推荐替代件</button>
          </div>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>图号 / 名称型号</th>
                <th>材质 / 库龄</th>
                <th>呆滞特价</th>
                <th>预计到货 / 推荐理由</th>
                <th style="width: 150px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!stagnantParts.length"><td colspan="5" class="empty">当前无可领用的呆滞替代零件</td></tr>
              <tr v-for="sp in stagnantParts" :key="sp.id">
                <td class="nowrap">
                  <div class="mono bold blue-c">{{ sp.drawingNo }}</div>
                  <div class="bold">{{ sp.name }}</div>
                  <div class="sub mono">{{ sp.model }} · {{ sp.productCategory }}</div>
                </td>
                <td class="nowrap">
                  <div>{{ sp.material }}</div>
                  <div class="sub mono">库龄 {{ sp.stockAgeDays }} 天</div>
                </td>
                <td class="mono bold ok-c nowrap">{{ fmtMoney(sp.stagnantPrice) }}</td>
                <td style="font-size: 12px">
                  <span class="badge badge-ok">预计 {{ sp.expectedArrivalDays }} 天到货</span>
                  <div class="sub" style="margin-top: 3px">{{ sp.recommendedReason }}</div>
                </td>
                <td class="nowrap">
                  <button class="btn btn-sm btn-primary" @click="handleConsume(sp.id, sp.drawingNo)">
                    <CheckCircle2 :size="13" /> 领用核销降库
                  </button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <!-- 登记返厂泵弹窗 -->
    <div v-if="showRpModal" class="modal-backdrop" @click.self="showRpModal = false">
      <div class="modal-box" style="max-width: 560px">
        <div class="modal-head"><h3>登记返厂泵与维修排产</h3><button class="btn btn-sm" @click="showRpModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item"><label>合同编号 *</label><input v-model="rpForm.contractNo" class="input mono" /></div>
          <div class="f-item"><label>维修类型</label><select v-model="rpForm.repairType" class="select"><option>三包</option><option>有偿</option></select></div>
          <div class="f-item"><label>合同名称 *</label><input v-model="rpForm.contractName" class="input" /></div>
          <div class="f-item"><label>客户名称 *</label><input v-model="rpForm.customerName" class="input" /></div>
          <div class="f-item"><label>返厂泵名称 *</label><input v-model="rpForm.pumpName" class="input" /></div>
          <div class="f-item"><label>泵型号 *</label><input v-model="rpForm.pumpModel" class="input mono" /></div>
          <div class="f-item span-2"><label>运行部计划说明</label><input v-model="rpForm.planInfo" class="input" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showRpModal = false">取消</button><button class="btn btn-primary" @click="saveReturnPump">保存登记</button></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.rep-page { display: flex; flex-direction: column; gap: 16px; }
.main-box { overflow: hidden; }
.tabs-bar { display: flex; gap: 4px; padding: 10px 18px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); }
.tab-btn { display: inline-flex; align-items: center; gap: 6px; padding: 10px 16px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-body { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 240px; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.blue-c { color: var(--accent-hydraulic); }
.ok-c { color: var(--signal-emerald); }
.nowrap { white-space: nowrap; }
.prog-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 5px; font-size: 12px; }
.prog-track { height: 7px; border-radius: 99px; background: var(--surface-subtle); overflow: hidden; }
.prog-fill { height: 100%; background: var(--accent-hydraulic); }
.kpi-4 { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
.kpi { padding: 12px 14px; display: flex; flex-direction: column; gap: 4px; font-size: 11px; color: var(--ink-muted); }
.kpi strong { font-size: 14px; color: var(--ink-primary); }
.sec-t { font-size: 13px; font-weight: 700; margin-bottom: 8px; }
.chk-lbl { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; color: var(--ink-secondary); cursor: pointer; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.empty { text-align: center; padding: 24px; color: var(--ink-muted); }
</style>
