<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useAuthStore } from '@/stores/auth'
import {
  createItineraryApi,
  createWeeklyReportApi,
  deleteItineraryApi,
  exportItinerariesApi,
  exportWeeklyReportsApi,
  listItinerariesApi,
  listWeeklyReportsApi,
  reviewWeeklyReportApi,
  submitItineraryApi,
  submitWeeklyReportApi,
  updateItineraryApi,
  updateWeeklyReportApi,
  type ItineraryRow,
  type WeeklyReportRow
} from '@/api/member1'
import { CalendarRange, CheckCircle2, ClipboardCheck, Download, MapPin, Pencil, Plus, Send, Trash2, X } from 'lucide-vue-next'

const auth = useAuthStore()
const activeTab = ref<'itinerary' | 'weekly'>('itinerary')
const areas = ['西南片区', '华东片区', '华北片区', '华南片区', '西北片区']
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

// 4.8.1 去向管理
const itFilter = reactive({ keyword: '', areaName: 'ALL', mineOnly: false })
const itineraries = ref<ItineraryRow[]>([])
const showItModal = ref(false)
const editingItId = ref<number | null>(null)
const itForm = reactive({ activityName: '', location: '', planTime: new Date().toISOString().slice(0, 10), actualDesc: '', areaName: '西南片区' })

// 4.8.2 周报管理
const wrFilter = reactive({ keyword: '', areaName: 'ALL', mineOnly: false })
const reports = ref<WeeklyReportRow[]>([])
const canReview = ref(false)
const showWrModal = ref(false)
const editingWrId = ref<number | null>(null)
const wrForm = reactive({
  reportDate: new Date().toISOString().slice(0, 10),
  reportTitle: '',
  thisWeekSummary: '',
  nextWeekPlan: '',
  remark: '',
  areaName: '西南片区'
})
const reviewTarget = ref<WeeklyReportRow | null>(null)
const reviewComment = ref('')

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3600)
}

function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

async function loadItineraries() {
  itineraries.value = await listItinerariesApi({
    keyword: itFilter.keyword || undefined,
    areaName: itFilter.areaName,
    mineOnly: itFilter.mineOnly
  })
}

async function loadReports() {
  const res = await listWeeklyReportsApi({
    keyword: wrFilter.keyword || undefined,
    areaName: wrFilter.areaName,
    mineOnly: wrFilter.mineOnly
  })
  reports.value = res.records
  canReview.value = res.canReview
}

// 去向操作
function openItModal(row?: ItineraryRow) {
  editingItId.value = row?.id ?? null
  Object.assign(itForm, row ? {
    activityName: row.activityName,
    location: row.location,
    planTime: row.planTime,
    actualDesc: row.actualDesc || '',
    areaName: row.areaName || '西南片区'
  } : {
    activityName: '',
    location: '',
    planTime: new Date().toISOString().slice(0, 10),
    actualDesc: '',
    areaName: auth.user?.areaName && auth.user.areaName !== '全厂' ? auth.user.areaName : '西南片区'
  })
  showItModal.value = true
}

async function saveItinerary() {
  try {
    if (editingItId.value) await updateItineraryApi(editingItId.value, { ...itForm })
    else await createItineraryApi({ ...itForm })
    showItModal.value = false
    notify('去向计划已保存')
    await loadItineraries()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function submitItinerary(row: ItineraryRow) {
  try {
    await submitItineraryApi(row.id)
    notify('个人去向已提交至团队看板')
    await loadItineraries()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '提交失败', 'err')
  }
}

async function removeItinerary(row: ItineraryRow) {
  if (!confirm('确认删除该去向记录吗？')) return
  try {
    await deleteItineraryApi(row.id)
    notify('去向已删除')
    await loadItineraries()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '删除失败', 'err')
  }
}

async function exportItineraries() {
  const blob = await exportItinerariesApi({
    keyword: itFilter.keyword || undefined,
    areaName: itFilter.areaName,
    mineOnly: itFilter.mineOnly
  })
  downloadBlob(blob, '重庆水泵厂_营销去向台账.csv')
}

