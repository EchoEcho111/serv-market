<script setup lang="ts">
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  deleteAiSessionApi,
  fetchAiConfigApi,
  fetchAiQuickOptionsApi,
  fetchAiSessionMessagesApi,
  fetchAiSessionsApi,
  runBiBriefApi,
  runCollectionLetterApi,
  runIotAiDiagnoseApi,
  runPumpSelectApi,
  streamAiChatApi,
  testAiConfigApi,
  updateAiConfigApi,
  type AiMessageItem,
  type AiQuickOptions,
  type AiSessionItem,
  type BiBriefResult,
  type CollectionLetterResult,
  type IotAiDiagnoseResult,
  type LlmConfigView,
  type PumpSelectResult
} from '@/api/ai'
import { renderMarkdown } from '@/utils/markdown'
import SegmentedPill, { type SegmentedOption } from '@/components/dot/SegmentedPill.vue'
import DotRingGauge from '@/components/dot/DotRingGauge.vue'
import DotProgressBar from '@/components/dot/DotProgressBar.vue'
import DotSkeleton from '@/components/dot/DotSkeleton.vue'
import {
  Activity,
  ArrowUpRight,
  BarChart3,
  Bot,
  Check,
  Copy,
  Cpu,
  FileText,
  Layers,
  MessageSquarePlus,
  Send,
  Settings2,
  Sparkles,
  Trash2,
  Wifi,
  X
} from 'lucide-vue-next'

defineOptions({ name: 'AiHubView' })

const router = useRouter()

const activeTab = ref<'copilot' | 'selection' | 'finance' | 'iot'>('copilot')
const tabOptions: SegmentedOption[] = [
  { value: 'copilot', label: '全域经营问答' },
  { value: 'selection', label: '智能选型与降库' },
  { value: 'finance', label: '经营简报与催收函' },
  { value: 'iot', label: 'IoT 大模型诊断' }
]

const config = ref<LlmConfigView | null>(null)
const quickOptions = ref<AiQuickOptions>({ arPlans: [], equipments: [] })
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)
const copiedKey = ref('')

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  window.setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3600)
}

async function copyText(key: string, text: string) {
  try {
    await navigator.clipboard.writeText(text)
    copiedKey.value = key
    notify('内容已复制到剪贴板')
    window.setTimeout(() => {
      if (copiedKey.value === key) copiedKey.value = ''
    }, 2000)
  } catch {
    notify('复制失败，请手动选中复制', 'err')
  }
}

// ==================== 1. 大模型配置弹窗 ====================
const cfgModalOpen = ref(false)
const cfgSaving = ref(false)
const cfgTesting = ref(false)
const cfgTestMsg = ref('')
const cfgForm = reactive({
  providerCode: 'DEEPSEEK',
  providerName: 'DeepSeek 深度求索',
  baseUrl: 'https://api.deepseek.com/v1',
  apiKey: '',
  modelName: 'deepseek-chat',
  temperature: 0.35,
  enabled: true
})

function openConfigModal() {
  cfgTestMsg.value = ''
  if (config.value) {
    cfgForm.providerCode = config.value.providerCode
    cfgForm.providerName = config.value.providerName
    cfgForm.baseUrl = config.value.baseUrl
    cfgForm.apiKey = config.value.maskedApiKey || ''
    cfgForm.modelName = config.value.modelName
    cfgForm.temperature = config.value.temperature ?? 0.35
    cfgForm.enabled = config.value.enabled
  }
  cfgModalOpen.value = true
}

function applyPreset(code: string) {
  const p = config.value?.presets.find((x) => x.code === code)
  if (!p) return
  cfgForm.providerCode = p.code
  cfgForm.providerName = p.name
  cfgForm.baseUrl = p.baseUrl
  cfgForm.modelName = p.model
}

async function saveConfig() {
  cfgSaving.value = true
  try {
    config.value = await updateAiConfigApi({
      providerCode: cfgForm.providerCode,
      providerName: cfgForm.providerName,
      baseUrl: cfgForm.baseUrl,
      apiKey: cfgForm.apiKey,
      modelName: cfgForm.modelName,
      temperature: Number(cfgForm.temperature),
      enabled: cfgForm.enabled
    })
    notify('大模型配置已生效')
    cfgModalOpen.value = false
  } catch (e) {
    notify((e as Error).message, 'err')
  } finally {
    cfgSaving.value = false
  }
}

async function clearApiKey() {
  cfgForm.apiKey = '__CLEAR__'
  await saveConfig()
}

async function testConnectivity() {
  cfgTesting.value = true
  cfgTestMsg.value = ''
  try {
    // Save current edits first before testing
    config.value = await updateAiConfigApi({
      providerCode: cfgForm.providerCode,
      providerName: cfgForm.providerName,
      baseUrl: cfgForm.baseUrl,
      apiKey: cfgForm.apiKey,
      modelName: cfgForm.modelName,
      temperature: Number(cfgForm.temperature),
      enabled: cfgForm.enabled
    })
    const res = await testAiConfigApi()
    cfgTestMsg.value = res.message
    notify(res.message, res.connected ? 'ok' : 'err')
  } catch (e) {
    cfgTestMsg.value = (e as Error).message
    notify((e as Error).message, 'err')
  } finally {
    cfgTesting.value = false
  }
}

// ==================== 2. Tab 1：全域经营智脑问答 ====================
const sessions = ref<AiSessionItem[]>([])
const activeSessionKey = ref<string | null>(null)
const chatMessages = ref<AiMessageItem[]>([])
const chatFollowUps = ref<string[]>([])
const chatInput = ref('')
const chatStreaming = ref(false)
const chatScrollEl = ref<HTMLElement | null>(null)

