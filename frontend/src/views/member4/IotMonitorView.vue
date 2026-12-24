<script setup lang="ts">
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import echarts, { type ECharts } from '@/utils/echarts'
import {
  ackIotAlarmApi,
  exportIotReportApi,
  getIotCurvesApi,
  getIotDiagnosisApi,
  getIotRealtimeApi,
  getIotReportApi,
  manualIotTelemetryApi,
  simulateIotTickApi,
  updateIotFormulaApi,
  type ExperienceRow,
  type IotAlarmRow,
  type IotAnalysisModelRow,
  type IotMeterPointRow,
  type IotSpaceNodeRow
} from '@/api/member4'
import { runIotAiDiagnoseApi, type IotAiDiagnoseResult } from '@/api/ai'
import { renderMarkdown } from '@/utils/markdown'
import { Activity, AlertOctagon, Calculator, CheckCircle2, Copy, Cpu, Download, Flame, Play, RefreshCw, Sliders, Sparkles, X } from 'lucide-vue-next'

const selectedEquip = ref('ALL')
const serverTime = ref('')
const spaceNodes = ref<IotSpaceNodeRow[]>([])
const points = ref<IotMeterPointRow[]>([])
const allPoints = ref<IotMeterPointRow[]>([])
const analysisModels = ref<IotAnalysisModelRow[]>([])
const alarms = ref<IotAlarmRow[]>([])
const unackedCount = ref(0)

// 曲线与报表
const activeSubTab = ref<'monitor' | 'report' | 'diagnose'>('monitor')
const selectedPointCodes = ref<string[]>(['FLOW_CW01', 'POUT_CW01', 'TEMP_CW01', 'V_HEAD_CW01'])
const granularity = ref<'HOUR' | 'DAY' | 'MONTH'>('HOUR')
const chartEl = ref<HTMLElement | null>(null)
let chartInstance: ECharts | null = null

const reportPeriod = ref<'DAILY' | 'WEEKLY' | 'MONTHLY'>('DAILY')
const reportRows = ref<Array<{
  equipmentNo: string
  pointCode: string
  meterName: string
  meterType: string
  pointType: string
  unit?: string
  sampleCount: number
  avgValue: number
  maxValue: number
  minValue: number
  latestValue: number
  exceedCount: number
}>>([])

const diagnosis = ref<{
  equipmentNo: string
  healthScore: number
  healthLevel: string
  findings: Array<{ severity: string; pointCode: string; title: string; advice: string }>
  recommendedCases: ExperienceRow[]
  diagnosedAt: string
} | null>(null)

// 虚拟公式修改 & 手工补录弹窗
const formulaTarget = ref<IotMeterPointRow | null>(null)
const formulaForm = reactive({ formulaExpr: '', alarmMin: 0 as number | null, alarmMax: 0 as number | null })
const manualTarget = ref<IotMeterPointRow | null>(null)
const manualValue = ref(0)

const autoPoll = ref(false)
let pollTimer: number | null = null
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)
const aiDiag = ref<IotAiDiagnoseResult | null>(null)
const aiDiagLoading = ref(false)

async function runAiDeepDiagnose() {
  aiDiagLoading.value = true
  try {
    aiDiag.value = await runIotAiDiagnoseApi({ equipmentNo: selectedEquip.value })
    notify('AI 多参数联合深度诊断已完成')
  } catch (e) {
    notify((e as Error).message, 'err')
  } finally {
    aiDiagLoading.value = false
  }
}

async function copyAiWorkOrder() {
  if (!aiDiag.value) return
  await navigator.clipboard.writeText(aiDiag.value.workOrderDraft)
  notify('工单转派摘要已复制，可直接粘贴到售后工单')
}

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3800)
}

async function loadRealtime() {
  const res = await getIotRealtimeApi(selectedEquip.value)
  spaceNodes.value = res.spaceNodes
  points.value = res.points
  allPoints.value = res.allPoints
  analysisModels.value = res.analysisModels
  alarms.value = res.alarms
  unackedCount.value = res.unackedAlarmCount
  serverTime.value = res.serverTime
}