// 周报操作
function openWrModal(row?: WeeklyReportRow) {
  editingWrId.value = row?.id ?? null
  Object.assign(wrForm, row ? {
    reportDate: row.reportDate,
    reportTitle: row.reportTitle,
    thisWeekSummary: row.thisWeekSummary,
    nextWeekPlan: row.nextWeekPlan,
    remark: row.remark || '',
    areaName: row.areaName || '西南片区'
  } : {
    reportDate: new Date().toISOString().slice(0, 10),
    reportTitle: `2026年工作周报（${auth.user?.realName || ''}）`,
    thisWeekSummary: '',
    nextWeekPlan: '',
    remark: '',
    areaName: auth.user?.areaName && auth.user.areaName !== '全厂' ? auth.user.areaName : '西南片区'
  })
  showWrModal.value = true
}

async function saveReport() {
  try {
    if (editingWrId.value) await updateWeeklyReportApi(editingWrId.value, { ...wrForm })
    else await createWeeklyReportApi({ ...wrForm })
    showWrModal.value = false
    notify('工作周报草稿已保存')
    await loadReports()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function submitReport(row: WeeklyReportRow) {
  try {
    await submitWeeklyReportApi(row.id)
    notify('周报已提交，等待领导审阅')
    await loadReports()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '提交失败', 'err')
  }
}

function openReviewModal(row: WeeklyReportRow) {
  reviewTarget.value = row
  reviewComment.value = row.leaderComment || ''
}

async function confirmReview() {
  if (!reviewTarget.value || !reviewComment.value.trim()) return
  try {
    await reviewWeeklyReportApi(reviewTarget.value.id, reviewComment.value)
    reviewTarget.value = null
    notify('领导审阅批注已归档')
    await loadReports()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '审阅失败', 'err')
  }
}

async function exportReports() {
  const blob = await exportWeeklyReportsApi({
    keyword: wrFilter.keyword || undefined,
    areaName: wrFilter.areaName,
    mineOnly: wrFilter.mineOnly
  })
  downloadBlob(blob, '重庆水泵厂_员工周报汇总.csv')
}

onMounted(async () => {
  await Promise.all([loadItineraries(), loadReports()])
})
</script>