const starterPrompts = [
  { tag: '应收风控', text: '汇总当前所有逾期应收账款，按金额和逾期天数排出本周催收优先清单' },
  { tag: '合同审批', text: '梳理目前所有在管合同的审批卡点与生产五工序履约瓶颈' },
  { tag: '呆滞降库', text: '当前有哪些可用呆滞库存？如何匹配在途商机实现优先降库增效？' },
  { tag: '设备诊断', text: '排查当前 IoT 远程监控的超限报警设备，结合经验库给出排故建议' },
  { tag: '经营全景', text: '生成今日重庆水泵厂全域经营态势速报，指出最需管理层关注的三个问题' },
  { tag: '选型咨询', text: '客户需要 320m³/h、180m 扬程高压锅炉给水泵，请对比库内标准机型与呆滞库存' }
]

async function loadSessions() {
  sessions.value = await fetchAiSessionsApi().catch(() => [])
}

async function selectSession(key: string) {
  activeSessionKey.value = key
  chatMessages.value = await fetchAiSessionMessagesApi(key)
  chatFollowUps.value = []
  nextTick(() => {
    if (chatScrollEl.value) chatScrollEl.value.scrollTop = chatScrollEl.value.scrollHeight
  })
}

function startNewSession() {
  activeSessionKey.value = null
  chatMessages.value = []
  chatFollowUps.value = []
}

async function removeSession(key: string) {
  await deleteAiSessionApi(key)
  if (activeSessionKey.value === key) startNewSession()
  await loadSessions()
  notify('会话已删除')
}

async function sendChat(text?: string) {
  const q = (text ?? chatInput.value).trim()
  if (!q || chatStreaming.value) return
  chatInput.value = ''

  chatMessages.value.push({ role: 'user', content: q })
  const aiMsg: AiMessageItem = { role: 'assistant', content: '', citations: [], streaming: true }
  chatMessages.value.push(aiMsg)
  chatStreaming.value = true

  const scrollBottom = () =>
    nextTick(() => {
      if (chatScrollEl.value) chatScrollEl.value.scrollTop = chatScrollEl.value.scrollHeight
    })
  scrollBottom()

  try {
    await streamAiChatApi(
      { sessionKey: activeSessionKey.value, message: q, domain: 'ALL' },
      {
        onMeta(meta) {
          activeSessionKey.value = meta.sessionKey
          aiMsg.citations = meta.citations || []
          chatFollowUps.value = meta.followUps || []
        },
        onDelta(chunk) {
          aiMsg.content += chunk
          scrollBottom()
        },
        onDone(done) {
          activeSessionKey.value = done.sessionKey
          aiMsg.engineMode = done.engineMode
          aiMsg.modelUsed = done.modelUsed
          aiMsg.citations = done.citations || aiMsg.citations
          aiMsg.streaming = false
          chatFollowUps.value = done.followUps || chatFollowUps.value
          loadSessions()
          scrollBottom()
        },
        onError(msg) {
          aiMsg.content += `\n\n> 推理提示：${msg}`
          aiMsg.streaming = false
        }
      }
    )
  } catch (e) {
    aiMsg.content = `请求异常：${(e as Error).message}`
    aiMsg.streaming = false
  } finally {
    chatStreaming.value = false
  }
}

// ==================== 3. Tab 2：智能泵型选型与呆滞降库匹配 ====================
const selLoading = ref(false)
const selResult = ref<PumpSelectResult | null>(null)
const selForm = reactive({
  requirement: '火电厂超临界机组需要一台高压锅炉给水泵，流量约 320m³/h、扬程 180m，要求高温耐压、交付周期尽量短，预算控制在 180 万以内，优先考虑呆滞库存降本方案。',
  flowRate: 320 as number | null,
  headLift: 180 as number | null,
  maxBudgetWan: 180 as number | null,
  industry: '电力能源',
  preferStagnant: true
})

const selPresets = [
  {
    label: '火电锅炉给水泵',
    requirement: '火电厂超临界机组需要高压锅炉给水泵，流量 320m³/h、扬程 180m，高温高压连续运行，优先匹配呆滞库存缩短交期。',
    flowRate: 320,
    headLift: 180,
    maxBudgetWan: 180,
    industry: '电力能源'
  },
  {
    label: '钢铁冶金除鳞泵',
    requirement: '热轧产线高压除鳞离心泵成套需求，流量 220m³/h、扬程 240m，耐冲击振动、要求附带易损密封备件包。',
    flowRate: 220,
    headLift: 240,
    maxBudgetWan: 150,
    industry: '冶金钢铁'
  },
  {
    label: '海上平台注水泵',
    requirement: '海洋油气平台注水往复泵机组，耐海水腐蚀双相钢材质，流量 150m³/h、出口高压，预算 220 万以内。',
    flowRate: 150,
    headLift: 260,
    maxBudgetWan: 220,
    industry: '石油化工'
  }
]

function applySelPreset(p: (typeof selPresets)[number]) {
  selForm.requirement = p.requirement
  selForm.flowRate = p.flowRate
  selForm.headLift = p.headLift
  selForm.maxBudgetWan = p.maxBudgetWan
  selForm.industry = p.industry
}

async function runPumpSelection() {
  if (!selForm.requirement.trim()) return
  selLoading.value = true
  try {
    selResult.value = await runPumpSelectApi({ ...selForm })
  } catch (e) {
    notify((e as Error).message, 'err')
  } finally {
    selLoading.value = false
  }
}

