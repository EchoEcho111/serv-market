import http, { type ApiResponse } from './http'

export interface ServiceTrackRow {
  id: number
  orderId: number
  equipmentNo?: string
  handlerName: string
  trackTime: string
  faultReason: string
  solution: string
  replacedParts?: string
  externalPart: boolean
  externalVendor?: string
  externalModel?: string
  attachmentName?: string
  attachmentStoredName?: string
}

export interface EquipmentRow {
  id: number
  equipmentNo: string
  equipmentName: string
  model: string
  productType: string
  contractNo?: string
  customerName: string
  manufactureDate?: string
  factoryDate?: string
  warrantyExpireDate?: string
  inWarranty?: boolean
  runParamsJson?: string
  partsConfigJson?: string
  remark?: string
  repairCount?: number
  externalFaultCount?: number
}

export interface ServiceOrderRow {
  id: number
  orderNo: string
  serviceType: 'FAULT' | 'INSTALL' | 'PAID' | 'WARRANTY' | string
  contractId?: number
  contractNo?: string
  contractName?: string
  customerId?: number
  customerName: string
  region?: string
  serviceTime: string
  requestDesc: string
  planFileName?: string
  planStoredName?: string
  partsFileName?: string
  partsStoredName?: string
  auditStatus: string
  auditorName?: string
  auditOpinion?: string
  auditTime?: string
  status: string
  assigneeUsername?: string
  assigneeName?: string
  equipmentNo?: string
  completedTime?: string
  evaluatorUsername?: string
  evaluatorName?: string
  evalScore?: number
  evalLevel?: string
  evalRemark?: string
  evalTime?: string
  creatorName?: string
  remark?: string
  trackCount: number
  tracks?: ServiceTrackRow[]
  candidateEquipments?: EquipmentRow[]
}

export interface ReturnPumpRow {
  id: number
  contractNo: string
  contractName: string
  customerName: string
  pumpName: string
  pumpModel: string
  returnTime: string
  repairType: string
  planInfo?: string
  assemblyTime?: string
  expectedShipTime?: string
  progressStage: string
  progressPercent: number
  partsFileName?: string
  teardownFileName?: string
  remark?: string
}

export interface MaintPlanRow {
  id: number
  planScope: 'CATEGORY' | 'EQUIPMENT' | string
  productCategory: string
  equipmentId?: number
  equipmentNo?: string
  equipmentName?: string
  maintCycleDays: number
  maintItems: string
  precautions?: string
  partsList?: string
  nextDueDate: string
  dueAlertStatus: 'NORMAL' | 'DUE_SOON' | 'OVERDUE' | string
  active: boolean
}

export interface ExperienceRow {
  id: number
  deviceType: string
  caseDate: string
  caseType: string
  faultSymptom: string
  solutionDetail: string
  attachmentName?: string
  attachmentStoredName?: string
  authorName?: string
  remark?: string
}

export interface IotSpaceNodeRow {
  id: number
  parentId?: number | null
  nodeType: string
  nodeName: string
  nodeCode: string
  equipmentNo?: string | null
  sortOrder: number
}

export interface IotMeterPointRow {
  id: number
  spaceNodeId?: number
  equipmentNo: string
  meterCode: string
  meterName: string
  meterType: string
  pointCode: string
  pointType: 'REAL' | 'VIRTUAL' | string
  unit?: string
  ratio: number
  collectMode: string
  alarmMin?: number | null
  alarmMax?: number | null
  formulaExpr?: string | null
  latestValue: number
  latestTime?: string
  alarmActive: boolean
}

export interface IotAnalysisModelRow {
  id: number
  modelName: string
  classifyType: string
  groupName: string
  boundPointCodes: string
  description?: string
}

export interface IotAlarmRow {
  id: number
  pointCode: string
  meterName: string
  equipmentNo: string
  alarmValue: number
  thresholdDesc: string
  severity: string
  alarmTime: string
  ackStatus: string
  ackBy?: string
  ackTime?: string
}

// ---- 4.6.1 / 4.6.4 售后工单 ----
export async function searchOrdersApi(params: { keyword?: string; serviceType?: string; status?: string }) {
  const { data } = await http.get<ApiResponse<{
    records: ServiceOrderRow[]
    stats: {
      total: number
      auditingCount: number
      activeCount: number
      waitConfirmCount: number
      evaluatingCount: number
      closedCount: number
      canAuditOrConfirm: boolean
    }
  }>>('/member4/orders', { params })
  return data.data
}

