import http, { type ApiResponse } from './http'

export interface SysUserOption {
  id: number
  username: string
  realName: string
  roleCode: string
  deptName: string
  areaName: string
}

export interface CustomerOption {
  id: number
  customerCode: string
  customerName: string
  areaName: string
  industry: string
  orderRep: string
  address: string
  phone: string
  creditLevel: string
  debtAmount: number
}

export interface OpportunityOption {
  id: number
  oppNo: string
  oppName: string
  projectName: string
  customerId: number
  customerName: string
  areaName: string
  budgetAmount: number
  status: string
}

export interface StagnantItemOption {
  id: number
  drawingNo: string
  name: string
  model: string
  productCategory: string
  material: string
  stockAgeDays: number
  stagnantPrice: number
  status: string
}

export interface ContractItemDto {
  id?: number
  itemType: string
  productModel: string
  productCategory: string
  subCategory: string
  productName: string
  quantity: number
  unitPrice: number
  stagnant: boolean
  stagnantItemId?: number | null
  remark?: string
}

export interface PerfRatioDto {
  id?: number
  leaderName: string
  areaName: string
  ratioPercent: number
}

export interface PaymentStageDto {
  stageNo: number
  stageName: string
  dueAmount: number
  dueDate: string
  ownerName: string
  remark?: string
}

export interface ApprovalNodeDto {
  id: number
  roundNo: number
  levelOrder: number
  levelName: string
  approverUsername: string
  approverName: string
  status: 'WAITING' | 'APPROVED' | 'REJECTED'
  opinion?: string
  approveTime?: string
}

export interface ExecProgressDto {
  designStatus: string
  purchaseStatus: string
  productionStatus: string
  manufactureStatus: string
  assemblyStatus: string
  shipStatus: string
  overallPercent: number
  milestoneNote?: string
  updatedAt?: string
}

export interface ExecLogDto {
  id: number
  operatorName: string
  stageSnapshot: string
  overallPercent: number
  milestoneNote: string
  createdAt: string
}

export interface ContractSummaryDto {
  id: number
  contractNo: string
  projectName: string
  oppNo?: string
  customerId?: number
  customerName: string
  areaName: string
  handlerDept: string
  handlerName: string
  totalAmount: number
  paidAmount: number
  unpaidAmount: number
  signDate: string
  deliveryDate?: string
  approvalStatus: 'DRAFT' | 'PENDING' | 'APPROVED' | 'REJECTED'
  currentLevel: number
  currentLevelName: string
  canApprove: boolean
  stagnantItemCount: number
  itemCount: number
  currentApprovers: string[]
  execProgress?: ExecProgressDto
}

export interface ContractDetailDto extends ContractSummaryDto {
  oppId?: number
  orderRep?: string
  orderPhone?: string
  orderAddr?: string
  orderZip?: string
  handleDate?: string
  scheduleDate?: string
  destStation?: string
  freightPay?: string
  payMethod?: string
  attachmentName?: string
  attachmentStoredName?: string
  remark?: string
  approvalRound: number
  items: ContractItemDto[]
  perfRatios: PerfRatioDto[]
  approvalNodes: ApprovalNodeDto[]
  execLogs: ExecLogDto[]
  arPlans: ArPlanRow[]
  receipts: ArReceiptRow[]
}

export interface ArPlanRow {
  id: number
  arNo: string
  contractId: number
  contractNo: string
  contractName: string
  customerName: string
  areaName: string
  handlerDept: string
  stageNo: number
  stageName: string
  dueAmount: number
  paidAmount: number
  unpaidAmount: number
  dueDate: string
  actualPayDate?: string
  overdueDays: number
  ownerName: string
  arStatus: 'UNPAID' | 'PARTIAL' | 'PAID' | 'OVERDUE'
  lastModifiedBy?: string
  lastModifiedReason?: string
  remark?: string
}