// ==================== 4. Tab 3：经营决策 AI 简报 & 应收催收函 ====================
const biLoading = ref(false)
const biResult = ref<BiBriefResult | null>(null)
const biForm = reactive({ areaName: 'ALL', handlerDept: 'ALL', focus: '' })

const letterLoading = ref(false)
const letterResult = ref<CollectionLetterResult | null>(null)
const letterForm = reactive({ planId: null as number | null, tone: 'FORMAL' })

async function runBiBrief() {
  biLoading.value = true
  try {
    biResult.value = await runBiBriefApi({ ...biForm })
  } catch (e) {
    notify((e as Error).message, 'err')
  } finally {
    biLoading.value = false
  }
}

async function runCollectionLetter() {
  letterLoading.value = true
  try {
    letterResult.value = await runCollectionLetterApi({
      planId: letterForm.planId,
      tone: letterForm.tone
    })
  } catch (e) {
    notify((e as Error).message, 'err')
  } finally {
    letterLoading.value = false
  }
}

// ==================== 5. Tab 4：IoT 设备大模型深度联合诊断 ====================
const iotLoading = ref(false)
const iotResult = ref<IotAiDiagnoseResult | null>(null)
const iotForm = reactive({
  equipmentNo: 'ALL',
  extraSymptom: ''
})

async function runIotDiagnose() {
  iotLoading.value = true
  try {
    iotResult.value = await runIotAiDiagnoseApi({ ...iotForm })
  } catch (e) {
    notify((e as Error).message, 'err')
  } finally {
    iotLoading.value = false
  }
}

function fmtWan(v: number | null | undefined) {
  return (Number(v || 0) / 10000).toFixed(2)
}

const engineLabel = computed(() => {
  if (!config.value) return '正在探测引擎…'
  return config.value.activeEngineMode === 'LLM_LIVE'
    ? `大模型实时推理 · ${config.value.providerName} (${config.value.modelName})`
    : `本地业务增强引擎 · 可随时接入云端大模型`
})

onMounted(async () => {
  const [cfg, opts] = await Promise.all([
    fetchAiConfigApi().catch(() => null),
    fetchAiQuickOptionsApi().catch(() => ({ arPlans: [], equipments: [] })),
    loadSessions()
  ])
  config.value = cfg
  quickOptions.value = opts
  if (opts.arPlans.length) {
    letterForm.planId = opts.arPlans[0].id
  }
})
</script>