export async function getOrderDetailApi(id: number) {
  const { data } = await http.get<ApiResponse<ServiceOrderRow>>(`/member4/orders/${id}`)
  return data.data
}

export async function createOrderApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<ServiceOrderRow>>('/member4/orders', payload)
  return data.data
}

export async function auditWarrantyApi(id: number, action: 'APPROVE' | 'REJECT', opinion: string) {
  const { data } = await http.post<ApiResponse<ServiceOrderRow>>(`/member4/orders/${id}/audit`, { action, opinion })
  return data.data
}

export async function assignHandlerApi(id: number, assigneeUsername: string) {
  const { data } = await http.post<ApiResponse<ServiceOrderRow>>(`/member4/orders/${id}/assign`, { assigneeUsername })
  return data.data
}

export async function addTrackApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<ServiceOrderRow>>(`/member4/orders/${id}/tracks`, payload)
  return data.data
}

export async function completeOrderApi(id: number, equipmentNo: string, finalNote: string) {
  const { data } = await http.post<ApiResponse<ServiceOrderRow>>(`/member4/orders/${id}/complete`, { equipmentNo, finalNote })
  return data.data
}

export async function assignEvaluatorApi(id: number, evaluatorUsername: string) {
  const { data } = await http.post<ApiResponse<ServiceOrderRow>>(`/member4/orders/${id}/assign-eval`, { evaluatorUsername })
  return data.data
}

export async function evaluateOrderApi(id: number, payload: { evalScore: number; evalLevel: string; evalRemark: string }) {
  const { data } = await http.post<ApiResponse<ServiceOrderRow>>(`/member4/orders/${id}/evaluate`, payload)
  return data.data
}

export async function listAfterSalesContractsApi() {
  const { data } = await http.get<ApiResponse<
    Array<{ id: number; contractNo: string; projectName: string; customerName: string; areaName: string; totalAmount: number; paidAmount: number }>
  >>('/member4/contracts')
  return data.data
}

// ---- 4.6.2 / 4.6.3 / 4.6.5 / 4.6.6 返厂维修与降库 ----
export async function searchReturnPumpsApi(params: { keyword?: string; repairType?: string }) {
  const { data } = await http.get<ApiResponse<ReturnPumpRow[]>>('/member4/return-pumps', { params })
  return data.data
}

export async function createReturnPumpApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<ReturnPumpRow>>('/member4/return-pumps', payload)
  return data.data
}

export async function getPumpDetailApi(contractNo: string) {
  const { data } = await http.get<ApiResponse<{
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
  }>>('/member4/pump-detail', { params: { contractNo } })
  return data.data
}

export async function recommendStagnantPartsApi(params: { keyword?: string; outOfWarranty?: boolean }) {
  const { data } = await http.get<ApiResponse<
    Array<{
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
    }>
  >>('/member4/part-reduce', { params })
  return data.data
}

export async function consumeStagnantPartApi(stagnantId: number, orderNo?: string) {
  const { data } = await http.post<ApiResponse<unknown>>(`/member4/part-reduce/${stagnantId}/consume`, null, { params: { orderNo } })
  return data.data
}

// ---- 4.6.7 4S管理 ----
export async function searchEquipmentsApi(params: { keyword?: string; productType?: string }) {
  const { data } = await http.get<ApiResponse<EquipmentRow[]>>('/member4/equipments', { params })
  return data.data
}

export async function getEquipmentHistoryApi(id: number) {
  const { data } = await http.get<ApiResponse<{
    equipment: EquipmentRow
    orders: ServiceOrderRow[]
    tracks: ServiceTrackRow[]
  }>>(`/member4/equipments/${id}/history`)
  return data.data
}

export async function createEquipmentApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<EquipmentRow>>('/member4/equipments', payload)
  return data.data
}

export async function searchMaintPlansApi(params: { planScope?: string; productCategory?: string }) {
  const { data } = await http.get<ApiResponse<{
    records: MaintPlanRow[]
    stats: { total: number; categoryPlanCount: number; equipmentPlanCount: number; overdueCount: number; dueSoonCount: number }
  }>>('/member4/maint-plans', { params })
  return data.data
}

export async function createMaintPlanApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<MaintPlanRow>>('/member4/maint-plans', payload)
  return data.data
}

export async function deleteMaintPlanApi(id: number) {
  await http.delete(`/member4/maint-plans/${id}`)
}

export async function scanMaintPlansApi() {
  const { data } = await http.post<ApiResponse<{ scanned: number; alertCount: number; alerts: MaintPlanRow[] }>>('/member4/maint-plans/scan')
  return data.data
}