async function renderCurves() {
  if (!selectedPointCodes.value.length) return
  const res = await getIotCurvesApi(selectedPointCodes.value, granularity.value)
  await nextTick()
  if (!chartEl.value) return
  if (chartInstance && chartInstance.getDom() !== chartEl.value) {
    chartInstance.dispose()
    chartInstance = null
  }
  if (!chartInstance) {
    chartInstance = echarts.init(chartEl.value)
  }
  chartInstance.resize()
  const palette = ['#0A5EB0', '#D9822B', '#14804A', '#C02A2A', '#6D28D9', '#0891B2']
  chartInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: { top: 4, textStyle: { fontSize: 12 } },
    grid: { left: 48, right: 24, top: 42, bottom: 32 },
    xAxis: { type: 'category', data: res.xAxis, axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value', splitLine: { lineStyle: { type: 'dashed', color: '#e2e8f0' } } },
    series: res.series.map((s, idx) => ({
      name: `${s.meterName}(${s.unit || ''})`,
      type: 'line',
      smooth: true,
      symbolSize: 6,
      lineStyle: { width: 2.5, type: s.pointType === 'VIRTUAL' ? 'dashed' : 'solid', color: palette[idx % palette.length] },
      itemStyle: { color: palette[idx % palette.length] },
      data: s.values
    }))
  }, true)
}

async function loadReport() {
  const res = await getIotReportApi(selectedEquip.value, reportPeriod.value)
  reportRows.value = res.rows
}

async function loadDiagnosis() {
  diagnosis.value = await getIotDiagnosisApi(selectedEquip.value)
}

async function refreshAll() {
  await loadRealtime()
  if (activeSubTab.value === 'monitor') await renderCurves()
  if (activeSubTab.value === 'report') await loadReport()
  if (activeSubTab.value === 'diagnose') await loadDiagnosis()
}

function selectDevice(eqNo: string) {
  selectedEquip.value = eqNo
  if (eqNo === 'EQ-CW-001') selectedPointCodes.value = ['FLOW_CW01', 'POUT_CW01', 'TEMP_CW01', 'V_HEAD_CW01']
  else if (eqNo === 'EQ-HD-001') selectedPointCodes.value = ['FLOW_HD01', 'TEMP_HD01', 'VIB_HD01', 'V_LOAD_HD01']
  refreshAll()
}

function applyAnalysisModel(m: IotAnalysisModelRow) {
  selectedPointCodes.value = m.boundPointCodes.split(',').map((s) => s.trim()).filter(Boolean)
  activeSubTab.value = 'monitor'
  renderCurves()
  notify(`已一键加载分析模型【${m.modelName}】`)
}

function togglePointCurve(code: string) {
  const idx = selectedPointCodes.value.indexOf(code)
  if (idx >= 0) {
    if (selectedPointCodes.value.length > 1) selectedPointCodes.value.splice(idx, 1)
  } else {
    selectedPointCodes.value.push(code)
  }
  renderCurves()
}

async function triggerSimulate(injectFault: boolean) {
  const res = await simulateIotTickApi(injectFault, selectedEquip.value)
  notify(injectFault ? `已注入模拟超限故障：触发 ${res.alarmsCreated} 条实时报警！` : `采集完成（${res.tickTime}），虚拟表计已同步重算`, injectFault ? 'err' : 'ok')
  await refreshAll()
}

async function ackAlarm(id: number) {
  await ackIotAlarmApi(id)
  notify('超限报警已确认销警')
  await loadRealtime()
}

function openFormulaModal(p: IotMeterPointRow) {
  formulaTarget.value = p
  formulaForm.formulaExpr = p.formulaExpr || ''
  formulaForm.alarmMin = p.alarmMin ?? null
  formulaForm.alarmMax = p.alarmMax ?? null
}

async function saveFormula() {
  if (!formulaTarget.value) return
  try {
    const updated = await updateIotFormulaApi(formulaTarget.value.id, {
      formulaExpr: formulaForm.formulaExpr,
      alarmMin: formulaForm.alarmMin,
      alarmMax: formulaForm.alarmMax
    })
    formulaTarget.value = null
    notify(`虚拟公式已实时生效！最新计算值：${updated.latestValue} ${updated.unit || ''}`)
    await refreshAll()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '公式解析失败', 'err')
  }
}

function openManualModal(p: IotMeterPointRow) {
  manualTarget.value = p
  manualValue.value = Number(p.latestValue || 0)
}