<template>
  <div class="ai-hub">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">
      {{ toast.text }}
    </div>

    <!-- Top Bento Hero Bar -->
    <section class="bento-card ai-hero">
      <div class="ah-left">
        <div class="ah-badge">
          <Sparkles :size="14" />
          <span>水泵智脑 · Enterprise LLM</span>
        </div>
        <h2>AI 智能决策与业务协同中枢</h2>
        <p>融合大语言模型与实时业务数据库检索（RAG），覆盖经营问答、智能水力选型降库、财务风控催收与 IoT 设备深度诊断四大场景。</p>
      </div>
      <div class="ah-right">
        <div class="engine-pill" :class="{ live: config?.activeEngineMode === 'LLM_LIVE' }">
          <span class="e-dot"></span>
          <span>{{ engineLabel }}</span>
        </div>
        <div class="ah-actions">
          <button type="button" class="btn btn-primary btn-pill" @click="openConfigModal">
            <Settings2 :size="14" /> 模型配置与接入
          </button>
        </div>
      </div>
    </section>

    <!-- 4-Scenario Segmented Switcher -->
    <div class="tab-shell">
      <SegmentedPill v-model="activeTab" :options="tabOptions" />
    </div>

    <!-- ==================== TAB 1: 全域经营智脑问答 ==================== -->
    <section v-if="activeTab === 'copilot'" class="copilot-layout">
      <aside class="bento-card session-rail">
        <div class="sr-head">
          <strong>对话历史</strong>
          <button type="button" class="btn btn-sm btn-primary btn-pill" @click="startNewSession">
            <MessageSquarePlus :size="13" /> 新对话
          </button>
        </div>
        <div class="sr-list">
          <div
            v-for="s in sessions"
            :key="s.sessionKey"
            class="sr-item"
            :class="{ active: activeSessionKey === s.sessionKey }"
            @click="selectSession(s.sessionKey)"
          >
            <span class="sr-title">{{ s.title }}</span>
            <button
              type="button"
              class="sr-del"
              title="删除会话"
              @click.stop="removeSession(s.sessionKey)"
            >
              <Trash2 :size="13" />
            </button>
          </div>
          <div v-if="!sessions.length" class="sr-empty">暂无历史会话，提问后自动保存</div>
        </div>
      </aside>

      <div class="bento-card chat-stage">
        <div ref="chatScrollEl" class="chat-scroll">
          <div v-if="!chatMessages.length" class="chat-empty">
            <div class="ce-ic"><Bot :size="26" /></div>
            <h3>直接用自然语言查询与分析全厂业务</h3>
            <p>支持实时检索合同、逾期应收、客户档案、呆滞库存、4S 台账及 IoT 实时传感器数据，点击下方场景即可开始：</p>
            <div class="starter-grid">
              <button
                v-for="sp in starterPrompts"
                :key="sp.text"
                type="button"
                class="starter-card"
                @click="sendChat(sp.text)"
              >
                <span class="badge badge-info">{{ sp.tag }}</span>
                <span class="sc-txt">{{ sp.text }}</span>
                <ArrowUpRight :size="14" class="sc-arr" />
              </button>
            </div>
          </div>

          <div v-for="(msg, idx) in chatMessages" :key="idx" class="msg-row" :class="msg.role">
            <div class="msg-bubble">
              <div v-if="msg.role === 'user'">{{ msg.content }}</div>
              <template v-else>
                <div class="md-content" v-html="renderMarkdown(msg.content || (msg.streaming ? '正在检索业务数据库并推理…' : ''))"></div>
                <div v-if="msg.citations?.length" class="cite-row">
                  <span class="cite-lbl">数据依据</span>
                  <button
                    v-for="(c, cIdx) in msg.citations"
                    :key="cIdx"
                    type="button"
                    class="cite-pill"
                    @click="router.push(c.route)"
                  >
                    <strong>{{ c.module }}</strong>
                    <span>{{ c.label }} · {{ c.detail }}</span>
                    <ArrowUpRight :size="12" />
                  </button>
                </div>
                <div v-if="!msg.streaming && msg.modelUsed" class="msg-foot mono">
                  {{ msg.engineMode === 'LLM_LIVE' ? '大模型实时生成' : '本地业务 RAG 引擎' }} · {{ msg.modelUsed }}
                </div>
              </template>
            </div>
          </div>

          <div v-if="chatFollowUps.length && !chatStreaming" class="fu-row">
            <span class="fu-lbl">推荐追问：</span>
            <button v-for="fu in chatFollowUps" :key="fu" type="button" class="fu-btn" @click="sendChat(fu)">
              {{ fu }}
            </button>
          </div>
        </div>

        <form class="chat-composer" @submit.prevent="sendChat()">
          <input
            v-model="chatInput"
            type="text"
            class="input cc-input"
            placeholder="输入您想分析的经营、选型、合同或设备故障问题，按回车发送…"
            :disabled="chatStreaming"
          />
          <button type="submit" class="btn btn-primary btn-pill" :disabled="chatStreaming || !chatInput.trim()">
            <Send :size="14" /> {{ chatStreaming ? '生成中…' : '发送提问' }}
          </button>
        </form>
      </div>
    </section>

    <!-- ==================== TAB 2: 智能泵型选型与呆滞降库匹配 ==================== -->
    <section v-if="activeTab === 'selection'" class="split-2-ai">
      <div class="bento-card ai-card">
        <div class="card-head">
          <div>
            <h3><Layers :size="16" /> 客户工况需求输入</h3>
            <p class="sub">自动比对产品档案与呆滞库存七项技术参数，兼顾水力选型与降库增效</p>
          </div>
        </div>
        <div class="preset-chips">
          <span class="sub">典型工况预设：</span>
          <button v-for="p in selPresets" :key="p.label" type="button" class="mini-pill" @click="applySelPreset(p)">
            {{ p.label }}
          </button>
        </div>
        <div class="form-stack">
          <label class="field-lbl">自然语言工况与商务要求</label>
          <textarea v-model="selForm.requirement" rows="4" class="textarea" placeholder="描述流量、扬程、介质温度、行业场景、交期或预算要求…"></textarea>
          <div class="form-grid-2">
            <div>
              <label class="field-lbl">目标流量 (m³/h)</label>
              <input v-model.number="selForm.flowRate" type="number" class="input full" />
            </div>
            <div>
              <label class="field-lbl">目标扬程 (m)</label>
              <input v-model.number="selForm.headLift" type="number" class="input full" />
            </div>
            <div>
              <label class="field-lbl">预算上限 (万元)</label>
              <input v-model.number="selForm.maxBudgetWan" type="number" class="input full" />
            </div>
            <div>
              <label class="field-lbl">所属行业</label>
              <input v-model="selForm.industry" type="text" class="input full" />
            </div>
          </div>
          <button type="button" class="btn btn-primary btn-pill" :disabled="selLoading" @click="runPumpSelection">
            <Sparkles :size="14" /> {{ selLoading ? 'AI 正在匹配机型与呆滞库存…' : '一键生成选型与降库报价方案' }}
          </button>
        </div>
      </div>

      <div class="bento-card ai-card">
        <div class="card-head">
          <div>
            <h3>智能匹配结果与报价建议</h3>
            <p class="sub" v-if="selResult">{{ selResult.engineMode === 'LLM_LIVE' ? '大模型实时推理' : '水力参数匹配引擎' }} · {{ selResult.modelUsed }} · {{ selResult.latencyMs }}ms</p>
          </div>
          <button v-if="selResult" type="button" class="btn btn-sm" @click="copyText('sel', selResult.analysisMarkdown)">
            <Check v-if="copiedKey === 'sel'" :size="13" />
            <Copy v-else :size="13" />
            复制方案
          </button>
        </div>

        <DotSkeleton v-if="selLoading" :rows="5" />

        <div v-else-if="selResult" class="sel-result">
          <div class="sub-sec-title">推荐标准机型（Top 3）</div>
          <div class="match-list">
            <div v-for="p in selResult.recommendedProducts" :key="p.id" class="match-row">
              <div class="mr-top">
                <div>
                  <strong>{{ p.productName }}</strong>
                  <span class="mono sub"> · {{ p.model }}</span>
                </div>
                <span class="badge badge-info mono">匹配 {{ p.matchScore }}%</span>
              </div>
              <DotProgressBar :percent="p.matchScore" :dot-count="22" tone="cobalt" />
              <div class="mr-meta">
                <span>参考价 <strong class="mono">¥{{ fmtWan(p.refPrice) }}万</strong></span>
                <span>交期 {{ p.deliveryCycle }}</span>
                <span class="sub">{{ p.reasons.join('；') }}</span>
              </div>
            </div>
          </div>

          <div class="sub-sec-title" style="margin-top: 16px">可优先消纳呆滞库存（降本提效）</div>
          <div class="match-list">
            <div v-for="s in selResult.matchedStagnants" :key="s.id" class="match-row">
              <div class="mr-top">
                <div>
                  <strong class="mono">{{ s.drawingNo }}</strong> · {{ s.name }}
                </div>
                <span class="badge badge-ok mono">直省 ¥{{ fmtWan(s.savingAmount) }}万</span>
              </div>
              <div class="mr-meta">
                <span>降库价 <strong class="mono">¥{{ fmtWan(s.stagnantPrice) }}万</strong>（原价 ¥{{ fmtWan(s.originalPrice) }}万）</span>
                <span>库龄 {{ s.stockAgeDays }} 天 · 现存 {{ s.qty }} 件</span>
              </div>
            </div>
          </div>

          <div class="md-box">
            <div class="md-content" v-html="renderMarkdown(selResult.analysisMarkdown)"></div>
          </div>
        </div>

        <div v-else class="empty-hint">
          输入工况或点击左侧预设，一键匹配库内水泵产品与可消纳呆滞库存。
        </div>
      </div>
    </section>

    <!-- ==================== TAB 3: 经营决策简报 & 应收催收函 ==================== -->
    <section v-if="activeTab === 'finance'" class="split-2-ai">
      <!-- 经营决策 AI 复盘简报 -->
      <div class="bento-card ai-card">
        <div class="card-head">
          <div>
            <h3><BarChart3 :size="16" /> 经营决策 AI 复盘简报</h3>
            <p class="sub">实时汇总签约、回款、账龄与生产五工序数据，生成管理层决策结论</p>
          </div>
          <button v-if="biResult" type="button" class="btn btn-sm" @click="copyText('bi', biResult.briefMarkdown)">
            <Check v-if="copiedKey === 'bi'" :size="13" />
            <Copy v-else :size="13" />
            复制简报
          </button>
        </div>

        <div class="inline-controls">
          <input v-model="biForm.focus" type="text" class="input flex-1" placeholder="可选：补充管理层关注重点（如现金流、逾期或西南片区）" />
          <button type="button" class="btn btn-primary btn-pill" :disabled="biLoading" @click="runBiBrief">
            <Sparkles :size="14" /> {{ biLoading ? '生成中…' : '一键生成经营简报' }}
          </button>
        </div>

        <DotSkeleton v-if="biLoading" :rows="5" />
        <div v-else-if="biResult" class="md-box">
          <div class="res-meta mono">
            {{ biResult.engineMode === 'LLM_LIVE' ? '大模型实时推理' : 'BI 智能诊断引擎' }} · {{ biResult.modelUsed }} · {{ biResult.generatedAt }}
          </div>
          <div class="md-content" v-html="renderMarkdown(biResult.briefMarkdown)"></div>
        </div>
        <div v-else class="empty-hint">点击上方按钮，自动读取全厂最新 BI 看板指标并生成管理层经营诊断简报。</div>
      </div>

      <!-- 应收账款智能催收函 -->
      <div class="bento-card ai-card">
        <div class="card-head">
          <div>
            <h3><FileText :size="16" /> 应收账款智能催收函与话术</h3>
            <p class="sub">结合客户信用等级、合同条款与逾期天数，按语气等级一键生成规范函件</p>
          </div>
          <button v-if="letterResult" type="button" class="btn btn-sm" @click="copyText('letter', letterResult.letterMarkdown)">
            <Check v-if="copiedKey === 'letter'" :size="13" />
            <Copy v-else :size="13" />
            复制函件
          </button>
        </div>

        <div class="form-stack">
          <div>
            <label class="field-lbl">选择待收/逾期应收计划</label>
            <select v-model="letterForm.planId" class="select full">
              <option v-for="p in quickOptions.arPlans" :key="p.id" :value="p.id">
                {{ p.customerName }} · {{ p.contractNo }} ({{ p.stageName }} / 未收 ¥{{ fmtWan(p.unpaidAmount) }}万{{ p.overdueDays > 0 ? ` / 逾期${p.overdueDays}天` : '' }})
              </option>
            </select>
          </div>
          <div class="tone-row">
            <button
              v-for="t in [
                { code: 'FRIENDLY', label: '友好提醒函' },
                { code: 'FORMAL', label: '正式商务催款函' },
                { code: 'LEGAL', label: '严肃法务预警函' }
              ]"
              :key="t.code"
              type="button"
              class="btn btn-sm btn-pill"
              :class="{ 'btn-primary': letterForm.tone === t.code }"
              @click="letterForm.tone = t.code"
            >
              {{ t.label }}
            </button>
            <button type="button" class="btn btn-primary btn-pill" style="margin-left: auto" :disabled="letterLoading" @click="runCollectionLetter">
              <Sparkles :size="14" /> {{ letterLoading ? '起草中…' : '生成催收函' }}
            </button>
          </div>
        </div>

        <DotSkeleton v-if="letterLoading" :rows="5" />
        <div v-else-if="letterResult" class="md-box">
          <div class="res-meta mono">
            {{ letterResult.toneLabel }} · {{ letterResult.modelUsed }} · {{ letterResult.latencyMs }}ms
          </div>
          <div class="md-content" v-html="renderMarkdown(letterResult.letterMarkdown)"></div>
        </div>
        <div v-else class="empty-hint">选择任意未结清应收计划与函件语气，一键起草正式催款函与电话沟通要点。</div>
      </div>
    </section>

    <!-- ==================== TAB 4: IoT 设备大模型深度联合诊断 ==================== -->
    <section v-if="activeTab === 'iot'" class="iot-ai-layout">
      <div class="bento-card ai-card">
        <div class="card-head">
          <div>
            <h3><Activity :size="16" /> 泵组多参数大模型联合故障诊断</h3>
            <p class="sub">联动实时表计遥测、虚拟扬程公式、越限报警日志、4S 台账与历史维修经验库</p>
          </div>
          <button type="button" class="btn btn-sm btn-ghost" @click="router.push('/member4/iot-monitor')">
            前往实时监控 <ArrowUpRight :size="13" />
          </button>
        </div>

        <div class="iot-controls">
          <select v-model="iotForm.equipmentNo" class="select">
            <option value="ALL">全部在线监测机组（全厂扫描）</option>
            <option v-for="eq in quickOptions.equipments" :key="eq.equipmentNo" :value="eq.equipmentNo">
              {{ eq.equipmentNo }} · {{ eq.equipmentName }} ({{ eq.customerName }})
            </option>
          </select>
          <input
            v-model="iotForm.extraSymptom"
            type="text"
            class="input flex-1"
            placeholder="可选：补充现场观察现象（如：轴承箱异响、出口压力波动、冷却水回水偏热…）"
          />
          <button type="button" class="btn btn-primary btn-pill" :disabled="iotLoading" @click="runIotDiagnose">
            <Cpu :size="14" /> {{ iotLoading ? '深度诊断中…' : '启动 AI 联合诊断' }}
          </button>
        </div>

        <DotSkeleton v-if="iotLoading" :rows="6" />

        <div v-else-if="iotResult" class="iot-res-grid">
          <div class="iot-score-col">
            <DotRingGauge
              :percent="iotResult.healthScore"
              :value-number="iotResult.healthScore"
              :decimals="0"
              top-label="健康评分"
              unit-text="分"
              :bottom-label="iotResult.healthLevel"
              :size="152"
            />
            <div class="iot-stat-lines">
              <div class="isl-row"><span>诊断对象</span><strong class="mono">{{ iotResult.equipmentNo }}</strong></div>
              <div class="isl-row"><span>当前超限点位</span><strong class="mono">{{ iotResult.alarmPointCount }} 个</strong></div>
              <div class="isl-row"><span>推理引擎</span><strong class="mono">{{ iotResult.modelUsed }}</strong></div>
            </div>

            <div class="wo-draft">
              <div class="wo-head">
                <strong>一键转派售后工单摘要</strong>
                <button type="button" class="btn btn-sm" @click="copyText('wo', iotResult.workOrderDraft)">
                  <Check v-if="copiedKey === 'wo'" :size="12" />
                  <Copy v-else :size="12" />
                  复制摘要
                </button>
              </div>
              <p>{{ iotResult.workOrderDraft }}</p>
              <button type="button" class="btn btn-sm btn-ghost" @click="router.push('/member4/orders')">
                前往售后工单派发 <ArrowUpRight :size="13" />
              </button>
            </div>
          </div>

          <div class="md-box" style="margin-top: 0">
            <div class="res-meta mono">诊断时间：{{ iotResult.diagnosedAt }} · 耗时 {{ iotResult.latencyMs }}ms</div>
            <div class="md-content" v-html="renderMarkdown(iotResult.diagnosisMarkdown)"></div>
          </div>
        </div>

        <div v-else class="empty-hint">选择目标机组并点击「启动 AI 联合诊断」，系统将基于实时传感器读数与历史维修案例输出根因推演与排故 SOP。</div>
      </div>
    </section>

    <!-- ==================== 大模型接入配置 Modal ==================== -->
    <Transition name="apple-modal">
      <div v-if="cfgModalOpen" class="modal-backdrop" @click.self="cfgModalOpen = false">
        <div class="modal-box" style="max-width: 580px">
          <div class="modal-head">
            <h3>大模型接入配置（OpenAI 兼容协议）</h3>
            <button type="button" class="btn btn-sm" @click="cfgModalOpen = false"><X :size="14" /></button>
          </div>
          <div class="modal-body">
            <div class="sub" style="margin-bottom: 10px">点击下方厂商一键填入预设地址与推荐模型；支持 DeepSeek、通义千问、智谱、硅基流动、OpenAI 及本地 Ollama：</div>
            <div class="preset-grid">
              <button
                v-for="p in config?.presets || []"
                :key="p.code"
                type="button"
                class="preset-tile"
                :class="{ active: cfgForm.providerCode === p.code }"
                @click="applyPreset(p.code)"
              >
                <strong>{{ p.name }}</strong>
                <span class="mono">{{ p.model }}</span>
              </button>
            </div>

            <div class="form-stack" style="margin-top: 14px">
              <div>
                <label class="field-lbl">API Base URL</label>
                <input v-model="cfgForm.baseUrl" type="text" class="input full mono" placeholder="https://api.deepseek.com/v1" />
              </div>
              <div class="form-grid-2">
                <div>
                  <label class="field-lbl">模型名称 (Model)</label>
                  <input v-model="cfgForm.modelName" type="text" class="input full mono" placeholder="deepseek-chat" />
                </div>
                <div>
                  <label class="field-lbl">采样温度 (0.0 ~ 1.2)</label>
                  <input v-model.number="cfgForm.temperature" type="number" step="0.05" min="0" max="1.2" class="input full mono" />
                </div>
              </div>
              <div>
                <label class="field-lbl">API Key（本地 Ollama 可留空；未填时自动启用内置业务增强引擎）</label>
                <div class="inline-controls">
                  <input v-model="cfgForm.apiKey" type="password" class="input flex-1 mono" placeholder="sk-..." autocomplete="off" />
                  <button v-if="config?.hasApiKey" type="button" class="btn btn-sm" @click="clearApiKey">清空 Key</button>
                </div>
              </div>
              <div v-if="cfgTestMsg" class="test-banner">{{ cfgTestMsg }}</div>
            </div>
          </div>
          <div class="modal-foot">
            <button type="button" class="btn" :disabled="cfgTesting" @click="testConnectivity">
              <Wifi :size="14" /> {{ cfgTesting ? '探测中…' : '保存并测试连通' }}
            </button>
            <button type="button" class="btn btn-primary" :disabled="cfgSaving" @click="saveConfig">
              {{ cfgSaving ? '保存中…' : '保存配置' }}
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.ai-hub {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.ai-hero {
  padding: 20px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.ah-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  border-radius: var(--radius-pill);
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 8px;
}

.ai-hero h2 {
  margin: 0 0 6px;
  font-size: 20px;
  font-weight: 700;
}

.ai-hero p {
  margin: 0;
  color: var(--ink-secondary);
  font-size: 13px;
  max-width: 680px;
}

.ah-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
}