export interface ContractComparisonRow {
  contractId: number
  contractNo: string
  contractName: string
  customerName: string
  areaName: string
  handlerDept: string
  contractTotalAmount: number
  currentReceivableAmount: number
  actualPaidAmount: number
  unpaidBalance: number
  actualDeviationAmount: number
  collectionRate: number
  overdueCount: number
  stageCount: number
  settledStageCount: number
}

export interface ArReceiptRow {
  id: number
  receiptNo: string
  contractId: number
  contractNo: string
  contractName: string
  customerName: string
  receiveDate: string
  receiveAmount: number
  paymentMethod: string
  operatorName: string
  allocSummary: string
  allocDetailJson?: string
  remark?: string
}

export interface ArRemindRow {
  id: number
  arPlanId: number
  arNo: string
  contractId: number
  contractNo: string
  customerName: string
  stageName: string
  unpaidAmount: number
  overdueDays: number
  receiverName: string
  remindType: 'OVERDUE' | 'DUE_SOON'
  remindMsg: string
  acknowledged: boolean
  ackBy?: string
  ackNote?: string
  ackTime?: string
  createdAt: string
}

export interface FifoPreviewResult {
  contractId: number
  contractNo: string
  contractName: string
  customerName: string
  contractTotalAmount: number
  beforeUnpaidTotal: number
  inputAmount: number
  overpaid: boolean
  afterUnpaidTotal: number
  steps: {
    arNo: string
    stageNo: number
    stageName: string
    dueDate: string
    beforeUnpaid: number
    allocatedAmount: number
    afterUnpaid: number
    afterStatus: string
  }[]
}

export async function fetchUsersApi() {
  const { data } = await http.get<ApiResponse<SysUserOption[]>>('/auth/users')
  return data.data
}

export async function fetchCustomersApi() {
  const { data } = await http.get<ApiResponse<CustomerOption[]>>('/member1/customers')
  return data.data
}

export async function fetchOpportunitiesApi() {
  const { data } = await http.get<ApiResponse<OpportunityOption[]>>('/member2/opportunities/available')
  return data.data
}

export async function fetchLockedStagnantApi() {
  const { data } = await http.get<ApiResponse<StagnantItemOption[]>>('/member2/stagnant/locked')
  return data.data
}

export async function searchContractsApi(params: Record<string, string | boolean | undefined>) {
  const { data } = await http.get<ApiResponse<{
    records: ContractSummaryDto[]
    stats: { total: number; draftCount: number; pendingCount: number; approvedCount: number; rejectedCount: number; myPendingCount: number }
  }>>('/member3/contracts', { params })
  return data.data
}

export async function getContractDetailApi(id: number) {
  const { data } = await http.get<ApiResponse<ContractDetailDto>>(`/member3/contracts/${id}`)
  return data.data
}

export async function createContractApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<ContractDetailDto>>('/member3/contracts', payload)
  return data.data
}

export async function updateContractApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<ContractDetailDto>>(`/member3/contracts/${id}`, payload)
  return data.data
}

export async function deleteContractApi(id: number) {
  await http.delete(`/member3/contracts/${id}`)
}

export async function submitApprovalApi(id: number, nodes: { levelOrder: number; approverUsername: string }[]) {
  const { data } = await http.post<ApiResponse<ContractDetailDto>>(`/member3/contracts/${id}/submit-approval`, { nodes })
  return data.data
}

export async function approveContractApi(id: number, action: 'APPROVE' | 'REJECT', opinion: string) {
  const { data } = await http.post<ApiResponse<ContractDetailDto>>(`/member3/contracts/${id}/approve`, { action, opinion })
  return data.data
}

export async function updateExecProgressApi(id: number, payload: Record<string, string>) {
  const { data } = await http.put<ApiResponse<{ execProgress: ExecProgressDto; execLogs: ExecLogDto[] }>>(
    `/member3/contracts/${id}/exec-progress`,
    payload
  )
  return data.data
}

export async function uploadContractFileApi(file: File) {
  const fd = new FormData()
  fd.append('file', file)
  const { data } = await http.post<ApiResponse<{ originalName: string; storedName: string; size: number }>>(
    '/member3/files/upload',
    fd
  )
  return data.data
}