<template>
  <div class="oa-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <section class="panel main-box">
      <div class="tabs-bar">
        <button class="tab-btn" :class="{ active: activeTab === 'itinerary' }" @click="activeTab = 'itinerary'">
          <MapPin :size="14" /> 营销去向管理与团队看板（{{ itineraries.length }}）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'weekly' }" @click="activeTab = 'weekly'">
          <CalendarRange :size="14" /> 员工工作周报与领导审阅（{{ reports.length }}）
        </button>
      </div>

      <!-- TAB 1: 去向看板 -->
      <div v-show="activeTab === 'itinerary'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <input v-model="itFilter.keyword" class="input" style="width: 220px" placeholder="搜索姓名 / 活动名称 / 地点" @keyup.enter="loadItineraries" />
            <select v-model="itFilter.areaName" class="select" @change="loadItineraries">
              <option value="ALL">全部片区</option>
              <option v-for="a in areas" :key="a" :value="a">{{ a }}</option>
            </select>
            <label class="chk-lbl"><input v-model="itFilter.mineOnly" type="checkbox" @change="loadItineraries" /> 仅看我的去向</label>
            <button class="btn btn-sm" @click="loadItineraries">查询</button>
          </div>
          <div class="op-row">
            <button class="btn btn-sm" @click="exportItineraries"><Download :size="13" /> 导出Excel/CSV</button>
            <button class="btn btn-sm btn-primary" @click="openItModal()"><Plus :size="13" /> 登记去向计划</button>
          </div>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th style="min-width: 110px">填报人 / 片区</th>
                <th style="min-width: 105px">计划日期</th>
                <th>营销活动名称</th>
                <th style="min-width: 140px">目的地</th>
                <th>实际去向与进展说明</th>
                <th style="min-width: 80px">状态</th>
                <th style="width: 170px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="it in itineraries" :key="it.id">
                <td class="nowrap">
                  <div class="bold">{{ it.realName }}</div>
                  <div class="sub">{{ it.areaName }}</div>
                </td>
                <td class="mono nowrap">{{ it.planTime }}</td>
                <td class="bold">{{ it.activityName }}</td>
                <td>{{ it.location }}</td>
                <td class="sub">{{ it.actualDesc || '待更新实际进展' }}</td>
                <td class="nowrap">
                  <span class="badge" :class="it.status === 'SUBMITTED' ? 'badge-ok' : 'badge-warn'">
                    {{ it.status === 'SUBMITTED' ? '已提交' : '草稿' }}
                  </span>
                </td>
                <td>
                  <div class="op-row op-nowrap">
                    <button v-if="it.status === 'DRAFT' && (it.username === auth.user?.username || auth.user?.roleCode === 'ADMIN')" class="btn btn-sm btn-primary" @click="submitItinerary(it)">
                      <Send :size="12" /> 提交
                    </button>
                    <button v-if="it.username === auth.user?.username || auth.user?.roleCode === 'ADMIN'" class="btn btn-sm" @click="openItModal(it)"><Pencil :size="12" /></button>
                    <button v-if="it.username === auth.user?.username || auth.user?.roleCode === 'ADMIN'" class="btn btn-sm" @click="removeItinerary(it)"><Trash2 :size="12" /></button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: 周报管理 -->
      <div v-show="activeTab === 'weekly'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <input v-model="wrFilter.keyword" class="input" style="width: 220px" placeholder="搜索提交人 / 标题 / 总结内容" @keyup.enter="loadReports" />
            <select v-model="wrFilter.areaName" class="select" @change="loadReports">
              <option value="ALL">全部片区</option>
              <option v-for="a in areas" :key="a" :value="a">{{ a }}</option>
            </select>
            <label v-if="canReview" class="chk-lbl"><input v-model="wrFilter.mineOnly" type="checkbox" @change="loadReports" /> 仅看本人周报</label>
            <span v-else class="badge badge-neutral">普通员工仅可见本人周报（权限隔离）</span>
            <button class="btn btn-sm" @click="loadReports">查询</button>
          </div>
          <div class="op-row">
            <button class="btn btn-sm" @click="exportReports"><Download :size="13" /> 导出周报CSV</button>
            <button class="btn btn-sm btn-primary" @click="openWrModal()"><Plus :size="13" /> 撰写工作周报</button>
          </div>
        </div>

        <div class="wr-list">
          <article v-for="r in reports" :key="r.id" class="wr-card">
            <div class="wr-head">
              <div>
                <span class="badge" :class="r.status === 'SUBMITTED' ? 'badge-ok' : 'badge-warn'">{{ r.status === 'SUBMITTED' ? '已提交' : '草稿' }}</span>
                <strong style="margin-left: 8px; font-size: 14px">{{ r.reportTitle }}</strong>
                <span class="sub" style="margin-left: 10px">{{ r.realName }} · {{ r.areaName }} · {{ r.reportDate }}</span>
              </div>
              <div class="op-row">
                <button v-if="r.status === 'DRAFT' && r.username === auth.user?.username" class="btn btn-sm btn-primary" @click="submitReport(r)">
                  <Send :size="12" /> 提交周报
                </button>
                <button v-if="r.status === 'DRAFT' && r.username === auth.user?.username" class="btn btn-sm" @click="openWrModal(r)">
                  <Pencil :size="12" /> 编辑
                </button>
                <button v-if="canReview && r.status === 'SUBMITTED'" class="btn btn-sm btn-primary" @click="openReviewModal(r)">
                  <ClipboardCheck :size="12" /> {{ r.leaderComment ? '修改批注' : '领导审阅' }}
                </button>
              </div>
            </div>

            <div class="wr-grid">
              <div class="wr-col">
                <div class="wr-lbl">本周工作总结</div>
                <div class="wr-text">{{ r.thisWeekSummary }}</div>
              </div>
              <div class="wr-col">
                <div class="wr-lbl">下周工作计划</div>
                <div class="wr-text">{{ r.nextWeekPlan }}</div>
              </div>
            </div>

            <div v-if="r.leaderComment" class="leader-box">
              <CheckCircle2 :size="13" />
              <span><strong>{{ r.reviewedBy }} 审阅批注：</strong>{{ r.leaderComment }}</span>
            </div>
          </article>
        </div>
      </div>
    </section>

    <!-- 去向弹窗 -->
    <div v-if="showItModal" class="modal-backdrop" @click.self="showItModal = false">
      <div class="modal-box" style="max-width: 540px">
        <div class="modal-head"><h3>{{ editingItId ? '编辑去向记录' : '新建营销去向计划' }}</h3><button class="btn btn-sm" @click="showItModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item span-2"><label>营销活动名称 *</label><input v-model="itForm.activityName" class="input" /></div>
          <div class="f-item"><label>出差/拜访地点 *</label><input v-model="itForm.location" class="input" /></div>
          <div class="f-item"><label>计划日期 *</label><input v-model="itForm.planTime" type="date" class="input mono" /></div>
          <div class="f-item span-2"><label>所属片区</label><select v-model="itForm.areaName" class="select"><option v-for="a in areas" :key="a" :value="a">{{ a }}</option></select></div>
          <div class="f-item span-2"><label>实际去向与落实情况说明</label><textarea v-model="itForm.actualDesc" rows="3" class="textarea"></textarea></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showItModal = false">取消</button><button class="btn btn-primary" @click="saveItinerary">保存去向</button></div>
      </div>
    </div>

    <!-- 周报弹窗 -->
    <div v-if="showWrModal" class="modal-backdrop" @click.self="showWrModal = false">
      <div class="modal-box" style="max-width: 640px">
        <div class="modal-head"><h3>{{ editingWrId ? '编辑工作周报草稿' : '撰写工作周报' }}</h3><button class="btn btn-sm" @click="showWrModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item span-2"><label>周报名称 *</label><input v-model="wrForm.reportTitle" class="input" /></div>
          <div class="f-item"><label>周报日期 *</label><input v-model="wrForm.reportDate" type="date" class="input mono" /></div>
          <div class="f-item"><label>所属片区</label><select v-model="wrForm.areaName" class="select"><option v-for="a in areas" :key="a" :value="a">{{ a }}</option></select></div>
          <div class="f-item span-2"><label>本周工作总结 *</label><textarea v-model="wrForm.thisWeekSummary" rows="4" class="textarea"></textarea></div>
          <div class="f-item span-2"><label>下周工作计划 *</label><textarea v-model="wrForm.nextWeekPlan" rows="4" class="textarea"></textarea></div>
          <div class="f-item span-2"><label>周报备注</label><input v-model="wrForm.remark" class="input" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showWrModal = false">取消</button><button class="btn btn-primary" @click="saveReport">保存周报</button></div>
      </div>
    </div>

    <!-- 领导审阅弹窗 -->
    <div v-if="reviewTarget" class="modal-backdrop" @click.self="reviewTarget = null">
      <div class="modal-box" style="max-width: 500px">
        <div class="modal-head"><h3>领导审阅批注（{{ reviewTarget.realName }}）</h3><button class="btn btn-sm" @click="reviewTarget = null"><X :size="15" /></button></div>
        <div class="modal-body">
          <div class="sub" style="margin-bottom: 10px">{{ reviewTarget.reportTitle }}</div>
          <div class="f-item"><label>领导审阅意见 *</label><textarea v-model="reviewComment" rows="3" class="textarea" placeholder="请输入工作评价与下周指导建议"></textarea></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="reviewTarget = null">取消</button><button class="btn btn-primary" @click="confirmReview">保存批注</button></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.oa-page { display: flex; flex-direction: column; gap: 16px; }