.engine-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  border-radius: var(--radius-pill);
  background: var(--surface-subtle);
  color: var(--ink-secondary);
  font-size: 12px;
  font-weight: 500;
}

.engine-pill.live {
  background: var(--signal-emerald-soft);
  color: var(--signal-emerald);
}

.e-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--accent-hydraulic);
}

.engine-pill.live .e-dot {
  background: var(--signal-emerald);
}

.tab-shell {
  max-width: 640px;
}

/* Tab 1: Copilot Layout */
.copilot-layout {
  display: grid;
  grid-template-columns: 248px minmax(0, 1fr);
  gap: var(--space-4);
  min-height: 600px;
}

.session-rail {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  max-height: 680px;
}

.sr-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sr-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.sr-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 9px 10px;
  border-radius: 10px;
  cursor: pointer;
  color: var(--ink-secondary);
  font-size: 12.5px;
  transition: background-color var(--dur-fast) var(--ease-apple);
}

.sr-item:hover {
  background: var(--surface-subtle);
  color: var(--ink-primary);
}

.sr-item.active {
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  font-weight: 600;
}

.sr-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sr-del {
  border: none;
  background: transparent;
  color: var(--ink-muted);
  cursor: pointer;
  padding: 2px;
  opacity: 0.6;
}

.sr-del:hover {
  color: var(--signal-crimson);
  opacity: 1;
}

