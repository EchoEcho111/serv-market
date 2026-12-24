import http, { type ApiResponse } from './http'

export interface LlmPreset {
  code: string
  name: string
  baseUrl: string
  model: string
}

export interface LlmConfigView {
  providerCode: string
  providerName: string
  baseUrl: string
  maskedApiKey: string
  hasApiKey: boolean
  modelName: string
  temperature: number
  enabled: boolean
  activeEngineMode: 'LLM_LIVE' | 'LOCAL_RAG'
  presets: LlmPreset[]
}

export interface CitationItem {
  module: string
  label: string
  detail: string
  route: string
}

export interface AiSessionItem {
  id: number
  sessionKey: string
  username: string
  title: string
  domain: string
  createdAt?: string
  updatedAt?: string
}

export interface AiMessageItem {
  id?: number
  role: 'user' | 'assistant'
  content: string
  engineMode?: string
  modelUsed?: string
  citations?: CitationItem[]
  streaming?: boolean
}

export interface AiQuickOptions {
  arPlans: Array<{
    id: number
    arNo: string
    customerName: string
    contractNo: string
    stageName: string
    unpaidAmount: number
    overdueDays: number
    arStatus: string
  }>
  equipments: Array<{
    equipmentNo: string
    equipmentName: string
    model: string
    customerName: string
  }>
}

export interface PumpSelectResult {
  engineMode: string
  modelUsed: string
  latencyMs: number
  recommendedProducts: Array<{
    id: number
    productCode: string
    productName: string
    productType: string
    model: string
    specParams: string
    refPrice: number
    deliveryCycle: string
    matchScore: number
    reasons: string[]
  }>
  matchedStagnants: Array<{
    id: number
    drawingNo: string
    name: string
    model: string
    productCategory: string
    qty: number
    stockAgeDays: number
    flowRate: number | null
    headLift: number | null
    motorPower: number | null
    originalPrice: number
    stagnantPrice: number
    savingAmount: number
    matchScore: number
    reasons: string[]
  }>
  analysisMarkdown: string
}

export interface BiBriefResult {
  engineMode: string
  modelUsed: string
  latencyMs: number
  kpis: Record<string, number>
  briefMarkdown: string
  generatedAt: string
}

export interface CollectionLetterResult {
  engineMode: string
  modelUsed: string
  latencyMs: number
  tone: string
  toneLabel: string
  planSummary: {
    id: number
    arNo: string
    customerName: string
    contractNo: string
    stageName: string
    unpaidAmount: number
    overdueDays: number
    creditLevel: string
  }
  letterMarkdown: string
}

export interface IotAiDiagnoseResult {
  engineMode: string
  modelUsed: string
  latencyMs: number
  equipmentNo: string
  healthScore: number
  healthLevel: string
  alarmPointCount: number
  diagnosisMarkdown: string
  workOrderDraft: string
  diagnosedAt: string
}

export async function fetchAiConfigApi() {
  const { data } = await http.get<ApiResponse<LlmConfigView>>('/ai/config')
  return data.data
}

export async function updateAiConfigApi(payload: {
  providerCode: string
  providerName?: string
  baseUrl: string
  apiKey?: string
  modelName: string
  temperature?: number
  enabled?: boolean
}) {
  const { data } = await http.put<ApiResponse<LlmConfigView>>('/ai/config', payload)
  return data.data
}

export async function testAiConfigApi() {
  const { data } = await http.post<ApiResponse<{
    connected: boolean
    engineMode: string
    model?: string
    latencyMs?: number
    reply?: string
    message: string
  }>>('/ai/config/test', {}, { timeout: 30000 })
  return data.data
}

export async function fetchAiQuickOptionsApi() {
  const { data } = await http.get<ApiResponse<AiQuickOptions>>('/ai/quick-options')
  return data.data
}

export async function fetchAiSessionsApi() {
  const { data } = await http.get<ApiResponse<AiSessionItem[]>>('/ai/sessions')
  return data.data
}

export async function fetchAiSessionMessagesApi(sessionKey: string) {
  const { data } = await http.get<ApiResponse<AiMessageItem[]>>(`/ai/sessions/${encodeURIComponent(sessionKey)}/messages`)
  return data.data
}

export async function deleteAiSessionApi(sessionKey: string) {
  await http.delete(`/ai/sessions/${encodeURIComponent(sessionKey)}`)
}

export async function runPumpSelectApi(payload: {
  requirement: string
  flowRate?: number | null
  headLift?: number | null
  maxBudgetWan?: number | null
  industry?: string
  preferStagnant?: boolean
}) {
  const { data } = await http.post<ApiResponse<PumpSelectResult>>('/ai/pump-select', payload, { timeout: 60000 })
  return data.data
}

export async function runBiBriefApi(payload: {
  areaName?: string
  handlerDept?: string
  focus?: string
}) {
  const { data } = await http.post<ApiResponse<BiBriefResult>>('/ai/bi-brief', payload, { timeout: 60000 })
  return data.data
}

export async function runCollectionLetterApi(payload: {
  planId?: number | null
  tone?: string
}) {
  const { data } = await http.post<ApiResponse<CollectionLetterResult>>('/ai/ar-collection-letter', payload, { timeout: 60000 })
  return data.data
}

export async function runIotAiDiagnoseApi(payload: {
  equipmentNo?: string
  extraSymptom?: string
}) {
  const { data } = await http.post<ApiResponse<IotAiDiagnoseResult>>('/ai/iot-diagnose', payload, { timeout: 60000 })
  return data.data
}

export interface StreamCallbacks {
  onMeta?: (meta: { sessionKey: string; intent: string; citations: CitationItem[]; followUps: string[] }) => void
  onDelta?: (text: string) => void
  onDone?: (info: { sessionKey: string; engineMode: string; modelUsed: string; latencyMs: number; citations: CitationItem[]; followUps: string[] }) => void
  onError?: (msg: string) => void
}

export async function streamAiChatApi(
  payload: { sessionKey?: string | null; message: string; domain?: string },
  callbacks: StreamCallbacks,
  signal?: AbortSignal
) {
  const token = localStorage.getItem('cqpb_token')
  const resp = await fetch('/api/ai/chat/stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: JSON.stringify(payload),
    signal
  })

  if (!resp.ok || !resp.body) {
    throw new Error(`智能服务响应异常 (HTTP ${resp.status})`)
  }

  const reader = resp.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''
  let currentEvent = 'message'

  const dispatchBlock = (block: string) => {
    const lines = block.split(/\r?\n/)
    let evt = 'message'
    const dataLines: string[] = []
    for (const raw of lines) {
      if (raw.startsWith('event:')) {
        evt = raw.slice(6).trim()
      } else if (raw.startsWith('data:')) {
        dataLines.push(raw.slice(5).trim())
      }
    }
    if (!dataLines.length) return
    currentEvent = evt
    const joined = dataLines.join('\n')
    try {
      const parsed = JSON.parse(joined)
      if (currentEvent === 'meta') callbacks.onMeta?.(parsed)
      else if (currentEvent === 'delta') callbacks.onDelta?.(parsed.text || '')
      else if (currentEvent === 'done') callbacks.onDone?.(parsed)
      else if (currentEvent === 'error') callbacks.onError?.(parsed.message || '推理失败')
    } catch {
      if (currentEvent === 'delta') callbacks.onDelta?.(joined)
    }
  }

  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    const parts = buffer.split(/\r?\n\r?\n/)
    buffer = parts.pop() || ''
    for (const part of parts) {
      if (part.trim()) dispatchBlock(part)
    }
  }
  if (buffer.trim()) {
    dispatchBlock(buffer)
  }
}
