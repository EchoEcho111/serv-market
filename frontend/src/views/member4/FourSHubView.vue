<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  createEquipmentApi,
  createExperienceApi,
  createMaintPlanApi,
  deleteExperienceApi,
  deleteMaintPlanApi,
  exportMaintPlansApi,
  getEquipmentHistoryApi,
  scanMaintPlansApi,
  searchEquipmentsApi,
  searchExperiencesApi,
  searchMaintPlansApi,
  type EquipmentRow,
  type ExperienceRow,
  type MaintPlanRow,
  type ServiceOrderRow,
  type ServiceTrackRow
} from '@/api/member4'
import { AlertTriangle, BellRing, BookOpen, CalendarClock, Download, Eye, Plus, Search, ShieldCheck, Trash2, X } from 'lucide-vue-next'

const categories = ['高压锅炉给水泵', '核电辅助给水成套', '冶金除鳞离心泵', '海上注水往复泵']
const activeTab = ref<'equip' | 'plan' | 'exp'>('equip')
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

// 4.6.7.1 设备台账
const eqFilter = reactive({ keyword: '', productType: 'ALL' })
const equipments = ref<EquipmentRow[]>([])
const eqHistory = ref<{ equipment: EquipmentRow; orders: ServiceOrderRow[]; tracks: ServiceTrackRow[] } | null>(null)
const showEqModal = ref(false)
const eqForm = reactive({
  equipmentName: '',
  model: '',
  productType: '单体设备',
  contractNo: 'CQPB-2026-001',
  customerName: '中国石化重庆川维化工有限公司',
  warrantyExpireDate: '2028-12-31',
  runParamsJson: '',
  partsConfigJson: ''
})

// 4.6.7.2 维保计划
const planFilter = reactive({ planScope: 'ALL', productCategory: 'ALL' })
const plans = ref<MaintPlanRow[]>([])
const planStats = ref({ total: 0, categoryPlanCount: 0, equipmentPlanCount: 0, overdueCount: 0, dueSoonCount: 0 })
const showPlanModal = ref(false)
const planForm = reactive({
  planScope: 'EQUIPMENT',
  productCategory: '高压锅炉给水泵',
  equipmentNo: '',
  equipmentName: '',
  maintCycleDays: 90,
  maintItems: '',
  precautions: '',
  partsList: '',
  nextDueDate: new Date().toISOString().slice(0, 10)
})

// 4.6.7.3 经验知识库
const expFilter = reactive({ deviceType: 'ALL', keyword: '' })
const experiences = ref<ExperienceRow[]>([])
const showExpModal = ref(false)
const expForm = reactive({
  deviceType: '高压锅炉给水泵',
  caseType: '机械故障',
  faultSymptom: '',
  solutionDetail: '',
  remark: ''
})

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3800)
}

async function loadEquipments() {
  equipments.value = await searchEquipmentsApi({ keyword: eqFilter.keyword || undefined, productType: eqFilter.productType })
}

async function openEqHistory(eq: EquipmentRow) {
  eqHistory.value = await getEquipmentHistoryApi(eq.id)
}