.sr-empty {
  color: var(--ink-muted);
  font-size: 12px;
  padding: 16px 4px;
  text-align: center;
}

.chat-stage {
  display: flex;
  flex-direction: column;
  height: 680px;
  overflow: hidden;
}

.chat-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 20px 22px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.chat-empty {
  margin: auto 0;
  text-align: center;
  padding: 12px;
}

.ce-ic {
  width: 52px;
  height: 52px;
  margin: 0 auto 12px;
  border-radius: 16px;
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  display: grid;
  place-items: center;
}

.chat-empty h3 {
  margin: 0 0 6px;
  font-size: 17px;
}

.chat-empty p {
  margin: 0 auto 18px;
  color: var(--ink-secondary);
  font-size: 13px;
  max-width: 560px;
}

.starter-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  text-align: left;
}

.starter-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 12px 14px;
  border-radius: 14px;
  border: 1px dashed var(--border-strong);
  background: var(--surface-canvas);
  cursor: pointer;
  position: relative;
  transition: border-color var(--dur-fast) var(--ease-apple),
    background-color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.starter-card:hover {
  border-color: var(--accent-hydraulic);
  background: var(--accent-hydraulic-soft);
}

.starter-card:active {
  transform: scale(0.985);
}

.sc-txt {
  font-size: 12.5px;
  color: var(--ink-primary);
  line-height: 1.45;
  padding-right: 16px;
}

