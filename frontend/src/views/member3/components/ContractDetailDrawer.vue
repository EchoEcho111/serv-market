<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { approveContractApi, getContractDetailApi, type ApprovalNodeDto, type ContractDetailDto } from '@/api/member3'
import { CheckCircle2, Clock, Download, FileText, ShieldCheck, X, XCircle } from 'lucide-vue-next'

const props = defineProps<{
  contractId: number
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'updated', msg: string): void
}>()

const detail = ref<ContractDetailDto | null>(null)
const loading = ref(true)
const opinion = ref('')
const acting = ref(false)
const errMsg = ref('')

const levelMeta = [
  { order: 1, name: '片区负责人' },
  { order: 2, name: '部门负责人' },
  { order: 3, name: '公司领导' },
  { order: 4, name: '财务总监' }
]

const currentRoundNodes = computed(() => {
  if (!detail.value) return []
  const round = detail.value.approvalRound || 1
  return detail.value.approvalNodes.filter((n) => n.roundNo === round)
})

const historyRounds = computed(() => {
  if (!detail.value || detail.value.approvalRound <= 1) return []
  const rounds = new Map<number, ApprovalNodeDto[]>()
  for (const n of detail.value.approvalNodes) {
    if (n.roundNo < detail.value.approvalRound) {
      if (!rounds.has(n.roundNo)) rounds.set(n.roundNo, [])
      rounds.get(n.roundNo)!.push(n)
    }
  }
  return Array.from(rounds.entries()).sort((a, b) => b[0] - a[0])
})

function nodesForLevel(order: number) {
  return currentRoundNodes.value.filter((n) => n.levelOrder === order)
}

function levelState(order: number) {
  const list = nodesForLevel(order)
  if (list.length === 0) return 'idle'
  if (list.some((n) => n.status === 'REJECTED')) return 'rejected'
  if (list.every((n) => n.status === 'APPROVED')) return 'approved'
  if (detail.value?.approvalStatus === 'PENDING' && detail.value.currentLevel === order) return 'active'
  return 'waiting'
}

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function load() {
  loading.value = true
  try {
    detail.value = await getContractDetailApi(props.contractId)
  } finally {
    loading.value = false
  }
}

