<script setup lang="ts">
import { computed, nextTick, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  fetchAiConfigApi,
  streamAiChatApi,
  type AiMessageItem,
  type CitationItem,
  type LlmConfigView
} from '@/api/ai'
import { renderMarkdown } from '@/utils/markdown'
import { ArrowUpRight, Bot, RotateCcw, Send, Sparkles, X } from 'lucide-vue-next'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ (e: 'close'): void }>()

const route = useRoute()
const router = useRouter()

const config = ref<LlmConfigView | null>(null)
const sessionKey = ref<string | null>(null)
const messages = ref<AiMessageItem[]>([])
const followUps = ref<string[]>([])
const inputText = ref('')
const streaming = ref(false)
const scrollRef = ref<HTMLElement | null>(null)
let abortCtrl: AbortController | null = null

const currentDomain = computed(() => {
  const p = route.path
  if (p.includes('receivables')) return 'AR'
  if (p.includes('member3')) return 'CONTRACT_BI'
  if (p.includes('member4')) return 'IOT_SERVICE'
  if (p.includes('member2') || p.includes('member1')) return 'SALES_STOCK'
  return 'ALL'
})

const quickPrompts = computed(() => {
  switch (currentDomain.value) {
    case 'AR':
      return [
        '汇总当前全部逾期应收账款，按风险等级排出本周催收顺序',
        '帮我草拟一份针对最大逾期金额客户的正式催款函要点'
      ]
    case 'CONTRACT_BI':
      return [
        '总结当前签约、回款率与生产履约的三大经营风险红灯',
        '列出目前仍在审批中的合同卡点以及待收余额情况'
      ]
    case 'IOT_SERVICE':
      return [
        '排查当前 IoT 超限报警设备，给出联合根因与现场排故步骤',
        '汇总未闭环售后工单，建议 4S 工程师优先派单顺序'
      ]
    case 'SALES_STOCK':
      return [
        '哪些可用呆滞库存可以优先推荐给当前在途商机实现降库？',
        '客户需要 320m³/h、180m 扬程锅炉给水泵，给出选型与报价建议'
      ]
    default:
      return [
        '生成今日全厂经营态势简报（合同、逾期、呆滞与设备告警）',
        '汇总当前逾期应收风险并给出优先催收清单',
        '排查当前 IoT 超限报警点位并给出维保建议'
      ]
  }
})

watch(
  () => props.open,
  async (val) => {
    if (val && !config.value) {
      config.value = await fetchAiConfigApi().catch(() => null)
    }
  }
)

function scrollToBottom() {
  nextTick(() => {
    if (scrollRef.value) {
      scrollRef.value.scrollTop = scrollRef.value.scrollHeight
    }
  })
}

function resetChat() {
  abortCtrl?.abort()
  streaming.value = false
  sessionKey.value = null
  messages.value = []
  followUps.value = []
}

async function sendPrompt(text?: string) {
  const q = (text ?? inputText.value).trim()
  if (!q || streaming.value) return
  inputText.value = ''

  messages.value.push({ role: 'user', content: q })
  const assistantMsg: AiMessageItem = {
    role: 'assistant',
    content: '',
    citations: [],
    streaming: true
  }
  messages.value.push(assistantMsg)
  streaming.value = true
  scrollToBottom()

  abortCtrl = new AbortController()
  try {
    await streamAiChatApi(
      { sessionKey: sessionKey.value, message: q, domain: currentDomain.value },
      {
        onMeta(meta) {
          sessionKey.value = meta.sessionKey
          assistantMsg.citations = meta.citations || []
          followUps.value = meta.followUps || []
        },
        onDelta(chunk) {
          assistantMsg.content += chunk
          scrollToBottom()
        },
        onDone(done) {
          sessionKey.value = done.sessionKey
          assistantMsg.engineMode = done.engineMode
          assistantMsg.modelUsed = done.modelUsed
          assistantMsg.citations = done.citations || assistantMsg.citations
          assistantMsg.streaming = false
          followUps.value = done.followUps || followUps.value
          scrollToBottom()
        },
        onError(msg) {
          assistantMsg.content += `\n\n> 推理提示：${msg}`
          assistantMsg.streaming = false
        }
      },
      abortCtrl.signal
    )
  } catch (err) {
    if ((err as Error).name !== 'AbortError') {
      assistantMsg.content = `请求失败：${(err as Error).message}`
    }
    assistantMsg.streaming = false
  } finally {
    streaming.value = false
  }
}

function goModule(path: string) {
  emit('close')
  router.push(path)
}
</script>