.sc-arr {
  position: absolute;
  top: 12px;
  right: 12px;
  color: var(--accent-hydraulic);
}

.msg-row {
  display: flex;
}

.msg-row.user {
  justify-content: flex-end;
}

.msg-row.assistant {
  justify-content: flex-start;
}

.msg-bubble {
  max-width: 86%;
  padding: 13px 16px;
  border-radius: 16px;
  font-size: 13.5px;
  line-height: 1.65;
}

.msg-row.user .msg-bubble {
  background: var(--ink-primary);
  color: var(--ink-inverse);
  border-bottom-right-radius: 4px;
}

.msg-row.assistant .msg-bubble {
  background: var(--surface-canvas);
  color: var(--ink-primary);
  border: 1px solid var(--border-subtle);
  border-bottom-left-radius: 4px;
}

.cite-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed var(--border-hairline);
}

.cite-lbl {
  font-size: 11px;
  color: var(--ink-muted);
}

.cite-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 10px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border-subtle);
  background: var(--surface-elevated);
  color: var(--ink-secondary);
  font-size: 11.5px;
  cursor: pointer;
}

.cite-pill:hover {
  border-color: var(--accent-hydraulic);
  color: var(--accent-hydraulic);
}

.msg-foot {
  margin-top: 8px;
  font-size: 11px;
  color: var(--ink-muted);
}

.fu-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.fu-lbl {
  font-size: 11.5px;
  color: var(--ink-muted);
}

.fu-btn {
  padding: 5px 11px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border-subtle);
  background: var(--surface-elevated);
  color: var(--ink-secondary);
  font-size: 12px;
  cursor: pointer;
}