async function saveEquipment() {
  try {
    await createEquipmentApi({ ...eqForm })
    showEqModal.value = false
    notify('4S设备台账已建立')
    await loadEquipments()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function loadPlans() {
  const res = await searchMaintPlansApi({ planScope: planFilter.planScope, productCategory: planFilter.productCategory })
  plans.value = res.records
  planStats.value = res.stats
}

async function savePlan() {
  try {
    await createMaintPlanApi({ ...planForm, maintCycleDays: Number(planForm.maintCycleDays) })
    showPlanModal.value = false
    notify('4S主动维保计划已保存')
    await loadPlans()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function removePlan(id: number) {
  if (!confirm('确认删除该维保计划吗？')) return
  await deleteMaintPlanApi(id)
  notify('维保计划已删除')
  await loadPlans()
}

async function scanPlans() {
  const res = await scanMaintPlansApi()
  notify(`扫描完成：检查 ${res.scanned} 套计划，发现 ${res.alertCount} 项逾期/临期维保提醒！`)
  await loadPlans()
}

async function exportPlans() {
  const blob = await exportMaintPlansApi()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '重庆水泵厂_4S主动维保计划与备件清单.csv'
  a.click()
  URL.revokeObjectURL(url)
}

async function loadExperiences() {
  experiences.value = await searchExperiencesApi({ deviceType: expFilter.deviceType, keyword: expFilter.keyword || undefined })
}

async function saveExperience() {
  try {
    await createExperienceApi({ ...expForm })
    showExpModal.value = false
    notify('售后维修经验案例已入库')
    await loadExperiences()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function removeExperience(id: number) {
  if (!confirm('确认删除该经验案例吗？')) return
  await deleteExperienceApi(id)
  notify('经验案例已删除')
  await loadExperiences()
}

onMounted(async () => {
  await Promise.all([loadEquipments(), loadPlans(), loadExperiences()])
})
</script>

<template>
  <div class="fs-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- 4S汇总带 -->
    <section class="kpi-4">
      <div class="panel kpi"><span>4S在册运行设备</span><strong class="mono blue-c">{{ equipments.length }} 台/套</strong></div>
      <div class="panel kpi"><span>大类标准 / 单机维保计划</span><strong class="mono">{{ planStats.categoryPlanCount }} / {{ planStats.equipmentPlanCount }} 套</strong></div>
      <div class="panel kpi"><span>逾期 / 15日内临期维保提醒</span><strong class="mono warn-c">{{ planStats.overdueCount }} / {{ planStats.dueSoonCount }} 项</strong></div>
      <div class="panel kpi"><span>维修经验知识库案例</span><strong class="mono ok-c">{{ experiences.length }} 篇</strong></div>
    </section>

    <section class="panel main-box">
      <div class="tabs-bar">
        <button class="tab-btn" :class="{ active: activeTab === 'equip' }" @click="activeTab = 'equip'">
          <ShieldCheck :size="14" /> 设备全生命周期台账与外供件追溯（{{ equipments.length }}）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'plan' }" @click="activeTab = 'plan'">
          <CalendarClock :size="14" /> 主动维保计划与到期备件提醒（{{ plans.length }}）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'exp' }" @click="activeTab = 'exp'">
          <BookOpen :size="14" /> 售后维修经验知识库（{{ experiences.length }}）
        </button>
      </div>

      <!-- TAB 1: 设备台账 -->
      <div v-show="activeTab === 'equip'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <div class="search-box">
              <Search :size="14" class="s-ic" />
              <input v-model="eqFilter.keyword" class="input s-inp" placeholder="搜索设备编号 / 名称 / 型号 / 合同号" @keyup.enter="loadEquipments" />
            </div>
            <select v-model="eqFilter.productType" class="select" @change="loadEquipments">
              <option value="ALL">全部设备类型</option>
              <option value="单体设备">单体设备</option>
              <option value="设备成套">设备成套</option>
            </select>
            <button class="btn" @click="loadEquipments">查询</button>
          </div>
          <button class="btn btn-primary" @click="showEqModal = true"><Plus :size="14" /> 录入4S设备档案</button>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th style="min-width: 120px">设备编号 / 类型</th>
                <th>设备名称 / 型号</th>
                <th>合同 / 业主单位</th>
                <th>运行参数与主要零件配置</th>
                <th style="min-width: 120px">质保状态</th>
                <th style="min-width: 115px">维修 / 外供追溯</th>
                <th style="width: 115px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="e in equipments" :key="e.id">
                <td class="nowrap">
                  <div class="mono bold blue-c link" @click="openEqHistory(e)">{{ e.equipmentNo }}</div>
                  <span class="badge badge-neutral">{{ e.productType }}</span>
                </td>
                <td>
                  <div class="bold">{{ e.equipmentName }}</div>
                  <div class="mono sub">{{ e.model }}</div>
                </td>
                <td>
                  <div class="mono bold">{{ e.contractNo || '-' }}</div>
                  <div class="sub">{{ e.customerName }}</div>
                </td>
                <td style="max-width: 300px; font-size: 12px">
                  <div>{{ e.runParamsJson }}</div>
                  <div class="sub">{{ e.partsConfigJson }}</div>
                </td>
                <td class="nowrap">
                  <span class="badge" :class="e.inWarranty ? 'badge-ok' : 'badge-warn'">{{ e.inWarranty ? '质保期内' : '已过质保' }}</span>
                  <div class="sub mono">止 {{ e.warrantyExpireDate || '-' }}</div>
                </td>
                <td class="nowrap">
                  <div class="mono">维修 {{ e.repairCount || 0 }} 次</div>
                  <span v-if="(e.externalFaultCount || 0) > 0" class="badge badge-danger">外供故障 {{ e.externalFaultCount }}</span>
                </td>
                <td class="nowrap">
                  <button class="btn btn-sm btn-primary" @click="openEqHistory(e)"><Eye :size="13" /> 履历追溯</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: 主动维保计划 -->
      <div v-show="activeTab === 'plan'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <select v-model="planFilter.planScope" class="select" @change="loadPlans">
              <option value="ALL">全部层级（大类+单机）</option>
              <option value="CATEGORY">设备大类标准（每类限1套）</option>
              <option value="EQUIPMENT">单台具体设备计划</option>
            </select>
            <select v-model="planFilter.productCategory" class="select" @change="loadPlans">
              <option value="ALL">全部设备大类</option>
              <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
            </select>
          </div>
          <div class="op-row">
            <button class="btn btn-sm" @click="scanPlans"><BellRing :size="13" /> 扫描到期提醒</button>
            <button class="btn btn-sm" @click="exportPlans"><Download :size="13" /> 导出备件清单</button>
            <button class="btn btn-sm btn-primary" @click="showPlanModal = true"><Plus :size="13" /> 新建维保计划</button>
          </div>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th style="min-width: 115px">计划层级 / 大类</th>
                <th>设备对象 / 周期</th>
                <th>标准维护项目与注意事项</th>
                <th>预设备件清单</th>
                <th style="min-width: 120px">下次维保 / 预警</th>
                <th style="width: 70px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="p in plans" :key="p.id">
                <td class="nowrap">
                  <span class="badge" :class="p.planScope === 'CATEGORY' ? 'badge-info' : 'badge-neutral'">
                    {{ p.planScope === 'CATEGORY' ? '大类标准(唯一)' : '单台设备' }}
                  </span>
                  <div class="sub" style="margin-top: 4px">{{ p.productCategory }}</div>
                </td>
                <td>
                  <div class="bold">{{ p.equipmentName }}</div>
                  <div class="sub mono">{{ p.equipmentNo || '全大类通用' }} · 周期 {{ p.maintCycleDays }} 天</div>
                </td>
                <td style="font-size: 12px; max-width: 300px">
                  <div>{{ p.maintItems }}</div>
                  <div v-if="p.precautions" class="sub">注意：{{ p.precautions }}</div>
                </td>
                <td style="font-size: 12px">{{ p.partsList || '-' }}</td>
                <td class="nowrap">
                  <div class="mono bold">{{ p.nextDueDate }}</div>
                  <span class="badge" :class="p.dueAlertStatus === 'OVERDUE' ? 'badge-danger' : p.dueAlertStatus === 'DUE_SOON' ? 'badge-warn' : 'badge-ok'">
                    {{ p.dueAlertStatus === 'OVERDUE' ? '已超期需维保' : p.dueAlertStatus === 'DUE_SOON' ? '15日内到期' : '计划正常' }}
                  </span>
                </td>
                <td><button class="btn btn-sm" @click="removePlan(p.id)"><Trash2 :size="12" /></button></td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 3: 维修经验知识库 -->
      <div v-show="activeTab === 'exp'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <select v-model="expFilter.deviceType" class="select" @change="loadExperiences">
              <option value="ALL">全部设备类型</option>
              <option v-for="c in categories" :key="c" :value="c">{{ c }}</option>
            </select>
            <input v-model="expFilter.keyword" class="input" style="width: 240px" placeholder="全文检索故障现象 / 解决方案关键词" @keyup.enter="loadExperiences" />
            <button class="btn" @click="loadExperiences">检索知识库</button>
          </div>
          <button class="btn btn-primary" @click="showExpModal = true"><Plus :size="14" /> 沉淀维修经验案例</button>
        </div>

        <div class="exp-grid">
          <article v-for="ex in experiences" :key="ex.id" class="exp-card">
            <div class="ex-head">
              <div class="op-row">
                <span class="badge badge-info">{{ ex.deviceType }}</span>
                <span class="badge badge-warn">{{ ex.caseType }}</span>
              </div>
              <div class="op-row">
                <span class="mono sub">{{ ex.caseDate }} · {{ ex.authorName }}</span>
                <button class="btn btn-sm" @click="removeExperience(ex.id)"><Trash2 :size="11" /></button>
              </div>
            </div>
            <div class="ex-sec"><strong>故障现象：</strong>{{ ex.faultSymptom }}</div>
            <div class="ex-sol"><strong>标准处置方案：</strong>{{ ex.solutionDetail }}</div>
          </article>
        </div>
      </div>
    </section>

    <!-- 设备全生命周期履历抽屉 -->
    <div v-if="eqHistory" class="drawer-backdrop" @click.self="eqHistory = null">
      <div class="drawer-box" style="width: min(700px, 96vw)">
        <div class="modal-head">
          <div>
            <div class="mono blue-c" style="font-size: 12px">{{ eqHistory.equipment.equipmentNo }} · {{ eqHistory.equipment.contractNo }}</div>
            <h3 style="margin: 2px 0 0">{{ eqHistory.equipment.equipmentName }}（4S履历与外供件追溯）</h3>
          </div>
          <button class="btn btn-sm" @click="eqHistory = null"><X :size="15" /></button>
        </div>
        <div class="modal-body drawer-bg">
          <div class="panel block">
            <div style="font-size: 12px"><strong>运行工况参数：</strong>{{ eqHistory.equipment.runParamsJson }}</div>
            <div style="font-size: 12px; margin-top: 6px"><strong>核心零部件配置：</strong>{{ eqHistory.equipment.partsConfigJson }}</div>
          </div>
          <div class="panel block">
            <div class="b-title">历次维修记录与外供件质量追溯（{{ eqHistory.tracks.length }} 条）</div>
            <div v-if="!eqHistory.tracks.length" class="sub">该设备运行平稳，暂无故障维修记录</div>
            <div v-for="t in eqHistory.tracks" :key="t.id" class="track-card">
              <div class="ex-head"><strong>{{ t.handlerName }}</strong><span class="mono sub">{{ t.trackTime?.replace('T', ' ').slice(0, 16) }}</span></div>
              <div style="font-size: 12px; margin-top: 4px"><strong>故障原因：</strong>{{ t.faultReason }}</div>
              <div style="font-size: 12px; margin-top: 2px"><strong>解决方案：</strong>{{ t.solution }}</div>
              <div v-if="t.externalPart" class="ext-tag"><AlertTriangle :size="12" /> 外供厂家：{{ t.externalVendor }} · 型号：{{ t.externalModel }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 新建设备弹窗 -->
    <div v-if="showEqModal" class="modal-backdrop" @click.self="showEqModal = false">
      <div class="modal-box" style="max-width: 580px">
        <div class="modal-head"><h3>新增4S已售设备台账</h3><button class="btn btn-sm" @click="showEqModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item"><label>设备名称 *</label><input v-model="eqForm.equipmentName" class="input" /></div>
          <div class="f-item"><label>规格型号 *</label><input v-model="eqForm.model" class="input mono" /></div>
          <div class="f-item"><label>产品类型</label><select v-model="eqForm.productType" class="select"><option>单体设备</option><option>设备成套</option></select></div>
          <div class="f-item"><label>关联合同号</label><input v-model="eqForm.contractNo" class="input mono" /></div>
          <div class="f-item"><label>业主单位 *</label><input v-model="eqForm.customerName" class="input" /></div>
          <div class="f-item"><label>质保到期日</label><input v-model="eqForm.warrantyExpireDate" type="date" class="input mono" /></div>
          <div class="f-item span-2"><label>运行参数</label><input v-model="eqForm.runParamsJson" class="input" /></div>
          <div class="f-item span-2"><label>主要零件配置</label><input v-model="eqForm.partsConfigJson" class="input" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showEqModal = false">取消</button><button class="btn btn-primary" @click="saveEquipment">保存设备</button></div>
      </div>
    </div>

    <!-- 新建维保计划弹窗 -->
    <div v-if="showPlanModal" class="modal-backdrop" @click.self="showPlanModal = false">
      <div class="modal-box" style="max-width: 580px">
        <div class="modal-head"><h3>新建4S主动维保计划（同大类限1套）</h3><button class="btn btn-sm" @click="showPlanModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item"><label>计划层级 *</label><select v-model="planForm.planScope" class="select"><option value="EQUIPMENT">单台具体设备</option><option value="CATEGORY">设备大类标准(限1套)</option></select></div>
          <div class="f-item"><label>设备大类 *</label><select v-model="planForm.productCategory" class="select"><option v-for="c in categories" :key="c" :value="c">{{ c }}</option></select></div>
          <template v-if="planForm.planScope === 'EQUIPMENT'">
            <div class="f-item"><label>设备编号</label><input v-model="planForm.equipmentNo" class="input mono" /></div>
            <div class="f-item"><label>设备名称</label><input v-model="planForm.equipmentName" class="input" /></div>
          </template>
          <div class="f-item"><label>维保周期(天) *</label><input v-model.number="planForm.maintCycleDays" type="number" class="input mono" /></div>
          <div class="f-item"><label>下次维保日期 *</label><input v-model="planForm.nextDueDate" type="date" class="input mono" /></div>
          <div class="f-item span-2"><label>维护项目 *</label><textarea v-model="planForm.maintItems" rows="2" class="textarea"></textarea></div>
          <div class="f-item span-2"><label>预设备件清单</label><input v-model="planForm.partsList" class="input" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showPlanModal = false">取消</button><button class="btn btn-primary" @click="savePlan">保存计划</button></div>
      </div>
    </div>

    <!-- 新建经验案例弹窗 -->
    <div v-if="showExpModal" class="modal-backdrop" @click.self="showExpModal = false">
      <div class="modal-box" style="max-width: 580px">
        <div class="modal-head"><h3>新增售后维修经验案例</h3><button class="btn btn-sm" @click="showExpModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item"><label>设备类型 *</label><select v-model="expForm.deviceType" class="select"><option v-for="c in categories" :key="c" :value="c">{{ c }}</option></select></div>
          <div class="f-item"><label>故障类型 *</label><select v-model="expForm.caseType" class="select"><option>机械故障</option><option>密封泄漏</option><option>振动超标</option><option>汽蚀诊断</option><option>电气控制</option></select></div>
          <div class="f-item span-2"><label>故障现象描述 *</label><textarea v-model="expForm.faultSymptom" rows="2" class="textarea"></textarea></div>
          <div class="f-item span-2"><label>标准处置方案 *</label><textarea v-model="expForm.solutionDetail" rows="4" class="textarea"></textarea></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showExpModal = false">取消</button><button class="btn btn-primary" @click="saveExperience">保存入库</button></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.fs-page { display: flex; flex-direction: column; gap: 16px; }
.kpi-4 { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.kpi { padding: 14px 16px; display: flex; flex-direction: column; gap: 4px; font-size: 12px; color: var(--ink-muted); }
.kpi strong { font-size: 20px; font-weight: 800; color: var(--ink-primary); }
.ok-c { color: var(--signal-emerald) !important; }
.warn-c { color: var(--signal-amber) !important; }
.blue-c { color: var(--accent-hydraulic) !important; }
.main-box { overflow: hidden; }
.tabs-bar { display: flex; gap: 4px; padding: 10px 18px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); }
.tab-btn { display: inline-flex; align-items: center; gap: 6px; padding: 10px 16px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-body { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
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
.op-row { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.exp-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.exp-card { padding: 14px 16px; border: 1px solid var(--border-hairline); border-radius: 8px; background: #fff; display: flex; flex-direction: column; gap: 8px; }
.ex-head { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.ex-sec { font-size: 13px; color: var(--ink-primary); }
.ex-sol { font-size: 12px; color: var(--ink-secondary); line-height: 1.6; padding: 8px 10px; background: var(--surface-subtle); border-radius: 6px; }
.drawer-bg { background: var(--surface-canvas); display: flex; flex-direction: column; gap: 12px; }
.block { padding: 14px 16px; }
.b-title { font-size: 13px; font-weight: 700; margin-bottom: 10px; }
.track-card { padding: 10px 12px; border: 1px solid var(--border-hairline); border-radius: 6px; background: var(--surface-subtle); margin-bottom: 8px; }
.ext-tag { display: inline-flex; align-items: center; gap: 5px; margin-top: 6px; padding: 3px 8px; border-radius: 4px; background: var(--signal-crimson-soft); color: var(--signal-crimson); font-size: 11px; font-weight: 600; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
@media (max-width: 1040px) { .kpi-4, .exp-grid { grid-template-columns: 1fr; } }
</style>