async function doApprove(action: 'APPROVE' | 'REJECT') {
  if (!detail.value) return
  errMsg.value = ''
  acting.value = true
  try {
    detail.value = await approveContractApi(detail.value.id, action, opinion.value)
    opinion.value = ''
    emit('updated', action === 'APPROVE' ? '审批已通过，流程状态已更新' : '已驳回合同，经办人可修改后重新提交')
  } catch (e: unknown) {
    errMsg.value = e instanceof Error ? e.message : '审批操作失败'
  } finally {
    acting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="drawer-backdrop" @click.self="emit('close')">
    <div class="drawer-box">
      <div class="modal-head">
        <div v-if="detail">
          <div class="title-line">
            <span class="mono no-tag">{{ detail.contractNo }}</span>
            <h3>{{ detail.projectName }}</h3>
          </div>
          <div class="sub">{{ detail.customerName }} · {{ detail.areaName }} · {{ detail.handlerDept }}</div>
        </div>
        <h3 v-else>加载合同全景详情...</h3>
        <button class="btn btn-sm" @click="emit('close')"><X :size="15" /></button>
      </div>

      <div v-if="detail" class="modal-body drawer-content">
        <!-- 四级审批可视化轨道 -->
        <section class="card-block">
          <div class="block-head">
            <ShieldCheck :size="16" />
            <strong>四级审批流程状态追踪</strong>
            <span v-if="detail.approvalRound > 0" class="badge badge-info mono">第{{ detail.approvalRound }}轮审批</span>
          </div>

          <div class="stepper">
            <div v-for="lv in levelMeta" :key="lv.order" class="step-card" :class="levelState(lv.order)">
              <div class="step-top">
                <span class="mono step-num">L{{ lv.order }}</span>
                <span class="step-name">{{ lv.name }}</span>
                <CheckCircle2 v-if="levelState(lv.order) === 'approved'" :size="15" class="ic-ok" />
                <XCircle v-else-if="levelState(lv.order) === 'rejected'" :size="15" class="ic-err" />
                <Clock v-else :size="14" class="ic-wait" />
              </div>
              <div class="step-people">
                <div v-for="n in nodesForLevel(lv.order)" :key="n.id" class="person-row">
                  <div class="p-line">
                    <strong>{{ n.approverName }}</strong>
                    <span class="badge" :class="n.status === 'APPROVED' ? 'badge-ok' : n.status === 'REJECTED' ? 'badge-danger' : 'badge-neutral'">
                      {{ n.status === 'APPROVED' ? '同意' : n.status === 'REJECTED' ? '驳回' : '待审' }}
                    </span>
                  </div>
                  <div v-if="n.opinion" class="p-opinion">“{{ n.opinion }}”</div>
                  <div v-if="n.approveTime" class="p-time mono">{{ n.approveTime.replace('T', ' ').slice(0, 16) }}</div>
                </div>
                <div v-if="nodesForLevel(lv.order).length === 0" class="empty-node">尚未提交配置</div>
              </div>
            </div>
          </div>

          <!-- 当前角色可审批操作盒 -->
          <div v-if="detail.canApprove" class="approve-box">
            <div class="approve-title">
              当前处于第{{ detail.currentLevel }}级（{{ detail.currentLevelName }}），您具备本级审批权限：
            </div>
            <div v-if="errMsg" class="err-txt">{{ errMsg }}</div>
            <textarea
              v-model="opinion"
              rows="2"
              class="textarea full"
              placeholder="请输入审批意见（如：价格与交货期核验合规，同意通过；驳回时建议填写具体修订原因）"
            ></textarea>
            <div class="approve-actions">
              <button class="btn btn-danger" :disabled="acting" @click="doApprove('REJECT')">驳回重提</button>
              <button class="btn btn-success" :disabled="acting" @click="doApprove('APPROVE')">
                {{ detail.currentLevel === 4 ? '终审通过并生效' : '同意并流转下一级' }}
              </button>
            </div>
          </div>

          <!-- 历史轮次审计折叠 -->
          <details v-if="historyRounds.length" class="history-box">
            <summary>查看历史审批轮次记录（共{{ historyRounds.length }}轮）</summary>
            <div v-for="[rNo, nodes] in historyRounds" :key="rNo" class="hist-round">
              <div class="mono hist-title">第{{ rNo }}轮审批记录</div>
              <div v-for="n in nodes" :key="n.id" class="hist-line">
                <span>[L{{ n.levelOrder }} {{ n.levelName }}] {{ n.approverName }}：</span>
                <strong>{{ n.status === 'APPROVED' ? '通过' : n.status === 'REJECTED' ? '驳回' : '未审' }}</strong>
                <span v-if="n.opinion"> — {{ n.opinion }}</span>
              </div>
            </div>
          </details>
        </section>

        <!-- 核心商务信息与附件 -->
        <section class="card-block">
          <div class="block-head">
            <FileText :size="16" />
            <strong>合同商务要素与附件</strong>
          </div>
          <div class="kv-grid">
            <div><span>合同总额</span><strong class="mono">{{ fmtMoney(detail.totalAmount) }}</strong></div>
            <div><span>已回款</span><strong class="mono ok-t">{{ fmtMoney(detail.paidAmount) }}</strong></div>
            <div><span>未收余额</span><strong class="mono">{{ fmtMoney(detail.unpaidAmount) }}</strong></div>
            <div><span>关联机会</span><strong class="mono">{{ detail.oppNo || '未关联' }}</strong></div>
            <div><span>签订日期</span><strong class="mono">{{ detail.signDate }}</strong></div>
            <div><span>交货日期</span><strong class="mono">{{ detail.deliveryDate || '-' }}</strong></div>
            <div><span>订货代表</span><strong>{{ detail.orderRep || '-' }}</strong></div>
            <div><span>经办人</span><strong>{{ detail.handlerName }}</strong></div>
          </div>
          <div v-if="detail.attachmentStoredName" class="attach-bar">
            <span>合同附件：<strong class="mono">{{ detail.attachmentName }}</strong></span>
            <a
              class="btn btn-sm"
              :href="`/api/member3/files/${detail.attachmentStoredName}?filename=${encodeURIComponent(detail.attachmentName || '')}`"
              target="_blank"
            >
              <Download :size="13" /> 下载附件
            </a>
          </div>
        </section>

        <!-- 产品细目与业绩占比 -->
        <section class="card-block">
          <div class="block-head"><strong>产品细目（{{ detail.items.length }}项）与业绩占比</strong></div>
          <table class="data-table compact">
            <thead>
              <tr>
                <th>类型</th>
                <th>型号 / 名称</th>
                <th>分类</th>
                <th>数量</th>
                <th>单价</th>
                <th>小计</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="it in detail.items" :key="it.id">
                <td><span class="badge" :class="it.stagnant ? 'badge-warn' : 'badge-neutral'">{{ it.stagnant ? '降库' : '标准' }}</span></td>
                <td><span class="mono">{{ it.productModel }}</span> · {{ it.productName }}</td>
                <td>{{ it.productCategory }}</td>
                <td class="mono">{{ it.quantity }}</td>
                <td class="mono">{{ fmtMoney(it.unitPrice) }}</td>
                <td class="mono">{{ fmtMoney(it.quantity * it.unitPrice) }}</td>
              </tr>
            </tbody>
          </table>

          <div class="ratio-strip">
            <span class="r-label">业绩占比：</span>
            <span v-for="r in detail.perfRatios" :key="r.id" class="badge badge-info">
              {{ r.leaderName }}（{{ r.areaName }}）<span class="mono">{{ r.ratioPercent }}%</span>
            </span>
          </div>
        </section>

        <!-- 付款阶段与核销记录 -->
        <section class="card-block">
          <div class="block-head"><strong>应收账付款阶段（{{ detail.arPlans.length }}期）与核销流水</strong></div>
          <table class="data-table compact">
            <thead>
              <tr>
                <th>阶段</th>
                <th>应付金额</th>
                <th>已付金额</th>
                <th>计划应付日</th>
                <th>状态</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="p in detail.arPlans" :key="p.id" :class="{ 'row-overdue': p.arStatus === 'OVERDUE' }">
                <td>{{ p.stageName }}</td>
                <td class="mono">{{ fmtMoney(p.dueAmount) }}</td>
                <td class="mono">{{ fmtMoney(p.paidAmount) }}</td>
                <td class="mono">{{ p.dueDate }}</td>
                <td>
                  <span class="badge" :class="p.arStatus === 'PAID' ? 'badge-ok' : p.arStatus === 'OVERDUE' ? 'badge-danger' : p.arStatus === 'PARTIAL' ? 'badge-warn' : 'badge-neutral'">
                    {{ p.arStatus === 'PAID' ? '已结清' : p.arStatus === 'OVERDUE' ? `逾期${p.overdueDays}天` : p.arStatus === 'PARTIAL' ? '部分核销' : '待回款' }}
                  </span>
                </td>
              </tr>
            </tbody>
          </table>

          <div v-if="detail.receipts.length" class="receipt-list">
            <div class="r-title">历史到款核销记录：</div>
            <div v-for="rc in detail.receipts" :key="rc.id" class="rc-item">
              <span class="mono">{{ rc.receiveDate }}</span>
              <strong class="mono ok-t">+{{ fmtMoney(rc.receiveAmount) }}</strong>
              <span class="badge badge-neutral">{{ rc.paymentMethod }}</span>
              <span class="rc-sum">{{ rc.allocSummary }}</span>
            </div>
          </div>
        </section>
      </div>
    </div>
  </div>
</template>

<style scoped>
.title-line { display: flex; align-items: center; gap: 10px; }
.no-tag { font-size: 12px; font-weight: 700; padding: 2px 8px; border-radius: 4px; background: var(--accent-hydraulic-soft); color: var(--accent-hydraulic); }
.sub { font-size: 12px; color: var(--ink-muted); margin-top: 4px; }
.drawer-content { display: flex; flex-direction: column; gap: 16px; background: var(--surface-canvas); }
.card-block { background: #fff; border: 1px solid var(--border-hairline); border-radius: 8px; padding: 16px; }
.block-head { display: flex; align-items: center; gap: 8px; margin-bottom: 12px; font-size: 14px; color: var(--ink-primary); }
.stepper { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
.step-card { border: 1px solid var(--border-hairline); border-radius: 6px; padding: 10px; background: var(--surface-subtle); }
.step-card.approved { border-color: #9dd4bc; background: #f2fbf7; }
.step-card.active { border-color: var(--accent-hydraulic); background: #f0f7ff; box-shadow: 0 0 0 2px rgba(10, 94, 176, 0.14); }
.step-card.rejected { border-color: #ebb3b3; background: #fff5f5; }
.step-top { display: flex; align-items: center; gap: 6px; margin-bottom: 8px; font-size: 12px; font-weight: 700; }
.step-num { background: var(--ink-primary); color: #fff; padding: 1px 5px; border-radius: 3px; font-size: 10px; }
.step-name { flex: 1; }
.ic-ok { color: var(--signal-emerald); }
.ic-err { color: var(--signal-crimson); }
.ic-wait { color: var(--ink-muted); }
.person-row { padding: 6px 0; border-top: 1px dashed var(--border-hairline); font-size: 12px; }
.p-line { display: flex; justify-content: space-between; align-items: center; gap: 4px; }
.p-opinion { color: var(--ink-secondary); font-size: 11px; margin-top: 3px; }
.p-time { color: var(--ink-muted); font-size: 10px; margin-top: 2px; }
.empty-node { font-size: 11px; color: var(--ink-muted); }
.approve-box { margin-top: 14px; padding: 12px 14px; border-radius: 6px; background: #eef6ff; border: 1px solid #b8d7f5; }
.approve-title { font-size: 13px; font-weight: 700; color: var(--accent-hydraulic); margin-bottom: 8px; }
.err-txt { color: var(--signal-crimson); font-size: 12px; margin-bottom: 6px; }
.full { width: 100%; }
.approve-actions { display: flex; justify-content: flex-end; gap: 8px; margin-top: 10px; }
.history-box { margin-top: 12px; font-size: 12px; color: var(--ink-secondary); }
.hist-round { margin-top: 8px; padding: 8px 10px; background: var(--surface-subtle); border-radius: 4px; }
.hist-title { font-weight: 700; margin-bottom: 4px; }
.hist-line { font-size: 12px; line-height: 1.6; }
.kv-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
.kv-grid > div { background: var(--surface-subtle); padding: 8px 10px; border-radius: 5px; display: flex; flex-direction: column; gap: 2px; }
.kv-grid span { font-size: 11px; color: var(--ink-muted); }
.kv-grid strong { font-size: 13px; }
.ok-t { color: var(--signal-emerald); }
.attach-bar { margin-top: 10px; padding-top: 10px; border-top: 1px solid var(--border-hairline); display: flex; align-items: center; justify-content: space-between; font-size: 13px; }
.compact td, .compact th { padding: 7px 8px; font-size: 12px; }
.ratio-strip { margin-top: 10px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; font-size: 12px; }
.r-label { color: var(--ink-muted); font-weight: 600; }
.receipt-list { margin-top: 12px; padding-top: 10px; border-top: 1px solid var(--border-hairline); display: flex; flex-direction: column; gap: 6px; }
.r-title { font-size: 12px; font-weight: 700; color: var(--ink-secondary); }
.rc-item { display: flex; align-items: center; gap: 10px; font-size: 12px; flex-wrap: wrap; padding: 6px 8px; background: var(--surface-subtle); border-radius: 4px; }
.rc-sum { color: var(--ink-secondary); }
</style>