.fu-btn:hover {
  border-color: var(--accent-hydraulic);
  color: var(--accent-hydraulic);
}

.chat-composer {
  padding: 14px 18px;
  border-top: 1px solid var(--border-hairline);
  background: var(--surface-elevated);
  display: flex;
  gap: 10px;
}

.cc-input {
  flex: 1;
}

/* Tab 2 & 3 Split Grid */
.split-2-ai {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-4);
  align-items: start;
}

.ai-card {
  padding: 20px 22px;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.card-head h3 {
  margin: 0;
  font-size: 15.5px;
  display: flex;
  align-items: center;
  gap: 7px;
}

.sub {
  font-size: 12px;
  color: var(--ink-muted);
  margin: 3px 0 0;
}

.preset-chips {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-bottom: 12px;
}

.mini-pill {
  padding: 4px 10px;
  border-radius: var(--radius-pill);
  border: 1px dashed var(--border-strong);
  background: var(--surface-canvas);
  color: var(--ink-secondary);
  font-size: 12px;
  cursor: pointer;
}

.mini-pill:hover {
  border-color: var(--accent-hydraulic);
  color: var(--accent-hydraulic);
  background: var(--accent-hydraulic-soft);
}

.form-stack {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.form-grid-2 {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.field-lbl {
  display: block;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-secondary);
  margin-bottom: 5px;
}

.full {
  width: 100%;
}

.flex-1 {
  flex: 1;
}

.inline-controls {
  display: flex;
  gap: 8px;
  align-items: center;
}

.tone-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.sub-sec-title {
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-secondary);
  margin-bottom: 8px;
}

.match-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.match-row {
  padding: 10px 0;
  border-bottom: 1px dashed var(--border-hairline);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.match-row:last-child {
  border-bottom: none;
}

.mr-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.mr-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  font-size: 12px;
  color: var(--ink-secondary);
}

.md-box {
  margin-top: 14px;
  padding: 14px 16px;
  border-radius: 14px;
  background: var(--surface-canvas);
  border: 1px solid var(--border-subtle);
}

.res-meta {
  font-size: 11px;
  color: var(--ink-muted);
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px dashed var(--border-hairline);
}

.empty-hint {
  margin-top: 16px;
  padding: 36px 20px;
  text-align: center;
  color: var(--ink-muted);
  font-size: 13px;
  border-radius: 14px;
  border: 1px dashed var(--border-strong);
  background: var(--surface-canvas);
}

/* Tab 4: IoT AI */
.iot-controls {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.iot-res-grid {
  display: grid;
  grid-template-columns: 280px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

.iot-score-col {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.iot-stat-lines {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding-top: 10px;
  border-top: 1px dashed var(--border-hairline);
}

.isl-row {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  color: var(--ink-secondary);
}

.wo-draft {
  width: 100%;
  padding: 12px;
  border-radius: 14px;
  background: var(--surface-canvas);
  border: 1px dashed var(--border-strong);
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.wo-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12.5px;
}

.wo-draft p {
  margin: 0;
  font-size: 12px;
  color: var(--ink-secondary);
  line-height: 1.55;
}

/* Config Modal */
.preset-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.preset-tile {
  padding: 10px 12px;
  border-radius: 10px;
  border: 1px solid var(--border-subtle);
  background: var(--surface-canvas);
  text-align: left;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.preset-tile strong {
  font-size: 12.5px;
  color: var(--ink-primary);
}

.preset-tile span {
  font-size: 11px;
  color: var(--ink-muted);
}

.preset-tile.active {
  border-color: var(--accent-hydraulic);
  background: var(--accent-hydraulic-soft);
}

.test-banner {
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--surface-subtle);
  color: var(--ink-primary);
  font-size: 12.5px;
}

/* Markdown Typography */
:deep(.md-h2),
:deep(.md-h3),
:deep(.md-h4) {
  margin: 10px 0 6px;
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink-primary);
}

:deep(.md-p) {
  margin: 0 0 8px;
  font-size: 13.5px;
  line-height: 1.65;
}

:deep(.md-ul),
:deep(.md-ol) {
  margin: 4px 0 10px;
  padding-left: 20px;
  font-size: 13.5px;
  line-height: 1.65;
}

:deep(.md-ul li),
:deep(.md-ol li) {
  margin-bottom: 4px;
}

:deep(.md-code) {
  font-family: var(--font-mono);
  font-size: 12px;
  padding: 1px 6px;
  border-radius: 5px;
  background: var(--surface-subtle);
  color: var(--accent-hydraulic);
}

:deep(.md-quote) {
  margin: 8px 0;
  padding: 8px 12px;
  border-left: 3px solid var(--accent-hydraulic);
  background: var(--surface-elevated);
  border-radius: 0 8px 8px 0;
  color: var(--ink-secondary);
  font-size: 12.5px;
}

:deep(.md-table-wrap) {
  overflow-x: auto;
  margin: 10px 0;
}

:deep(.md-table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 12.5px;
}

:deep(.md-table th),
:deep(.md-table td) {
  border: 1px solid var(--border-subtle);
  padding: 7px 10px;
  text-align: left;
}

:deep(.md-table th) {
  background: var(--surface-subtle);
  font-weight: 600;
}

:deep(.md-hr) {
  border: none;
  border-top: 1px dashed var(--border-hairline);
  margin: 12px 0;
}

@media (max-width: 1024px) {
  .copilot-layout,
  .split-2-ai,
  .iot-res-grid {
    grid-template-columns: minmax(0, 1fr);
  }
  .session-rail {
    max-height: 200px;
  }
  .starter-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
