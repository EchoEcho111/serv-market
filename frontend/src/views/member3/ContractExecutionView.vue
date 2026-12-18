<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  getContractDetailApi,
  searchContractsApi,
  updateExecProgressApi,
  type ContractSummaryDto,
  type ExecLogDto
} from '@/api/member3'
import { CheckCircle2, Clock, History, SlidersHorizontal, Truck, X } from 'lucide-vue-next'

const contracts = ref<ContractSummaryDto[]>([])
const loading = ref(true)
const selectedContract = ref<ContractSummaryDto | null>(null)
const logs = ref<ExecLogDto[]>([])
const showUpdateModal = ref(false)
const saving = ref(false)
const toast = ref('')

const stageOptions = ['未开始', '进行中', '已完成']
const purchaseOptions = ['未开始', '采购中', '已完成']
const manufactureOptions = ['未开始', '加工中', '已完成']
const assemblyOptions = ['未开始', '装配中', '已完成']

const editForm = reactive({
  designStatus: '未开始',
  purchaseStatus: '未开始',
  productionStatus: '未开始',
  manufactureStatus: '未开始',
  assemblyStatus: '未开始',
  shipStatus: '未发货',
  milestoneNote: ''
})

function stageClass(val?: string) {
  if (val === '已完成') return 'st-done'
  if (val && val.includes('中')) return 'st-active'
  return 'st-idle'
}

async function loadAll() {
  loading.value = true
  try {
    const res = await searchContractsApi({ approvalStatus: 'ALL' })
    contracts.value = res.records
  } finally {
    loading.value = false
  }
}

async function openUpdate(c: ContractSummaryDto) {
  selectedContract.value = c
  const ep = c.execProgress
  editForm.designStatus = ep?.designStatus || '未开始'
  editForm.purchaseStatus = ep?.purchaseStatus || '未开始'
  editForm.productionStatus = ep?.productionStatus || '未开始'
  editForm.manufactureStatus = ep?.manufactureStatus || '未开始'
  editForm.assemblyStatus = ep?.assemblyStatus || '未开始'
  editForm.shipStatus = ep?.shipStatus || '未发货'
  editForm.milestoneNote = ''
  const detail = await getContractDetailApi(c.id)
  logs.value = detail.execLogs || []
  showUpdateModal.value = true
}

async function handleSave() {
  if (!selectedContract.value) return
  saving.value = true
  try {
    const res = await updateExecProgressApi(selectedContract.value.id, { ...editForm })
    logs.value = res.execLogs
    toast.value = `合同 ${selectedContract.value.contractNo} 执行动态已同步更新（综合进度 ${res.execProgress.overallPercent}%）`
    setTimeout(() => (toast.value = ''), 3000)
    await loadAll()
    showUpdateModal.value = false
  } finally {
    saving.value = false
  }
}

onMounted(loadAll)
</script>

