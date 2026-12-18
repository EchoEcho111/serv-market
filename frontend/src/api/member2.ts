import http, { type ApiResponse } from './http'

export interface PriceBookRow {
  id: number
  deptCode: string
  productType: string
  productCode: string
  productName: string
  productModel: string
  unit: string
  baseQuantity: number
  unitPrice: number
  specDesc?: string
  effective: boolean
  remark?: string
}

export interface SalesVisitRow {
  id: number
  visitNo: string
  customerId?: number | null
  customerName: string
  areaName?: string
  industry?: string
  address?: string
  region?: string
  status: string
  visitDate: string
  liaisonName?: string
  liaisonDept?: string
  visitMatter: string
  remark?: string
}

export interface OppAreaRelRow {
  id: number
  oppId: number
  areaName: string
  originArea: boolean
  sharedBy?: string
  sharedTime?: string
}

export interface OppAssigneeRow {
  id: number
  oppId: number
  username: string
  realName: string
  areaName?: string
  assignedBy?: string
  assignedTime?: string
}

export interface OppTrackRow {
  id: number
  oppId: number
  matter: string
  visitor?: string
  visitTime: string
  detailDesc: string
  attachmentName?: string
  attachmentStoredName?: string
  recorderName?: string
}

export interface OpportunityRow {
  id: number
  oppNo: string
  oppName: string
  projectName: string
  customerId?: number | null
  customerName: string
  tempCustomer: boolean
  stage: string
  industry: string
  areaName: string
  budgetAmount: number
  oppDate: string
  leadSource: string
  ownerName: string
  status: 'DRAFT' | 'SUBMITTED' | 'TRACKING' | 'WON' | 'CLOSED'
  sharedAreas: OppAreaRelRow[]
  assignees: OppAssigneeRow[]
  trackCount: number
  keyContactsJson?: string
  closeReason?: string
  remark?: string
  tracks?: OppTrackRow[]
}

export interface InvStockRow {
  id: number
  itemCode: string
  drawingNo?: string
  itemName: string
  model: string
  itemCategory: string
  warehouse: string
  stockQty: number
  reservedQty: number
  unit: string
  expectedDeliveryDate?: string
  remark?: string
}

export interface StagnantItemRow {
  id: number
  drawingNo: string
  name: string
  model: string
  productCategory: string
  material?: string
  qty: number
  stockAgeDays: number
  caliber?: number
  motorPower?: number
  flowRate?: number
  headLift?: number
  filterMaterial?: string
  inletPressure?: number
  outletPressure?: number
  originalPrice?: number
  stagnantPrice: number
  status: 'AVAILABLE' | 'LOCKED' | 'USED'
  lockedBy?: string
  lockedTime?: string
  contractNo?: string
  version: number
}

export interface QuoteCatalogItem {
  productCode: string
  productType: string
  productName: string
  productModel: string
  unitPrice: number
  partStock: number
  inventoryQty: number
  stagnant: boolean
}

export interface QuoteItemDto {
  id?: number
  productCode?: string
  productName: string
  productModel?: string
  partStock: number
  inventoryQty: number
  quantity: number
  unitPrice: number
  lineTotal: number
  stagnant: boolean
}

export interface QuoteCompetitorDto {
  id?: number
  competitorName: string
  competitorPrice: number
  remark?: string
}

export interface QuoteRow {
  id: number
  quoteNo: string
  oppId?: number | null
  oppNo?: string
  customerId?: number | null
  customerName: string
  projectName: string
  quoteName: string
  quoteType: string
  deptCode: string
  taxRate: number
  subtotalAmount: number
  totalAmount: number
  quoteDate: string
  creatorName?: string
  remark?: string
  items: QuoteItemDto[]
  competitors: QuoteCompetitorDto[]
}

export interface SalesBidRow {
  id: number
  bidNo: string
  bidName: string
  bidType: string
  oppId?: number | null
  oppNo?: string
  customerId?: number | null
  customerName: string
  projectName: string
  bidTime?: string
  bidPrice: number
  techPlanFileName?: string
  techPlanStoredName?: string
  quoteFileName?: string
  quoteStoredName?: string
  approvalStatus: 'DRAFT' | 'PENDING' | 'APPROVED' | 'REJECTED'
  approverName?: string
  approveOpinion?: string
  approveTime?: string
  bidResult: 'NONE' | 'WON' | 'LOST' | 'FAILED' | 'INVALID'
  summaryText?: string
  summaryFileName?: string
  summaryStoredName?: string
  creatorName?: string
}

// ---- Visits ----
export async function fetchVisitsApi(params?: Record<string, string | undefined>) {
  const { data } = await http.get<ApiResponse<SalesVisitRow[]>>('/member2/visits', { params })
  return data.data
}
export async function createVisitApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<SalesVisitRow>>('/member2/visits', payload)
  return data.data
}
export async function updateVisitApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<SalesVisitRow>>(`/member2/visits/${id}`, payload)
  return data.data
}
export async function deleteVisitApi(id: number) {
  await http.delete(`/member2/visits/${id}`)
}