async function saveManualValue() {
  if (!manualTarget.value) return
  try {
    const res = await manualIotTelemetryApi(manualTarget.value.pointCode, Number(manualValue.value))
    manualTarget.value = null
    notify(res.alarmTriggered ? '手工补录值超阈值，已触发超限报警并重算虚拟表计！' : '手工补录成功，虚拟表计已联动重算', res.alarmTriggered ? 'err' : 'ok')
    await refreshAll()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '补录失败', 'err')
  }
}

async function exportReport() {
  const blob = await exportIotReportApi(selectedEquip.value, reportPeriod.value)
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `重庆水泵厂_远程监控_${reportPeriod.value}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

function toggleAutoPoll() {
  autoPoll.value = !autoPoll.value
  if (autoPoll.value) {
    pollTimer = window.setInterval(() => triggerSimulate(false), 5000)
    notify('已开启每5秒自动实时模拟采集')
  } else if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

function switchSubTab(t: 'monitor' | 'report' | 'diagnose') {
  activeSubTab.value = t
  if (t === 'monitor') renderCurves()
  if (t === 'report') loadReport()
  if (t === 'diagnose') loadDiagnosis()
}

function onResize() {
  chartInstance?.resize()
}

onMounted(async () => {
  await loadRealtime()
  await renderCurves()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  if (pollTimer) clearInterval(pollTimer)
  window.removeEventListener('resize', onResize)
  chartInstance?.dispose()
})
</script>

<template>
  <div class="iot-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- 顶部实时超限报警红带 -->
    <section v-if="unackedCount > 0" class="alarm-banner">
      <div class="ab-left">
        <AlertOctagon :size="18" />
        <strong>实时超限报警监控：当前存在 {{ unackedCount }} 条未确认设备越限告警！</strong>
        <span class="mono" style="font-size: 12px" v-if="alarms[0]">最新：{{ alarms[0].equipmentNo }} · {{ alarms[0].meterName }} = {{ alarms[0].alarmValue }}（{{ alarms[0].thresholdDesc }}）</span>
      </div>
      <button class="btn btn-sm" style="background: #fff; color: #c02a2a" @click="switchSubTab('diagnose')">立即专家诊断 →</button>
    </section>

    <div class="scada-grid">
      <!-- 左侧：4.6.8.1 空间模型树 + 分析模型树 -->
      <aside class="panel side-tree">
        <div class="st-title">空间模型树</div>
        <button class="tree-node" :class="{ active: selectedEquip === 'ALL' }" @click="selectDevice('ALL')">
          <span class="badge badge-info mono">ALL</span> 全厂监控总览（{{ allPoints.length }}点）
        </button>
        <div v-for="n in spaceNodes" :key="n.id" class="tree-row" :style="{ paddingLeft: (n.nodeType === 'COMPANY' ? 4 : n.nodeType === 'AREA' ? 14 : 26) + 'px' }">
          <button
            class="tree-node"
            :class="{ active: n.equipmentNo && selectedEquip === n.equipmentNo }"
            @click="n.equipmentNo ? selectDevice(n.equipmentNo) : selectDevice('ALL')"
          >
            <span class="badge mono" :class="n.nodeType === 'DEVICE' ? 'badge-ok' : 'badge-neutral'">{{ n.nodeType }}</span>
            <span>{{ n.nodeName }}</span>
          </button>
        </div>

        <div class="st-title" style="margin-top: 16px">分析模型一键调用</div>
        <div v-for="m in analysisModels" :key="m.id" class="model-card" @click="applyAnalysisModel(m)">
          <div class="bold" style="font-size: 12px">{{ m.modelName }}</div>
          <div class="sub">{{ m.groupName }} · {{ m.classifyType === 'BY_DEVICE' ? '按设备' : '按客户' }}</div>
        </div>
      </aside>

      <!-- 右侧：监控指挥主面板 -->
      <div class="main-col">
        <!-- 控制栏 -->
        <section class="panel ctrl-bar">
          <div class="op-row">
            <button class="btn btn-sm" :class="{ 'btn-primary': activeSubTab === 'monitor' }" @click="switchSubTab('monitor')"><Activity :size="13" /> 实时监视与动态曲线</button>
            <button class="btn btn-sm" :class="{ 'btn-primary': activeSubTab === 'report' }" @click="switchSubTab('report')"><Download :size="13" /> 日报/周报/月报统计</button>
            <button class="btn btn-sm" :class="{ 'btn-primary': activeSubTab === 'diagnose' }" @click="switchSubTab('diagnose')"><Cpu :size="13" /> 专家故障诊断</button>
          </div>
          <div class="op-row">
            <span class="mono sub">采集时间 {{ serverTime }}</span>
            <button class="btn btn-sm" :class="{ 'btn-primary': autoPoll }" @click="toggleAutoPoll"><Play :size="12" /> {{ autoPoll ? '停止自动采集' : '5s自动采集' }}</button>
            <button class="btn btn-sm" @click="triggerSimulate(false)"><RefreshCw :size="12" /> 采集一轮</button>
            <button class="btn btn-sm warn-btn" @click="triggerSimulate(true)"><Flame :size="12" /> 告警联动测试</button>
          </div>
        </section>

        <!-- 实时表计与虚拟公式点位网格 -->
        <section class="meter-grid">
          <div
            v-for="p in points"
            :key="p.id"
            class="panel meter-card"
            :class="{ alarm: p.alarmActive, virtual: p.pointType === 'VIRTUAL', selected: selectedPointCodes.includes(p.pointCode) }"
          >
            <div class="mc-top">
              <span class="mono sub">{{ p.pointCode }}</span>
              <span class="badge" :class="p.alarmActive ? 'badge-danger' : p.pointType === 'VIRTUAL' ? 'badge-warn' : 'badge-ok'">
                {{ p.alarmActive ? '超限告警' : p.pointType === 'VIRTUAL' ? '虚拟公式' : '正常' }}
              </span>
            </div>
            <div class="mc-name">{{ p.meterName }}</div>
            <div class="mc-val mono">
              {{ Number(p.latestValue).toFixed(2) }} <span class="mc-unit">{{ p.unit }}</span>
            </div>
            <div class="sub mono" v-if="p.pointType === 'VIRTUAL'">公式：{{ p.formulaExpr }}</div>
            <div class="sub mono" v-else>阈值：[{{ p.alarmMin ?? '-' }} ~ {{ p.alarmMax ?? '-' }}]</div>
            <div class="mc-ops">
              <button class="mini-btn" @click="togglePointCurve(p.pointCode)">
                {{ selectedPointCodes.includes(p.pointCode) ? '✓ 已入曲线' : '+ 加入曲线' }}
              </button>
              <button v-if="p.pointType === 'VIRTUAL'" class="mini-btn" @click="openFormulaModal(p)"><Calculator :size="11" /> 改公式</button>
              <button v-else class="mini-btn" @click="openManualModal(p)"><Sliders :size="11" /> 补录</button>
            </div>
          </div>
        </section>

        <!-- SUBTAB 1: 多粒度趋势曲线 + 实时告警台账 -->
        <template v-if="activeSubTab === 'monitor'">
          <section class="panel box">
            <div class="sec-head">
              <strong>动态趋势集成曲线（虚线为虚拟表计公式衍生曲线，点击上方卡片可增减点位）</strong>
              <div class="op-row">
                <button class="btn btn-sm" :class="{ 'btn-primary': granularity === 'HOUR' }" @click="granularity = 'HOUR'; renderCurves()">24小时粒度</button>
                <button class="btn btn-sm" :class="{ 'btn-primary': granularity === 'DAY' }" @click="granularity = 'DAY'; renderCurves()">7天粒度</button>
                <button class="btn btn-sm" :class="{ 'btn-primary': granularity === 'MONTH' }" @click="granularity = 'MONTH'; renderCurves()">30天粒度</button>
              </div>
            </div>
            <div ref="chartEl" style="width: 100%; height: 300px"></div>
          </section>

          <section class="panel box">
            <div class="sec-head"><strong>实时越限报警日志（{{ alarms.length }}）</strong></div>
            <div class="table-wrap">
              <table class="data-table">
                <thead><tr><th>报警时间</th><th>设备 / 点位</th><th>实测值</th><th>越限规则</th><th>状态</th><th>操作</th></tr></thead>
                <tbody>
                  <tr v-for="a in alarms" :key="a.id">
                    <td class="mono sub nowrap">{{ a.alarmTime?.replace('T', ' ').slice(5, 16) }}</td>
                    <td><strong class="mono">{{ a.equipmentNo }}</strong> · {{ a.meterName }}</td>
                    <td class="mono bold nowrap" style="color: var(--signal-crimson)">{{ a.alarmValue }}</td>
                    <td class="nowrap">{{ a.thresholdDesc }}</td>
                    <td class="nowrap"><span class="badge" :class="a.ackStatus === 'ACKED' ? 'badge-ok' : 'badge-danger'">{{ a.ackStatus === 'ACKED' ? `已确认(${a.ackBy})` : '未确认' }}</span></td>
                    <td class="nowrap">
                      <button v-if="a.ackStatus === 'UNACKED'" class="btn btn-sm btn-primary" @click="ackAlarm(a.id)"><CheckCircle2 :size="12" /> 确认销警</button>
                      <span v-else class="sub">已归档</span>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
          </section>
        </template>

        <!-- SUBTAB 2: 在线统计报表（日报/周报/月报） -->
        <section v-if="activeSubTab === 'report'" class="panel box">
          <div class="sec-head">
            <strong>在线数据分析统计报表（均值 / 最高 / 最低 / 超限次数）</strong>
            <div class="op-row">
              <button class="btn btn-sm" :class="{ 'btn-primary': reportPeriod === 'DAILY' }" @click="reportPeriod = 'DAILY'; loadReport()">日报(24h)</button>
              <button class="btn btn-sm" :class="{ 'btn-primary': reportPeriod === 'WEEKLY' }" @click="reportPeriod = 'WEEKLY'; loadReport()">周报(7d)</button>
              <button class="btn btn-sm" :class="{ 'btn-primary': reportPeriod === 'MONTHLY' }" @click="reportPeriod = 'MONTHLY'; loadReport()">月报(30d)</button>
              <button class="btn btn-sm" @click="exportReport"><Download :size="12" /> 导出CSV</button>
            </div>
          </div>
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>设备编号</th><th>表计点位</th><th>类型</th><th>样本数</th><th>平均值</th><th>最高值</th><th>最低值</th><th>当前值</th><th>超限次数</th></tr></thead>
              <tbody>
                <tr v-for="r in reportRows" :key="r.pointCode">
                  <td class="mono nowrap">{{ r.equipmentNo }}</td>
                  <td class="nowrap"><strong>{{ r.meterName }}</strong> <span class="sub mono">({{ r.unit }})</span></td>
                  <td class="nowrap"><span class="badge" :class="r.pointType === 'VIRTUAL' ? 'badge-warn' : 'badge-info'">{{ r.pointType === 'VIRTUAL' ? '虚拟公式' : r.meterType }}</span></td>
                  <td class="mono">{{ r.sampleCount }}</td>
                  <td class="mono bold">{{ r.avgValue }}</td>
                  <td class="mono">{{ r.maxValue }}</td>
                  <td class="mono">{{ r.minValue }}</td>
                  <td class="mono blue-c bold">{{ r.latestValue }}</td>
                  <td class="mono" :style="{ color: r.exceedCount > 0 ? 'var(--signal-crimson)' : 'var(--signal-emerald)' }">{{ r.exceedCount }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <!-- SUBTAB 3: 4.6.8.3 专家系统故障诊断 -->
        <section v-if="activeSubTab === 'diagnose' && diagnosis" class="panel box">
          <div class="diag-top">
            <div class="score-ring" :class="diagnosis.healthScore >= 85 ? 'good' : diagnosis.healthScore >= 65 ? 'mid' : 'bad'">
              <strong class="mono">{{ diagnosis.healthScore }}</strong>
              <span>健康评分</span>
            </div>
            <div style="flex: 1">
              <h3 style="margin: 0 0 6px">专家诊断结论：{{ diagnosis.healthLevel }}（对象：{{ diagnosis.equipmentNo }}）</h3>
              <div class="sub mono">诊断引擎扫描时间：{{ diagnosis.diagnosedAt }} · 已结合实时水力/机械参数与4S经验库知识图谱推理</div>
            </div>
            <button type="button" class="btn btn-primary btn-sm" :disabled="aiDiagLoading" @click="runAiDeepDiagnose">
              <Sparkles :size="13" /> {{ aiDiagLoading ? 'AI 联合推理中…' : 'AI 大模型深度联合诊断' }}
            </button>
          </div>

          <div v-if="aiDiag" class="ai-diag-box">
            <div class="sec-head">
              <strong><Sparkles :size="13" style="vertical-align: -2px" /> AI 多传感器联合根因与排故 SOP（{{ aiDiag.modelUsed }}）</strong>
              <button type="button" class="btn btn-sm" @click="copyAiWorkOrder">
                <Copy :size="12" /> 复制工单转派摘要
              </button>
            </div>
            <div class="ai-diag-md" v-html="renderMarkdown(aiDiag.diagnosisMarkdown)"></div>
          </div>

          <div class="sec-head" style="margin-top: 14px"><strong>① 实时运行根因与处置建议</strong></div>
          <div v-for="(f, i) in diagnosis.findings" :key="i" class="finding-card" :class="f.severity === 'CRITICAL' ? 'crit' : 'ok'">
            <div class="bold">{{ f.title }} <span class="mono sub">[{{ f.pointCode }}]</span></div>
            <div style="font-size: 12px; margin-top: 4px">{{ f.advice }}</div>
          </div>

          <div class="sec-head" style="margin-top: 14px"><strong>② 匹配推荐4S维修经验知识库参考案例</strong></div>
          <div v-for="c in diagnosis.recommendedCases" :key="c.id" class="case-mini">
            <div><span class="badge badge-info">{{ c.deviceType }}</span> <strong style="margin-left: 6px">{{ c.faultSymptom }}</strong></div>
            <div class="sub" style="margin-top: 4px">方案：{{ c.solutionDetail }}</div>
          </div>
        </section>
      </div>
    </div>

    <!-- 虚拟表计公式修改弹窗 -->
    <div v-if="formulaTarget" class="modal-backdrop" @click.self="formulaTarget = null">
      <div class="modal-box" style="max-width: 500px">
        <div class="modal-head"><h3>实时编辑虚拟表计公式（{{ formulaTarget.meterName }}）</h3><button class="btn btn-sm" @click="formulaTarget = null"><X :size="15" /></button></div>
        <div class="modal-body">
          <div class="sub" style="margin-bottom: 10px">支持点位代码加减乘除与括号运算，如 <code>(POUT_CW01 - PIN_CW01) * 102</code>，保存后立即重算生效。</div>
          <div class="f-item"><label>计算公式表达式 *</label><input v-model="formulaForm.formulaExpr" class="input mono" /></div>
          <div class="grid-2" style="margin-top: 10px">
            <div class="f-item"><label>报警下限</label><input v-model.number="formulaForm.alarmMin" type="number" step="0.1" class="input mono" /></div>
            <div class="f-item"><label>报警上限</label><input v-model.number="formulaForm.alarmMax" type="number" step="0.1" class="input mono" /></div>
          </div>
        </div>
        <div class="modal-foot"><button class="btn" @click="formulaTarget = null">取消</button><button class="btn btn-primary" @click="saveFormula">保存并实时生效</button></div>
      </div>
    </div>

    <!-- 手工补录采集值弹窗 -->
    <div v-if="manualTarget" class="modal-backdrop" @click.self="manualTarget = null">
      <div class="modal-box" style="max-width: 440px">
        <div class="modal-head"><h3>手工补录点位采集值（{{ manualTarget.meterName }}）</h3><button class="btn btn-sm" @click="manualTarget = null"><X :size="15" /></button></div>
        <div class="modal-body">
          <div class="sub" style="margin-bottom: 10px">点位：{{ manualTarget.pointCode }} · 正常区间 [{{ manualTarget.alarmMin ?? '-' }} ~ {{ manualTarget.alarmMax ?? '-' }}] {{ manualTarget.unit }}</div>
          <div class="f-item"><label>最新实测值 *</label><input v-model.number="manualValue" type="number" step="0.01" class="input mono" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="manualTarget = null">取消</button><button class="btn btn-primary" @click="saveManualValue">写入并联动重算</button></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.iot-page { display: flex; flex-direction: column; gap: 14px; }
.alarm-banner { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; padding: 11px 16px; border-radius: 8px; background: #c02a2a; color: #fff; font-size: 13px; }
.ab-left { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.scada-grid { display: grid; grid-template-columns: 236px 1fr; gap: 14px; align-items: start; }
.side-tree { padding: 14px; display: flex; flex-direction: column; gap: 6px; }
.st-title { font-size: 12px; font-weight: 700; color: var(--ink-muted); margin-bottom: 4px; }
.tree-row { display: flex; }
.tree-node { width: 100%; text-align: left; display: flex; align-items: center; gap: 6px; padding: 6px 8px; border: 1px solid transparent; border-radius: 5px; background: transparent; cursor: pointer; font-size: 12px; color: var(--ink-primary); }
.tree-node:hover { background: var(--surface-subtle); }
.tree-node.active { background: var(--accent-hydraulic-soft); border-color: var(--accent-hydraulic); color: var(--accent-hydraulic); font-weight: 700; }
.model-card { padding: 8px 10px; border: 1px solid var(--border-hairline); border-radius: 6px; background: var(--surface-subtle); cursor: pointer; }
.model-card:hover { border-color: var(--accent-hydraulic); }
.main-col { display: flex; flex-direction: column; gap: 14px; min-width: 0; }
.ctrl-bar { padding: 12px 16px; display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; }
.warn-btn { background: #fef2f2; color: #c02a2a; border-color: #fecaca; }
.meter-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(205px, 1fr)); gap: 10px; }
.meter-card { padding: 12px 14px; display: flex; flex-direction: column; gap: 5px; border-top: 3px solid var(--accent-hydraulic); }
.meter-card.virtual { border-top-color: var(--accent-brass); }
.meter-card.alarm { border-top-color: var(--signal-crimson); background: #fff7f7; }
.meter-card.selected { box-shadow: 0 0 0 1px var(--accent-hydraulic); }
.mc-top { display: flex; justify-content: space-between; align-items: center; }
.mc-name { font-size: 12px; font-weight: 700; color: var(--ink-primary); }
.mc-val { font-size: 22px; font-weight: 800; color: var(--ink-primary); }
.mc-unit { font-size: 12px; font-weight: 500; color: var(--ink-muted); }
.mc-ops { display: flex; gap: 5px; margin-top: 4px; flex-wrap: nowrap; }
.mini-btn { display: inline-flex; align-items: center; gap: 3px; font-size: 11px; padding: 3px 7px; border-radius: 4px; border: 1px solid var(--border-hairline); background: var(--surface-subtle); color: var(--ink-secondary); cursor: pointer; white-space: nowrap; }
.mini-btn:hover { border-color: var(--accent-hydraulic); color: var(--accent-hydraulic); }
.box { padding: 16px 18px; }
.sec-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 10px; font-size: 13px; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.blue-c { color: var(--accent-hydraulic); }
.nowrap { white-space: nowrap; }
.op-row { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.diag-top { display: flex; align-items: center; gap: 16px; padding-bottom: 14px; border-bottom: 1px solid var(--border-hairline); }
.score-ring { width: 84px; height: 84px; border-radius: 50%; display: flex; flex-direction: column; align-items: center; justify-content: center; border: 5px solid var(--signal-emerald); color: var(--signal-emerald); flex-shrink: 0; }
.score-ring.mid { border-color: var(--signal-amber); color: var(--signal-amber); }
.score-ring.bad { border-color: var(--signal-crimson); color: var(--signal-crimson); }
.score-ring strong { font-size: 26px; line-height: 1; }
.score-ring span { font-size: 10px; margin-top: 2px; }
.finding-card { padding: 10px 12px; border-radius: 6px; margin-bottom: 8px; border-left: 3px solid var(--signal-emerald); background: var(--signal-emerald-soft); }
.finding-card.crit { border-left-color: var(--signal-crimson); background: var(--signal-crimson-soft); }
.case-mini { padding: 10px 12px; border: 1px solid var(--border-hairline); border-radius: 6px; background: var(--surface-subtle); margin-bottom: 8px; font-size: 12px; }
.ai-diag-box { margin-top: 14px; padding: 14px 16px; border-radius: 12px; border: 1px solid var(--accent-hydraulic-mid); background: var(--accent-hydraulic-soft); }
.ai-diag-md { font-size: 13px; line-height: 1.65; color: var(--ink-primary); }
.ai-diag-md :deep(h3), .ai-diag-md :deep(h4) { margin: 8px 0 6px; font-size: 14px; }
.ai-diag-md :deep(p) { margin: 0 0 6px; }
.ai-diag-md :deep(ul), .ai-diag-md :deep(ol) { margin: 4px 0 8px; padding-left: 18px; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
@media (max-width: 1200px) { .scada-grid { grid-template-columns: 1fr; } .meter-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
</style>
