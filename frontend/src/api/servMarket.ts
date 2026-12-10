import http, { type ApiResponse } from './http'

export interface SysUser {
  id: number
  username: string
  realName: string
  roleCode: string
  deptName: string
  areaName: string
}

export interface DomainCard {
  member: string
  code: string
  title: string
  route: string
  status: string
  metricLabel: string
  metricValue: string
}

export interface ContractSummary {
  id: number
  contractNo: string
  projectName: string
  oppNo: string
  customerName: string
  areaName: string
  handlerDept: string
  handlerName: string
  totalAmount: number
  paidAmount: number
  unpaidAmount: number
  signDate: string
  deliveryDate: string
  approvalStatus: string
  currentLevel: number
  execProgress?: {
    designStatus: string
    productionStatus: string
    purchaseStatus: string
    manufactureStatus: string
    assemblyStatus: string
    overallPercent: number
  }
}

export interface ArPlan {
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
  dueDate: string
  actualPayDate?: string
  ownerName: string
  arStatus: string
}

export interface BiOverview {
  contractCount: number
  totalContractAmount: number
  totalPaidAmount: number
  totalUnpaidAmount: number
  overdueAmount: number
  overduePlanCount: number
  collectionRate: number
  amountByArea: Record<string, number>
  amountByDept: Record<string, number>
}

export async function loginApi(username: string, password: string) {
  const { data } = await http.post<ApiResponse<{ token: string; user: SysUser }>>('/auth/login', {
    username,
    password
  })
  return data.data
}

export async function fetchHealth() {
  const { data } = await http.get<ApiResponse<{ status: string; stack: string; serverTime: string }>>('/system/health')
  return data.data
}

export async function fetchSystemOverview() {
  const { data } = await http.get<ApiResponse<{ systemName: string; overdueArCount: number; domains: DomainCard[] }>>('/system/overview')
  return data.data
}

export async function fetchContracts() {
  const { data } = await http.get<ApiResponse<ContractSummary[]>>('/member3/contracts')
  return data.data
}

export async function fetchArPlans() {
  const { data } = await http.get<ApiResponse<ArPlan[]>>('/member3/ar/plans')
  return data.data
}

export async function fetchBiOverview() {
  const { data } = await http.get<ApiResponse<BiOverview>>('/member3/bi/overview')
  return data.data
}
