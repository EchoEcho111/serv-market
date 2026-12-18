import http, { type ApiResponse } from './http'

export interface CustomerRow {
  id: number
  customerCode: string
  customerName: string
  areaName?: string
  industry?: string
  buyerType?: string
  orderRep?: string
  address?: string
  region?: string
  phone?: string
  creditLevel?: string
  debtAmount: number
  invoicePhone?: string
  invoiceAddr?: string
  bankName?: string
  bankAccount?: string
  taxNo?: string
  fax?: string
  zipCode?: string
  remark?: string
}

export interface CustomerContactRow {
  id: number
  customerId: number
  contactCode: string
  name: string
  gender?: string
  birthday?: string
  title?: string
  phone?: string
  directLeader?: string
  dutyRole: string
  primaryContact: boolean
  remark?: string
}

export interface CustomerAggregateDto {
  customer: CustomerRow
  kpi: {
    contactCount: number
    oppCount: number
    contractCount: number
    totalContractAmount: number
    totalPaidAmount: number
    overdueArCount: number
  }
  contacts: CustomerContactRow[]
  opportunities: Array<{
    id: number
    oppNo: string
    oppName: string
    projectName: string
    areaName: string
    budgetAmount: number
    status: string
  }>
  contracts: Array<{
    id: number
    contractNo: string
    contractName: string
    deptName: string
    totalAmount: number
    paidAmount: number
    approvalStatus: string
    signDate?: string
    deliveryDate?: string
    overallProgress: number
  }>
  arPlans: Array<{
    id: number
    arNo: string
    contractNo: string
    stageName: string
    planAmount: number
    receivedAmount: number
    dueDate: string
    arStatus: string
    overdueDays: number
  }>
  visits: Array<{ date: string; matter: string; liaison: string; status: string }>
  afterSales: Array<{ contractNo: string; contractName: string; serviceScope: string; status: string }>
}

export interface SalesAreaRow {
  id: number
  areaCode: string
  areaName: string
  parentDept: string
  leaderName?: string
  remark?: string
  createdAt?: string
  marketerCount: number
}

export interface MarketerRow {
  id: number
  empCode: string
  username?: string
  name: string
  gender?: string
  birthday?: string
  phone?: string
  areaId?: number
  areaName: string
  position?: string
}

export interface TransferLogRow {
  id: number
  marketerId: number
  empCode?: string
  marketerName: string
  fromAreaName: string
  toAreaName: string
  transferTime: string
  operatorName: string
  reason?: string
}

export interface AttachmentItem {
  originalName: string
  storedName: string
}

export interface ProductRow {
  id: number
  productCode: string
  productType: string
  productName: string
  model: string
  specParams?: string
  dimensions?: string
  refPrice: number
  weight?: string
  deliveryCycle?: string
  attachmentsJson?: string
  remark?: string
}

export interface SysUserRow {
  id: number
  username: string
  realName: string
  roleCode: string
  deptName?: string
  areaName?: string
  phone?: string
  enabled: boolean
}

export interface SysDictRow {
  id: number
  dictType: string
  dictLabel: string
  dictValue: string
  sortOrder: number
  remark?: string
}

export interface CompanyInfoRow {
  id: number
  title: string
  infoType: string
  content: string
  publisherName: string
  publishTime?: string
  status: string
  attachmentsJson?: string
  viewCount: number
}

export interface ItineraryRow {
  id: number
  username: string
  realName: string
  areaName?: string
  activityName: string
  location: string
  planTime: string
  actualDesc?: string
  status: string
}

export interface WeeklyReportRow {
  id: number
  username: string
  realName: string
  areaName?: string
  reportDate: string
  reportTitle: string
  thisWeekSummary: string
  nextWeekPlan: string
  remark?: string
  status: string
  leaderComment?: string
  reviewedBy?: string
  reviewedAt?: string
}

