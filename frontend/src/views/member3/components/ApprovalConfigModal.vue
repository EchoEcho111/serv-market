<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { fetchUsersApi, submitApprovalApi, type SysUserOption } from '@/api/member3'
import { Plus, Send, Trash2, Users, X } from 'lucide-vue-next'

const props = defineProps<{
  contractId: number
  contractNo: string
  projectName: string
}>()

const emit = defineEmits<{
  (e: 'close'): void
  (e: 'submitted', msg: string): void
}>()

const users = ref<SysUserOption[]>([])
const submitting = ref(false)
const errMsg = ref('')

const levels = reactive([
  { order: 1, title: '片区负责人', desc: '核验客户资信、片区归属及商务条款（支持多审核人会签）', approvers: ['area_mgr'] },
  { order: 2, title: '部门负责人', desc: '核验交货排产、技术规格及部门毛利测算', approvers: ['dept_mgr'] },
  { order: 3, title: '公司领导', desc: '复核重大项目风险、特殊让利与降库替代方案', approvers: ['exec_lead'] },
  { order: 4, title: '财务总监', desc: '终审付款阶段比例、票据方式与资金回款安全', approvers: ['cfo'] }
])

function addApprover(levelIdx: number) {
  const firstCandidate = users.value[0]?.username || 'admin'
  levels[levelIdx].approvers.push(firstCandidate)
}

function removeApprover(levelIdx: number, idx: number) {
  if (levels[levelIdx].approvers.length <= 1) return
  levels[levelIdx].approvers.splice(idx, 1)
}

async function handleSubmit() {
  errMsg.value = ''
  const nodes: { levelOrder: number; approverUsername: string }[] = []
  for (const lv of levels) {
    const valid = lv.approvers.filter(Boolean)
    if (valid.length === 0) {
      errMsg.value = `第${lv.order}级（${lv.title}）至少需要配置一名审核人`
      return
    }
    for (const u of valid) {
      nodes.push({ levelOrder: lv.order, approverUsername: u })
    }
  }
  submitting.value = true
  try {
    await submitApprovalApi(props.contractId, nodes)
    emit('submitted', `合同 ${props.contractNo} 已提交，进入第1级（片区负责人）审批流程`)
  } catch (e: unknown) {
    errMsg.value = e instanceof Error ? e.message : '提交审批失败'
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  users.value = await fetchUsersApi()
})
</script>

<template>
  <div class="modal-backdrop" @click.self="emit('close')">
    <div class="modal-box" style="max-width: 720px">
      <div class="modal-head">
        <div>
          <h3>四级审批节点动态配置</h3>
          <div class="sub mono">{{ contractNo }} · {{ projectName }}</div>
        </div>
        <button class="btn btn-sm" @click="emit('close')"><X :size="15" /></button>
      </div>

      <div class="modal-body">
        <div v-if="errMsg" class="err-box">{{ errMsg }}</div>

        <div class="flow-lanes">
          <div v-for="(lv, lIdx) in levels" :key="lv.order" class="lane">
            <div class="lane-head">
              <div class="lane-title-wrap">
                <span class="step-badge mono">LEVEL 0{{ lv.order }}</span>
                <strong>{{ lv.title }}</strong>
                <span class="lane-desc">{{ lv.desc }}</span>
              </div>
              <button type="button" class="btn btn-sm" @click="addApprover(lIdx)">
                <Plus :size="13" /> 添加审核人
              </button>
            </div>

            <div class="approver-list">
              <div v-for="(_, aIdx) in lv.approvers" :key="aIdx" class="approver-row">
                <Users :size="14" class="ic" />
                <span class="lbl">审核人 {{ aIdx + 1 }}：</span>
                <select v-model="lv.approvers[aIdx]" class="select flex-1">
                  <option v-for="u in users" :key="u.username" :value="u.username">
                    {{ u.realName }}（{{ u.deptName }} · {{ u.roleCode }} · {{ u.username }}）
                  </option>
                </select>
                <button
                  v-if="lv.approvers.length > 1"
                  type="button"
                  class="btn btn-sm"
                  title="删除该审核人"
                  @click="removeApprover(lIdx, aIdx)"
                >
                  <Trash2 :size="13" />
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="modal-foot">
        <button type="button" class="btn" @click="emit('close')">返回</button>
        <button type="button" class="btn btn-primary" :disabled="submitting" @click="handleSubmit">
          <Send :size="14" />
          <span>{{ submitting ? '正在启动流程...' : '确定并进入四级审批' }}</span>
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.sub { font-size: 12px; color: var(--ink-muted); margin-top: 2px; }
.err-box { margin-bottom: 12px; padding: 9px 12px; border-radius: 6px; background: var(--signal-crimson-soft); color: var(--signal-crimson); font-size: 13px; }
.flow-lanes { display: flex; flex-direction: column; gap: 12px; }
.lane { border: 1px solid var(--border-hairline); border-radius: 8px; padding: 14px 16px; background: var(--surface-subtle); }
.lane-head { display: flex; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 10px; }
.lane-title-wrap { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.step-badge { font-size: 11px; font-weight: 700; padding: 2px 7px; border-radius: 4px; background: var(--accent-hydraulic); color: #fff; }
.lane-desc { font-size: 12px; color: var(--ink-muted); }
.approver-list { display: flex; flex-direction: column; gap: 8px; }
.approver-row { display: flex; align-items: center; gap: 8px; background: #fff; padding: 8px 10px; border-radius: 6px; border: 1px solid var(--border-hairline); }
.ic { color: var(--ink-muted); }
.lbl { font-size: 12px; color: var(--ink-secondary); white-space: nowrap; }
.flex-1 { flex: 1; }
</style>