.main-box { overflow: hidden; }
.tabs-bar { display: flex; gap: 4px; padding: 10px 18px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); }
.tab-btn { display: inline-flex; align-items: center; gap: 6px; padding: 10px 16px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-body { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.chk-lbl { display: inline-flex; align-items: center; gap: 5px; font-size: 12px; color: var(--ink-secondary); cursor: pointer; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.nowrap { white-space: nowrap; }
.op-row { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.op-nowrap { flex-wrap: nowrap; }
.wr-list { display: flex; flex-direction: column; gap: 12px; }
.wr-card { padding: 14px 16px; border: 1px solid var(--border-hairline); border-radius: 8px; background: #fff; display: flex; flex-direction: column; gap: 10px; }
.wr-head { display: flex; justify-content: space-between; align-items: center; gap: 8px; flex-wrap: wrap; }
.wr-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.wr-col { padding: 10px 12px; background: var(--surface-subtle); border-radius: 6px; border: 1px solid var(--border-hairline); }
.wr-lbl { font-size: 11px; font-weight: 700; color: var(--ink-muted); margin-bottom: 4px; }
.wr-text { font-size: 13px; color: var(--ink-secondary); line-height: 1.6; white-space: pre-wrap; }
.leader-box { display: flex; align-items: center; gap: 8px; padding: 8px 12px; border-radius: 6px; background: var(--signal-emerald-soft); color: var(--signal-emerald); font-size: 12px; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
@media (max-width: 960px) { .wr-grid { grid-template-columns: 1fr; } }
</style>