// ---- 4.1.1 客户档案与360°全景 ----
export async function searchCustomersApi(params: { keyword?: string; areaName?: string; industry?: string; creditLevel?: string }) {
  const { data } = await http.get<ApiResponse<{
    records: CustomerRow[]
    stats: { totalCustomers: number; aaaCount: number; totalContacts: number; totalDebtAmount: number }
  }>>('/member1/customers/search', { params })
  return data.data
}

export async function createCustomerApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<CustomerRow>>('/member1/customers', payload)
  return data.data
}

export async function updateCustomerApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<CustomerRow>>(`/member1/customers/${id}`, payload)
  return data.data
}

export async function deleteCustomerApi(id: number) {
  await http.delete(`/member1/customers/${id}`)
}

export async function getCustomerAggregateApi(id: number) {
  const { data } = await http.get<ApiResponse<CustomerAggregateDto>>(`/member1/customers/${id}/aggregate`)
  return data.data
}

export async function addContactApi(customerId: number, payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<CustomerContactRow>>(`/member1/customers/${customerId}/contacts`, payload)
  return data.data
}

export async function updateContactApi(customerId: number, contactId: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<CustomerContactRow>>(`/member1/customers/${customerId}/contacts/${contactId}`, payload)
  return data.data
}

export async function deleteContactApi(contactId: number) {
  await http.delete(`/member1/customers/contacts/${contactId}`)
}

// ---- 4.1.2 片区、人员与批量调动 ----
export async function listAreasApi(parentDept = 'ALL') {
  const { data } = await http.get<ApiResponse<SalesAreaRow[]>>('/member1/areas', { params: { parentDept } })
  return data.data
}

export async function createAreaApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<SalesAreaRow>>('/member1/areas', payload)
  return data.data
}

export async function updateAreaApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<SalesAreaRow>>(`/member1/areas/${id}`, payload)
  return data.data
}

export async function deleteAreaApi(id: number) {
  await http.delete(`/member1/areas/${id}`)
}

export async function listMarketersApi(params: { keyword?: string; areaName?: string }) {
  const { data } = await http.get<ApiResponse<MarketerRow[]>>('/member1/marketers', { params })
  return data.data
}

export async function createMarketerApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<MarketerRow>>('/member1/marketers', payload)
  return data.data
}

export async function updateMarketerApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<MarketerRow>>(`/member1/marketers/${id}`, payload)
  return data.data
}

export async function deleteMarketerApi(id: number) {
  await http.delete(`/member1/marketers/${id}`)
}

export async function batchTransferApi(payload: { marketerIds: number[]; targetAreaName: string; reason: string }) {
  const { data } = await http.post<ApiResponse<TransferLogRow[]>>('/member1/marketers/batch-transfer', payload)
  return data.data
}

export async function listTransferLogsApi() {
  const { data } = await http.get<ApiResponse<TransferLogRow[]>>('/member1/transfer-logs')
  return data.data
}

// ---- 4.1.3 产品档案 ----
export async function searchProductsApi(params: { productType?: string; keyword?: string }) {
  const { data } = await http.get<ApiResponse<{
    records: ProductRow[]
    counts: { total: number; singleCount: number; partCount: number; completeCount: number }
  }>>('/member1/products', { params })
  return data.data
}

export async function createProductApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<ProductRow>>('/member1/products', payload)
  return data.data
}

export async function updateProductApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<ProductRow>>(`/member1/products/${id}`, payload)
  return data.data
}

export async function deleteProductApi(id: number) {
  await http.delete(`/member1/products/${id}`)
}

// ---- RBAC与字典 ----
export async function listUsersApi() {
  const { data } = await http.get<ApiResponse<SysUserRow[]>>('/member1/users')
  return data.data
}

export async function createUserApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<SysUserRow>>('/member1/users', payload)
  return data.data
}

export async function updateUserApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<SysUserRow>>(`/member1/users/${id}`, payload)
  return data.data
}

export async function listDictsApi(dictType = 'ALL') {
  const { data } = await http.get<ApiResponse<SysDictRow[]>>('/member1/dicts', { params: { dictType } })
  return data.data
}

export async function createDictApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<SysDictRow>>('/member1/dicts', payload)
  return data.data
}