<template>
  <div class="exec-page">
    <div v-if="toast" class="toast-bar toast-ok">{{ toast }}</div>

    <section class="panel head-strip">
      <div>
        <div class="eyebrow mono">MANUFACTURING EXECUTION TELEMETRY</div>
        <h2>合同生产执行动态全景监控</h2>
        <p>实时追踪各销售合同在设计、采购、生产、制造、装配及发运全链路履约进度，支持ERP进度同步回写与里程碑审计留痕。</p>
      </div>
      <div class="legend">
        <span class="leg-item"><i class="lg-dot done"></i>已完成</span>
        <span class="leg-item"><i class="lg-dot active"></i>进行中</span>
        <span class="leg-item"><i class="lg-dot idle"></i>未开始</span>
      </div>
    </section>

    <div v-if="loading" class="panel empty">正在加载合同执行动态...</div>

    <section v-else class="cards">
      <article v-for="c in contracts" :key="c.id" class="panel exec-card">
        <div class="card-head">
          <div>
            <div class="no-row">
              <span class="mono con-no">{{ c.contractNo }}</span>
              <span class="badge" :class="c.execProgress?.shipStatus === '已发货' ? 'badge-ok' : 'badge-info'">
                <Truck :size="12" /> {{ c.execProgress?.shipStatus || '未发货' }}
              </span>
              <span class="badge badge-neutral">{{ c.areaName }} · {{ c.handlerDept }}</span>
            </div>
            <h3>{{ c.projectName }}</h3>
            <div class="cust-sub">{{ c.customerName }} · 计划交货日期：<span class="mono">{{ c.deliveryDate || '-' }}</span></div>
          </div>
          <div class="right-kpi">
            <div class="pct mono">{{ c.execProgress?.overallPercent ?? 0 }}%</div>
            <button class="btn btn-sm btn-primary" @click="openUpdate(c)">
              <SlidersHorizontal :size="13" /> 更新进度 / 履历
            </button>
          </div>
        </div>

        <div class="pipeline-track">
          <div class="stage-node" :class="stageClass(c.execProgress?.designStatus)">
            <div class="sn-step mono">01</div>
            <div class="sn-name">设计进度</div>
            <div class="sn-val">{{ c.execProgress?.designStatus || '未开始' }}</div>
          </div>
          <div class="stage-node" :class="stageClass(c.execProgress?.purchaseStatus)">
            <div class="sn-step mono">02</div>
            <div class="sn-name">采购进度</div>
            <div class="sn-val">{{ c.execProgress?.purchaseStatus || '未开始' }}</div>
          </div>
          <div class="stage-node" :class="stageClass(c.execProgress?.productionStatus)">
            <div class="sn-step mono">03</div>
            <div class="sn-name">生产进度</div>
            <div class="sn-val">{{ c.execProgress?.productionStatus || '未开始' }}</div>
          </div>
          <div class="stage-node" :class="stageClass(c.execProgress?.manufactureStatus)">
            <div class="sn-step mono">04</div>
            <div class="sn-name">制造进度</div>
            <div class="sn-val">{{ c.execProgress?.manufactureStatus || '未开始' }}</div>
          </div>
          <div class="stage-node" :class="stageClass(c.execProgress?.assemblyStatus)">
            <div class="sn-step mono">05</div>
            <div class="sn-name">装配进度</div>
            <div class="sn-val">{{ c.execProgress?.assemblyStatus || '未开始' }}</div>
          </div>
        </div>

        <div class="note-bar">
          <CheckCircle2 v-if="(c.execProgress?.overallPercent || 0) === 100" :size="14" class="ic-ok" />
          <Clock v-else :size="14" class="ic-clk" />
          <span>最新里程碑备注：{{ c.execProgress?.milestoneNote || '暂无生产里程碑说明' }}</span>
        </div>
      </article>
    </section>

    <!-- 更新进度与变更日志弹窗 -->
    <Transition name="apple-modal">
      <div v-if="showUpdateModal && selectedContract" class="modal-backdrop" @click.self="showUpdateModal = false">
      <div class="modal-box" style="max-width: 720px">
        <div class="modal-head">
          <div>
            <h3>更新生产执行动态 · {{ selectedContract.contractNo }}</h3>
            <div class="cust-sub">{{ selectedContract.projectName }}</div>
          </div>
          <button class="btn btn-sm" @click="showUpdateModal = false"><X :size="15" /></button>
        </div>

        <div class="modal-body">
          <div class="grid-3">
            <div class="f-item">
              <label>01 设计进度</label>
              <select v-model="editForm.designStatus" class="select">
                <option v-for="o in stageOptions" :key="o">{{ o }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>02 采购进度</label>
              <select v-model="editForm.purchaseStatus" class="select">
                <option v-for="o in purchaseOptions" :key="o">{{ o }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>03 生产进度</label>
              <select v-model="editForm.productionStatus" class="select">
                <option v-for="o in stageOptions" :key="o">{{ o }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>04 制造进度</label>
              <select v-model="editForm.manufactureStatus" class="select">
                <option v-for="o in manufactureOptions" :key="o">{{ o }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>05 装配进度</label>
              <select v-model="editForm.assemblyStatus" class="select">
                <option v-for="o in assemblyOptions" :key="o">{{ o }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>发运交付状态</label>
              <select v-model="editForm.shipStatus" class="select">
                <option>未发货</option>
                <option>部分发货</option>
                <option>已发货</option>
              </select>
            </div>
          </div>

          <div class="f-item" style="margin-top: 12px">
            <label>本次里程碑变更说明</label>
            <input v-model="editForm.milestoneNote" class="input" placeholder="如：水压试验与动平衡检验通过，进入整机装箱发运" />
          </div>

          <div class="log-section">
            <div class="log-head"><History :size="14" /> 历史执行变更时间轴（{{ logs.length }}条）</div>
            <div v-if="logs.length === 0" class="log-empty">暂无历史变更记录</div>
            <div v-for="lg in logs" :key="lg.id" class="log-item">
              <div class="log-top">
                <strong>{{ lg.operatorName }}</strong>
                <span class="badge badge-info mono">综合 {{ lg.overallPercent }}%</span>
                <span class="mono log-time">{{ lg.createdAt?.replace('T', ' ').slice(0, 16) }}</span>
              </div>
              <div class="log-snap mono">{{ lg.stageSnapshot }}</div>
              <div class="log-note">{{ lg.milestoneNote }}</div>
            </div>
          </div>
        </div>

        <div class="modal-foot">
          <button class="btn" @click="showUpdateModal = false">取消</button>
          <button class="btn btn-primary" :disabled="saving" @click="handleSave">
            {{ saving ? '保存中...' : '保存进度并记录日志' }}
          </button>
        </div>
      </div>
    </div>
    </Transition>
  </div>
</template>

<style scoped>
.exec-page { display: flex; flex-direction: column; gap: 16px; }
.head-strip { padding: 18px 22px; display: flex; align-items: center; justify-content: space-between; gap: 16px; flex-wrap: wrap; }
.eyebrow { font-size: 11px; font-weight: 700; color: var(--accent-hydraulic); letter-spacing: 0.08em; }
.head-strip h2 { margin: 4px 0; font-size: 18px; }
.head-strip p { margin: 0; font-size: 13px; color: var(--ink-secondary); }
.legend { display: flex; gap: 14px; font-size: 12px; color: var(--ink-secondary); }
.leg-item { display: inline-flex; align-items: center; gap: 6px; }
.lg-dot { width: 10px; height: 10px; border-radius: 3px; display: inline-block; }
.lg-dot.done { background: var(--signal-emerald); }
.lg-dot.active { background: var(--accent-hydraulic); }
.lg-dot.idle { background: #d5dde5; }
.cards { display: flex; flex-direction: column; gap: 14px; }
.exec-card { padding: 18px 20px; }
.card-head { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; margin-bottom: 14px; }
.no-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 4px; }
.con-no { font-size: 13px; font-weight: 700; color: var(--accent-hydraulic); }
.card-head h3 { margin: 0 0 4px; font-size: 15px; }
.cust-sub { font-size: 12px; color: var(--ink-muted); }
.right-kpi { display: flex; align-items: center; gap: 14px; }
.pct { font-size: 24px; font-weight: 800; color: var(--ink-primary); }
.pipeline-track { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 10px; }
.stage-node { padding: 10px 12px; border-radius: 6px; border: 1px solid var(--border-hairline); background: var(--surface-subtle); }
.stage-node.st-done { border-color: #9dd4bc; background: #eefaf4; }
.stage-node.st-active { border-color: #8bbce8; background: #edf5fd; }
.sn-step { font-size: 10px; font-weight: 700; color: var(--ink-muted); }
.sn-name { font-size: 12px; font-weight: 700; margin: 2px 0; }
.sn-val { font-size: 12px; color: var(--ink-secondary); }
.st-done .sn-val { color: var(--signal-emerald); font-weight: 700; }
.st-active .sn-val { color: var(--accent-hydraulic); font-weight: 700; }
.note-bar { margin-top: 12px; padding-top: 10px; border-top: 1px dashed var(--border-hairline); font-size: 12px; color: var(--ink-secondary); display: flex; align-items: center; gap: 6px; }
.ic-ok { color: var(--signal-emerald); }
.ic-clk { color: var(--accent-hydraulic); }
.grid-3 { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.log-section { margin-top: 18px; padding-top: 14px; border-top: 1px solid var(--border-hairline); }
.log-head { display: flex; align-items: center; gap: 6px; font-size: 13px; font-weight: 700; margin-bottom: 10px; }
.log-empty { font-size: 12px; color: var(--ink-muted); }
.log-item { padding: 10px 12px; border-radius: 6px; background: var(--surface-subtle); border: 1px solid var(--border-hairline); margin-bottom: 8px; }
.log-top { display: flex; align-items: center; gap: 8px; font-size: 12px; margin-bottom: 4px; }
.log-time { margin-left: auto; color: var(--ink-muted); }
.log-snap { font-size: 11px; color: var(--accent-hydraulic); margin-bottom: 3px; }
.log-note { font-size: 12px; color: var(--ink-secondary); }
.empty { padding: 36px; text-align: center; color: var(--ink-muted); }
</style>