// ---- Opportunities ----
export async function searchOpportunitiesApi(params?: Record<string, string | undefined>) {
  const { data } = await http.get<ApiResponse<{
    records: OpportunityRow[]
    stats: { total: number; draftCount: number; submittedCount: number; trackingCount: number; wonCount: number; closedCount: number }
  }>>('/member2/opportunities', { params })
  return data.data
}
export async function getOppDetailApi(id: number) {
  const { data } = await http.get<ApiResponse<OpportunityRow>>(`/member2/opportunities/${id}`)
  return data.data
}
export async function createOppApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<OpportunityRow>>('/member2/opportunities', payload)
  return data.data
}
export async function updateOppApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<OpportunityRow>>(`/member2/opportunities/${id}`, payload)
  return data.data
}
export async function deleteOppApi(id: number) {
  await http.delete(`/member2/opportunities/${id}`)
}
export async function submitOppApi(id: number) {
  const { data } = await http.post<ApiResponse<OpportunityRow>>(`/member2/opportunities/${id}/submit`)
  return data.data
}
export async function shareOppAreasApi(id: number, areaNames: string[]) {
  const { data } = await http.post<ApiResponse<OpportunityRow>>(`/member2/opportunities/${id}/share-areas`, { areaNames })
  return data.data
}
export async function assignOppUsersApi(id: number, usernames: string[]) {
  const { data } = await http.post<ApiResponse<OpportunityRow>>(`/member2/opportunities/${id}/assign`, { usernames })
  return data.data
}
export async function closeOppApi(id: number, reason: string) {
  const { data } = await http.post<ApiResponse<OpportunityRow>>(`/member2/opportunities/${id}/close`, { reason })
  return data.data
}
export async function addOppTrackApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<OpportunityRow>>(`/member2/opportunities/${id}/tracks`, payload)
  return data.data
}

// ---- Price Book & Quotes ----
export async function fetchPriceBookApi(params?: Record<string, string | undefined>) {
  const { data } = await http.get<ApiResponse<PriceBookRow[]>>('/member2/price-book', { params })
  return data.data
}
export async function createPriceItemApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<PriceBookRow>>('/member2/price-book', payload)
  return data.data
}
export async function updatePriceItemApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<PriceBookRow>>(`/member2/price-book/${id}`, payload)
  return data.data
}
export async function deletePriceItemApi(id: number) {
  await http.delete(`/member2/price-book/${id}`)
}
export async function fetchQuoteCatalogApi(deptCode: string) {
  const { data } = await http.get<ApiResponse<QuoteCatalogItem[]>>('/member2/quotes/catalog', { params: { deptCode } })
  return data.data
}
export async function fetchQuotesApi(keyword?: string) {
  const { data } = await http.get<ApiResponse<QuoteRow[]>>('/member2/quotes', { params: keyword ? { keyword } : undefined })
  return data.data
}
export async function createQuoteApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<QuoteRow>>('/member2/quotes', payload)
  return data.data
}
export async function updateQuoteApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<QuoteRow>>(`/member2/quotes/${id}`, payload)
  return data.data
}
export async function deleteQuoteApi(id: number) {
  await http.delete(`/member2/quotes/${id}`)
}
export async function downloadQuoteCsvApi(id: number, quoteNo: string) {
  const res = await http.get(`/member2/quotes/${id}/export`, { responseType: 'blob' })
  const url = window.URL.createObjectURL(new Blob([res.data]))
  const a = document.createElement('a')
  a.href = url
  a.download = `重泵销售报价单_${quoteNo}.csv`
  a.click()
  window.URL.revokeObjectURL(url)
}

// ---- Inventory & Stagnant Reduction ----
export async function searchStockApi(params?: Record<string, string | undefined>) {
  const { data } = await http.get<ApiResponse<InvStockRow[]>>('/member2/inventory/stock', { params })
  return data.data
}
export async function searchStagnantApi(params?: Record<string, string | number | boolean | undefined>) {
  const { data } = await http.get<ApiResponse<{
    records: StagnantItemRow[]
    stats: { availableCount: number; lockedCount: number; usedCount: number; totalStagnantValue: number; canEditPrice: boolean }
  }>>('/member2/stagnant/search', { params })
  return data.data
}
export async function updateStagnantPriceApi(id: number, stagnantPrice: number) {
  const { data } = await http.put<ApiResponse<StagnantItemRow>>(`/member2/stagnant/${id}/price`, { stagnantPrice })
  return data.data
}
export async function reduceStagnantApi(id: number) {
  const { data } = await http.post<ApiResponse<StagnantItemRow>>(`/member2/stagnant/${id}/reduce`)
  return data.data
}
export async function releaseStagnantApi(id: number) {
  const { data } = await http.post<ApiResponse<StagnantItemRow>>(`/member2/stagnant/${id}/release`)
  return data.data
}

// ---- Bids & Files ----
export async function searchBidsApi(params?: Record<string, string | undefined>) {
  const { data } = await http.get<ApiResponse<{
    records: SalesBidRow[]
    stats: { total: number; draftCount: number; pendingCount: number; approvedCount: number; wonCount: number; canApprove: boolean }
  }>>('/member2/bids', { params })
  return data.data
}
export async function createBidApi(payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<SalesBidRow>>('/member2/bids', payload)
  return data.data
}
export async function updateBidApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.put<ApiResponse<SalesBidRow>>(`/member2/bids/${id}`, payload)
  return data.data
}
export async function deleteBidApi(id: number) {
  await http.delete(`/member2/bids/${id}`)
}
export async function submitBidApi(id: number) {
  const { data } = await http.post<ApiResponse<SalesBidRow>>(`/member2/bids/${id}/submit`)
  return data.data
}
export async function approveBidApi(id: number, action: 'APPROVE' | 'REJECT', opinion: string) {
  const { data } = await http.post<ApiResponse<SalesBidRow>>(`/member2/bids/${id}/approve`, { action, opinion })
  return data.data
}
export async function submitBidSummaryApi(id: number, payload: Record<string, unknown>) {
  const { data } = await http.post<ApiResponse<{ bid: SalesBidRow; opportunityLinkNote: string }>>(`/member2/bids/${id}/summary`, payload)
  return data.data
}
export async function uploadMember2FileApi(file: File) {
  const fd = new FormData()
  fd.append('file', file)
  const { data } = await http.post<ApiResponse<{ originalName: string; storedName: string; size: number }>>('/member2/files/upload', fd)
  return data.data
}