<template>
  <Transition name="copilot-drawer">
    <div
      v-if="open"
      class="copilot-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label="水泵智脑 AI 随行助手"
      @click.self="emit('close')"
    >
      <aside class="copilot-panel">
        <header class="cp-head">
          <div class="cp-brand">
            <span class="cp-badge-ic" aria-hidden="true">
              <Sparkles :size="16" />
            </span>
            <div>
              <h3>水泵智脑 · AI 随行助手</h3>
              <p class="cp-sub">
                {{ config?.activeEngineMode === 'LLM_LIVE' ? `大模型实时推理 · ${config.modelName}` : '本地业务数据智能引擎（可切云端大模型）' }}
              </p>
            </div>
          </div>
          <div class="cp-head-ops">
            <button type="button" class="btn btn-sm" title="开启新对话" @click="resetChat">
              <RotateCcw :size="13" /> 新对话
            </button>
            <button type="button" class="btn btn-sm btn-ghost" @click="goModule('/ai-hub')">
              完整中枢 <ArrowUpRight :size="13" />
            </button>
            <button type="button" class="icon-close" aria-label="关闭 AI 助手" @click="emit('close')">
              <X :size="16" />
            </button>
          </div>
        </header>

        <div ref="scrollRef" class="cp-body">
          <div v-if="!messages.length" class="cp-welcome">
            <div class="cp-welcome-ic"><Bot :size="24" /></div>
            <h4>结合当前页面实时业务数据，随时向我提问</h4>
            <p>已联通客户档案、呆滞库存、四级合同、逾期应收与 IoT 遥测报警库，点击下方快捷问题立即体验：</p>
            <div class="cp-prompts">
              <button
                v-for="p in quickPrompts"
                :key="p"
                type="button"
                class="cp-prompt-btn"
                @click="sendPrompt(p)"
              >
                <span>{{ p }}</span>
                <ArrowUpRight :size="14" class="cp-arr" />
              </button>
            </div>
          </div>

          <div v-for="(msg, idx) in messages" :key="idx" class="cp-msg" :class="msg.role">
            <div class="cp-bubble">
              <div v-if="msg.role === 'user'" class="cp-user-text">{{ msg.content }}</div>
              <template v-else>
                <div class="md-content" v-html="renderMarkdown(msg.content || (msg.streaming ? '正在检索全库业务数据并生成分析…' : ''))"></div>
                <div v-if="msg.citations?.length" class="cp-cites">
                  <button
                    v-for="(c, cIdx) in msg.citations"
                    :key="cIdx"
                    type="button"
                    class="cp-cite-chip"
                    @click="goModule(c.route)"
                  >
                    <strong>{{ c.module }}</strong>
                    <span>{{ c.label }}</span>
                    <ArrowUpRight :size="12" />
                  </button>
                </div>
                <div v-if="!msg.streaming && msg.modelUsed" class="cp-meta">
                  <span class="mono">{{ msg.engineMode === 'LLM_LIVE' ? 'LLM LIVE' : 'LOCAL RAG' }} · {{ msg.modelUsed }}</span>
                </div>
              </template>
            </div>
          </div>

          <div v-if="followUps.length && !streaming" class="cp-followups">
            <span class="cp-fu-label">推荐追问</span>
            <button
              v-for="fu in followUps"
              :key="fu"
              type="button"
              class="cp-fu-chip"
              @click="sendPrompt(fu)"
            >
              {{ fu }}
            </button>
          </div>
        </div>

        <footer class="cp-foot">
          <form class="cp-form" @submit.prevent="sendPrompt()">
            <input
              v-model="inputText"
              type="text"
              class="input cp-input"
              placeholder="输入业务问题，例如：哪笔逾期最紧迫？或询问选型/故障…"
              :disabled="streaming"
            />
            <button type="submit" class="btn btn-primary cp-send" :disabled="streaming || !inputText.trim()">
              <Send :size="14" /> 发送
            </button>
          </form>
        </footer>
      </aside>
    </div>
  </Transition>
</template>

<style scoped>
.copilot-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1200;
  background: var(--surface-backdrop);
  backdrop-filter: saturate(150%) blur(6px);
  display: flex;
  justify-content: flex-end;
}

.copilot-panel {
  width: min(560px, 96vw);
  height: 100vh;
  background: var(--surface-canvas);
  box-shadow: var(--shadow-drawer);
  display: flex;
  flex-direction: column;
  border-left: 1px solid var(--border-hairline);
}