export async function fetchArDashboardApi(params: Record<string, string | undefined>) {
  const { data } = await http.get<ApiResponse<{
    summary: {
      planCount: number
      contractTotalAmount: number
      dueToDatePlanned: number
      dueToDatePaid: number
      actualPaidAmount: number
      remainingReceivable: number
      overdueDeviation: number
      overdueCount: number
      collectionRate: number
      unreadRemindCount: number
    }
    plans: ArPlanRow[]
    contractComparisons: ContractComparisonRow[]
  }>>('/member3/ar/dashboard', { params })
  return data.data
}

export async function updateArDueDateApi(id: number, payload: { dueDate: string; ownerName: string; reason: string }) {
  const { data } = await http.put<ApiResponse<ArPlanRow>>(`/member3/ar/plans/${id}/due-date`, payload)
  return data.data
}

export async function previewFifoApi(contractId: number, amount: number) {
  const { data } = await http.get<ApiResponse<FifoPreviewResult>>('/member3/ar/receipts/preview', {
    params: { contractId, amount }
  })
  return data.data
}

export async function recordReceiptApi(payload: {
  contractId: number
  receiveDate: string
  receiveAmount: number
  paymentMethod: string
  remark: string
}) {
  const { data } = await http.post<ApiResponse<{ receipt: ArReceiptRow }>>('/member3/ar/receipts', payload)
  return data.data
}

export async function fetchReceiptsApi(contractId?: number) {
  const { data } = await http.get<ApiResponse<ArReceiptRow[]>>('/member3/ar/receipts', {
    params: contractId ? { contractId } : undefined
  })
  return data.data
}

export async function scanOverdueApi() {
  const { data } = await http.post<ApiResponse<{
    scanTime: string
    markedOverdueCount: number
    generatedRemindCount: number
    unreadRemindCount: number
  }>>('/member3/ar/scan-overdue')
  return data.data
}

export async function fetchRemindsApi() {
  const { data } = await http.get<ApiResponse<ArRemindRow[]>>('/member3/ar/reminds')
  return data.data
}

export async function ackRemindApi(id: number, ackNote: string) {
  const { data } = await http.post<ApiResponse<ArRemindRow>>(`/member3/ar/reminds/${id}/ack`, { ackNote })
  return data.data
}

export async function downloadArCsvApi(params: Record<string, string | undefined>) {
  const res = await http.get('/member3/ar/export', { params, responseType: 'blob' })
  const url = window.URL.createObjectURL(new Blob([res.data]))
  const a = document.createElement('a')
  a.href = url
  a.download = '重泵应收账计划与实绩对比表.csv'
  a.click()
  window.URL.revokeObjectURL(url)
}

export async function fetchBiFullApi(params?: { areaName?: string; handlerDept?: string }) {
  const { data } = await http.get<ApiResponse<{
    kpis: {
      contractCount: number
      totalContractAmount: number
      totalPaidAmount: number
      totalUnpaidAmount: number
      overdueAmount: number
      overduePlanCount: number
      collectionRate: number
      approvalRate: number
      stagnantContribution: number
      avgExecPercent: number
    }
    monthlyTrend: { month: string; signedAmount: number; collectedAmount: number }[]
    areaMetrics: { areaName: string; contractCount: number; totalAmount: number; paidAmount: number; collectionRate: number }[]
    deptShares: { name: string; value: number }[]
    agingBuckets: { bucket: string; amount: number; risk: string }[]
    execPipeline: { stage: string; doneCount: number; activeCount: number; completionRate: number }[]
    approvalDist: { code: string; label: string; count: number }[]
    customerRanking: {
      customerName: string
      areaName: string
      creditLevel: string
      industry: string
      contractCount: number
      totalAmount: number
      paidAmount: number
      unpaidAmount: number
      collectionRate: number
    }[]
    areaOptions: string[]
    deptOptions: string[]
  }>>('/member3/bi/full', { params })
  return data.data
}