export async function deleteDictApi(id: number) {
  await http.delete(`/member1/dicts/${id}`)
}

// ---- 4.7 公司信息 ----
export async function searchCompanyInfoApi(params: { infoType?: string; keyword?: string; status?: string }) {
  const { data } = await http.get<ApiResponse<{
    records: CompanyInfoRow[]
    canPublish: boolean
  }>>('/member1/company-info', { params })
  return data.data
}

export async function viewCompanyInfoApi(id: number) {
  const { data } = await http.get<ApiResponse<CompanyInfoRow>>(`/member1/company-info/${id}`)
  return data.data
}

export async function createCompanyInfoApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<CompanyInfoRow>>('/member1/company-info', payload)
  return data.data
}

export async function updateCompanyInfoApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<CompanyInfoRow>>(`/member1/company-info/${id}`, payload)
  return data.data
}

export async function deleteCompanyInfoApi(id: number) {
  await http.delete(`/member1/company-info/${id}`)
}

// ---- 4.8 去向与周报 ----
export async function listItinerariesApi(params: { keyword?: string; areaName?: string; mineOnly?: boolean }) {
  const { data } = await http.get<ApiResponse<ItineraryRow[]>>('/member1/itineraries', { params })
  return data.data
}

export async function createItineraryApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<ItineraryRow>>('/member1/itineraries', payload)
  return data.data
}

export async function updateItineraryApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<ItineraryRow>>(`/member1/itineraries/${id}`, payload)
  return data.data
}

export async function submitItineraryApi(id: number) {
  const { data } = await http.post<ApiResponse<ItineraryRow>>(`/member1/itineraries/${id}/submit`)
  return data.data
}

export async function deleteItineraryApi(id: number) {
  await http.delete(`/member1/itineraries/${id}`)
}

export async function exportItinerariesApi(params: { keyword?: string; areaName?: string; mineOnly?: boolean }) {
  const { data } = await http.get<Blob>('/member1/itineraries/export', { params, responseType: 'blob' })
  return data
}

export async function listWeeklyReportsApi(params: { keyword?: string; areaName?: string; mineOnly?: boolean }) {
  const { data } = await http.get<ApiResponse<{
    records: WeeklyReportRow[]
    canReview: boolean
  }>>('/member1/weekly-reports', { params })
  return data.data
}

export async function createWeeklyReportApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<WeeklyReportRow>>('/member1/weekly-reports', payload)
  return data.data
}

export async function updateWeeklyReportApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<WeeklyReportRow>>(`/member1/weekly-reports/${id}`, payload)
  return data.data
}

export async function submitWeeklyReportApi(id: number) {
  const { data } = await http.post<ApiResponse<WeeklyReportRow>>(`/member1/weekly-reports/${id}/submit`)
  return data.data
}

export async function reviewWeeklyReportApi(id: number, leaderComment: string) {
  const { data } = await http.post<ApiResponse<WeeklyReportRow>>(`/member1/weekly-reports/${id}/review`, { leaderComment })
  return data.data
}

export async function exportWeeklyReportsApi(params: { keyword?: string; areaName?: string; mineOnly?: boolean }) {
  const { data } = await http.get<Blob>('/member1/weekly-reports/export', { params, responseType: 'blob' })
  return data
}

// ---- 附件 ----
export async function uploadMember1FileApi(file: File) {
  const fd = new FormData()
  fd.append('file', file)
  const { data } = await http.post<ApiResponse<{ originalName: string; storedName: string; size: number }>>(
    '/member1/files/upload',
    fd,
    { headers: { 'Content-Type': 'multipart/form-data' } }
  )
  return data.data
}

export function member1DownloadUrl(storedName: string) {
  return `/api/member1/files/download/${encodeURIComponent(storedName)}`
}

export function parseAttachments(json?: string): AttachmentItem[] {
  if (!json) return []
  try {
    const arr = JSON.parse(json)
    return Array.isArray(arr) ? arr : []
  } catch {
    return []
  }
}