.cp-head {
  padding: 14px 18px;
  background: var(--surface-elevated);
  border-bottom: 1px solid var(--border-hairline);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.cp-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.cp-badge-ic {
  width: 34px;
  height: 34px;
  border-radius: 10px;
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

.cp-brand h3 {
  margin: 0;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-primary);
}

.cp-sub {
  margin: 2px 0 0;
  font-size: 11px;
  color: var(--ink-muted);
}

.cp-head-ops {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.icon-close {
  width: 30px;
  height: 30px;
  border-radius: var(--radius-sm);
  border: 1px solid transparent;
  background: transparent;
  color: var(--ink-muted);
  display: grid;
  place-items: center;
  cursor: pointer;
}

.icon-close:hover {
  background: var(--surface-subtle);
  color: var(--ink-primary);
}

.cp-body {
  flex: 1;
  overflow-y: auto;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.cp-welcome {
  background: var(--surface-elevated);
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-xl);
  padding: 22px 20px;
  box-shadow: var(--shadow-bento);
}

.cp-welcome-ic {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: var(--surface-subtle);
  color: var(--accent-hydraulic);
  display: grid;
  place-items: center;
  margin-bottom: 12px;
}

.cp-welcome h4 {
  margin: 0 0 6px;
  font-size: 15px;
  color: var(--ink-primary);
}

.cp-welcome p {
  margin: 0 0 14px;
  font-size: 12.5px;
  color: var(--ink-secondary);
}

.cp-prompts {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.cp-prompt-btn {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  text-align: left;
  padding: 10px 12px;
  border-radius: 12px;
  border: 1px dashed var(--border-strong);
  background: var(--surface-canvas);
  color: var(--ink-primary);
  font-size: 12.5px;
  cursor: pointer;
  transition: background-color var(--dur-fast) var(--ease-apple),
    border-color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.cp-prompt-btn:hover {
  background: var(--accent-hydraulic-soft);
  border-color: var(--accent-hydraulic);
}

.cp-prompt-btn:active {
  transform: scale(0.985);
}

.cp-arr {
  flex-shrink: 0;
  color: var(--accent-hydraulic);
}

.cp-msg {
  display: flex;
}

.cp-msg.user {
  justify-content: flex-end;
}

.cp-msg.assistant {
  justify-content: flex-start;
}

.cp-bubble {
  max-width: 92%;
  border-radius: 16px;
  padding: 12px 15px;
  font-size: 13px;
  line-height: 1.6;
}

.cp-msg.user .cp-bubble {
  background: var(--ink-primary);
  color: var(--ink-inverse);
  border-bottom-right-radius: 4px;
}

.cp-msg.assistant .cp-bubble {
  background: var(--surface-elevated);
  color: var(--ink-primary);
  border: 1px solid var(--border-subtle);
  box-shadow: var(--shadow-card);
  border-bottom-left-radius: 4px;
}

.cp-cites {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--border-hairline);
}

.cp-cite-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 9px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border-subtle);
  background: var(--surface-canvas);
  color: var(--ink-secondary);
  font-size: 11.5px;
  cursor: pointer;
  transition: border-color var(--dur-fast) var(--ease-apple), color var(--dur-fast) var(--ease-apple);
}

.cp-cite-chip:hover {
  border-color: var(--accent-hydraulic);
  color: var(--accent-hydraulic);
}

.cp-meta {
  margin-top: 8px;
  font-size: 11px;
  color: var(--ink-muted);
}

.cp-followups {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 4px;
}

.cp-fu-label {
  font-size: 11px;
  color: var(--ink-muted);
  margin-right: 2px;
}

.cp-fu-chip {
  padding: 5px 10px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border-subtle);
  background: var(--surface-elevated);
  color: var(--ink-secondary);
  font-size: 12px;
  cursor: pointer;
}

.cp-fu-chip:hover {
  border-color: var(--accent-hydraulic);
  color: var(--accent-hydraulic);
}

.cp-foot {
  padding: 12px 16px;
  background: var(--surface-elevated);
  border-top: 1px solid var(--border-hairline);
}

.cp-form {
  display: flex;
  gap: 8px;
}

.cp-input {
  flex: 1;
}

.cp-send {
  flex-shrink: 0;
}

.copilot-drawer-enter-active,
.copilot-drawer-leave-active {
  transition: opacity var(--dur-med) var(--ease-apple);
}

.copilot-drawer-enter-active .copilot-panel,
.copilot-drawer-leave-active .copilot-panel {
  transition: transform var(--dur-slow) var(--ease-sheet);
}

.copilot-drawer-enter-from,
.copilot-drawer-leave-to {
  opacity: 0;
}

.copilot-drawer-enter-from .copilot-panel,
.copilot-drawer-leave-to .copilot-panel {
  transform: translateX(100%);
}

/* Shared Markdown typography inside AI bubbles */
:deep(.md-h2),
:deep(.md-h3),
:deep(.md-h4) {
  margin: 8px 0 6px;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-primary);
}

:deep(.md-p) {
  margin: 0 0 8px;
}

:deep(.md-p:last-child) {
  margin-bottom: 0;
}

:deep(.md-ul),
:deep(.md-ol) {
  margin: 4px 0 8px;
  padding-left: 18px;
}

:deep(.md-ul li),
:deep(.md-ol li) {
  margin-bottom: 4px;
}

:deep(.md-code) {
  font-family: var(--font-mono);
  font-size: 12px;
  padding: 1px 5px;
  border-radius: 5px;
  background: var(--surface-subtle);
  color: var(--accent-hydraulic);
}

:deep(.md-quote) {
  margin: 8px 0;
  padding: 8px 12px;
  border-left: 3px solid var(--accent-hydraulic);
  background: var(--surface-canvas);
  border-radius: 0 8px 8px 0;
  color: var(--ink-secondary);
  font-size: 12px;
}

:deep(.md-table-wrap) {
  overflow-x: auto;
  margin: 8px 0;
}

:deep(.md-table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
}

:deep(.md-table th),
:deep(.md-table td) {
  border: 1px solid var(--border-subtle);
  padding: 6px 8px;
  text-align: left;
}

:deep(.md-table th) {
  background: var(--surface-subtle);
  font-weight: 600;
}

:deep(.md-hr) {
  border: none;
  border-top: 1px dashed var(--border-hairline);
  margin: 10px 0;
}
</style>