export async function exportMaintPlansApi() {
  const { data } = await http.get<Blob>('/member4/maint-plans/export', { responseType: 'blob' })
  return data
}

export async function searchExperiencesApi(params: { deviceType?: string; keyword?: string }) {
  const { data } = await http.get<ApiResponse<ExperienceRow[]>>('/member4/experiences', { params })
  return data.data
}

export async function createExperienceApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<ExperienceRow>>('/member4/experiences', payload)
  return data.data
}

export async function deleteExperienceApi(id: number) {
  await http.delete(`/member4/experiences/${id}`)
}

// ---- 4.6.8 远程设备监控与专家诊断 ----
export async function getIotRealtimeApi(equipmentNo = 'ALL') {
  const { data } = await http.get<ApiResponse<{
    spaceNodes: IotSpaceNodeRow[]
    points: IotMeterPointRow[]
    allPoints: IotMeterPointRow[]
    analysisModels: IotAnalysisModelRow[]
    alarms: IotAlarmRow[]
    unackedAlarmCount: number
    serverTime: string
  }>>('/member4/iot/realtime', { params: { equipmentNo } })
  return data.data
}

export async function createIotPointApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<IotMeterPointRow>>('/member4/iot/points', payload)
  return data.data
}

export async function updateIotFormulaApi(id: number, payload: { formulaExpr: string; alarmMin?: number | null; alarmMax?: number | null }) {
  const { data } = await http.put<ApiResponse<IotMeterPointRow>>(`/member4/iot/points/${id}/formula`, payload)
  return data.data
}

export async function manualIotTelemetryApi(pointCode: string, rawValue: number) {
  const { data } = await http.post<ApiResponse<{
    point: IotMeterPointRow
    alarmTriggered: boolean
  }>>('/member4/iot/telemetry/manual', { pointCode, rawValue })
  return data.data
}

export async function simulateIotTickApi(injectFault = false, equipmentNo = 'ALL') {
  const { data } = await http.post<ApiResponse<{
    tickTime: string
    alarmsCreated: number
  }>>('/member4/iot/simulate', null, { params: { injectFault, equipmentNo } })
  return data.data
}

export async function ackIotAlarmApi(id: number) {
  const { data } = await http.post<ApiResponse<IotAlarmRow>>(`/member4/iot/alarms/${id}/ack`)
  return data.data
}

export async function getIotCurvesApi(pointCodes: string[], granularity: 'HOUR' | 'DAY' | 'MONTH') {
  const { data } = await http.get<ApiResponse<{
    xAxis: string[]
    series: Array<{ pointCode: string; meterName: string; unit?: string; pointType: string; alarmMax?: number | null; values: Array<number | null> }>
  }>>('/member4/iot/curves', {
    params: { pointCodes: pointCodes.join(','), granularity }
  })
  return data.data
}

export async function getIotReportApi(equipmentNo = 'ALL', period: 'DAILY' | 'WEEKLY' | 'MONTHLY' = 'DAILY') {
  const { data } = await http.get<ApiResponse<{
    period: string
    rows: Array<{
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
    }>
  }>>('/member4/iot/reports', { params: { equipmentNo, period } })
  return data.data
}

export async function exportIotReportApi(equipmentNo = 'ALL', period: 'DAILY' | 'WEEKLY' | 'MONTHLY' = 'DAILY') {
  const { data } = await http.get<Blob>('/member4/iot/reports/export', { params: { equipmentNo, period }, responseType: 'blob' })
  return data
}

export async function getIotDiagnosisApi(equipmentNo = 'ALL') {
  const { data } = await http.get<ApiResponse<{
    equipmentNo: string
    healthScore: number
    healthLevel: string
    findings: Array<{ severity: string; pointCode: string; title: string; advice: string }>
    recommendedCases: ExperienceRow[]
    diagnosedAt: string
  }>>('/member4/iot/diagnose', { params: { equipmentNo } })
  return data.data
}

// ---- 文件 ----
export async function uploadMember4FileApi(file: File) {
  const fd = new FormData()
  fd.append('file', file)
  const { data } = await http.post<ApiResponse<{ originalName: string; storedName: string; size: number }>>(
    '/member4/files/upload',
    fd,
    { headers: { 'Content-Type': 'multipart/form-data' } }
  )
  return data.data
}

export function member4DownloadUrl(storedName: string) {
  return `/api/member4/files/download/${encodeURIComponent(storedName)}`
}
