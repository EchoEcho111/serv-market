<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  batchTransferApi,
  createAreaApi,
  createDictApi,
  createMarketerApi,
  createProductApi,
  createUserApi,
  deleteAreaApi,
  deleteDictApi,
  deleteMarketerApi,
  deleteProductApi,
  listAreasApi,
  listDictsApi,
  listMarketersApi,
  listTransferLogsApi,
  listUsersApi,
  member1DownloadUrl,
  parseAttachments,
  searchProductsApi,
  updateAreaApi,
  updateMarketerApi,
  updateProductApi,
  updateUserApi,
  uploadMember1FileApi,
  type AttachmentItem,
  type MarketerRow,
  type ProductRow,
  type SalesAreaRow,
  type SysDictRow,
  type SysUserRow,
  type TransferLogRow
} from '@/api/member1'
import { ArrowRightLeft, Boxes, Download, Pencil, Plus, Shield, Trash2, Upload, Users, X } from 'lucide-vue-next'

const activeTab = ref<'team' | 'products' | 'rbac'>('team')
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

// 4.1.2 片区 & 营销人员 & 批量调动
const areas = ref<SalesAreaRow[]>([])
const marketers = ref<MarketerRow[]>([])
const logs = ref<TransferLogRow[]>([])
const areaFilter = ref('ALL')
const mkKeyword = ref('')
const selectedIds = ref<number[]>([])

const showAreaModal = ref(false)
const editingAreaId = ref<number | null>(null)
const areaForm = reactive({ areaName: '', parentDept: '销售处', leaderName: '', remark: '' })

const showMkModal = ref(false)
const editingMkId = ref<number | null>(null)
const mkForm = reactive({ name: '', gender: '男', phone: '', areaName: '西南片区', position: '销售代表', username: '' })

const showTransferModal = ref(false)
const transferTargetArea = ref('华东片区')
const transferReason = ref('')

// 4.1.3 产品档案
const prodType = ref('ALL')
const prodKeyword = ref('')
const products = ref<ProductRow[]>([])
const prodCounts = ref({ total: 0, singleCount: 0, partCount: 0, completeCount: 0 })
const showProdModal = ref(false)
const editingProdId = ref<number | null>(null)
const prodAttachments = ref<AttachmentItem[]>([])
const prodForm = reactive({
  productType: '单体设备',
  productName: '',
  model: '',
  specParams: '',
  dimensions: '',
  refPrice: 0,
  weight: '',
  deliveryCycle: '30天',
  remark: ''
})

// RBAC & 字典
const users = ref<SysUserRow[]>([])
const dicts = ref<SysDictRow[]>([])
const showUserModal = ref(false)
const userForm = reactive({ username: '', realName: '', roleCode: 'SALES', deptName: '销售处', areaName: '西南片区', phone: '' })
const showDictModal = ref(false)
const dictForm = reactive({ dictType: 'INDUSTRY', dictLabel: '', dictValue: '', sortOrder: 1, remark: '' })

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3600)
}

function fmtMoney(v?: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadTeam() {
  const [a, m, l] = await Promise.all([
    listAreasApi('ALL'),
    listMarketersApi({ keyword: mkKeyword.value || undefined, areaName: areaFilter.value }),
    listTransferLogsApi()
  ])
  areas.value = a
  marketers.value = m
  logs.value = l
}

async function loadProducts() {
  const res = await searchProductsApi({ productType: prodType.value, keyword: prodKeyword.value || undefined })
  products.value = res.records
  prodCounts.value = res.counts
}

async function loadRbac() {
  const [u, d] = await Promise.all([listUsersApi(), listDictsApi('ALL')])
  users.value = u
  dicts.value = d
}

// 片区
function openAreaModal(a?: SalesAreaRow) {
  editingAreaId.value = a?.id ?? null
  Object.assign(areaForm, a ? { areaName: a.areaName, parentDept: a.parentDept, leaderName: a.leaderName || '', remark: a.remark || '' } : { areaName: '', parentDept: '销售处', leaderName: '', remark: '' })
  showAreaModal.value = true
}

async function saveArea() {
  try {
    if (editingAreaId.value) await updateAreaApi(editingAreaId.value, { ...areaForm })
    else await createAreaApi({ ...areaForm })
    showAreaModal.value = false
    notify('销售片区已保存')
    await loadTeam()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function removeArea(a: SalesAreaRow) {
  if (!confirm(`确认删除销售片区【${a.areaName}】吗？`)) return
  try {
    await deleteAreaApi(a.id)
    notify(`已删除片区 ${a.areaName}`)
    await loadTeam()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '删除失败', 'err')
  }
}

// 人员
function openMkModal(m?: MarketerRow) {
  editingMkId.value = m?.id ?? null
  Object.assign(mkForm, m ? { name: m.name, gender: m.gender || '男', phone: m.phone || '', areaName: m.areaName, position: m.position || '销售代表', username: m.username || '' } : { name: '', gender: '男', phone: '', areaName: areas.value[0]?.areaName || '西南片区', position: '销售代表', username: '' })
  showMkModal.value = true
}

async function saveMarketer() {
  try {
    if (editingMkId.value) await updateMarketerApi(editingMkId.value, { ...mkForm })
    else await createMarketerApi({ ...mkForm })
    showMkModal.value = false
    notify('营销人员档案已保存')
    await loadTeam()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function removeMarketer(m: MarketerRow) {
  if (!confirm(`确认删除营销人员【${m.name}】吗？`)) return
  await deleteMarketerApi(m.id)
  notify('营销人员已删除')
  await loadTeam()
}

function toggleSelect(id: number) {
  const idx = selectedIds.value.indexOf(id)
  if (idx >= 0) selectedIds.value.splice(idx, 1)
  else selectedIds.value.push(id)
}

function openBatchTransfer() {
  if (!selectedIds.value.length) {
    notify('请先勾选至少一名营销人员', 'err')
    return
  }
  transferTargetArea.value = areas.value[0]?.areaName || '华东片区'
  transferReason.value = ''
  showTransferModal.value = true
}

async function confirmBatchTransfer() {
  try {
    const res = await batchTransferApi({
      marketerIds: [...selectedIds.value],
      targetAreaName: transferTargetArea.value,
      reason: transferReason.value || '片区营销团队统筹调配'
    })
    showTransferModal.value = false
    selectedIds.value = []
    notify(`原子事务调动成功：${res.length} 名人员已调往【${transferTargetArea.value}】并写入轨迹日志`)
    await loadTeam()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '调动失败', 'err')
  }
}

// 产品
function openProdModal(p?: ProductRow) {
  editingProdId.value = p?.id ?? null
  prodAttachments.value = parseAttachments(p?.attachmentsJson)
  Object.assign(prodForm, p ? {
    productType: p.productType,
    productName: p.productName,
    model: p.model,
    specParams: p.specParams || '',
    dimensions: p.dimensions || '',
    refPrice: Number(p.refPrice),
    weight: p.weight || '',
    deliveryCycle: p.deliveryCycle || '30天',
    remark: p.remark || ''
  } : {
    productType: '单体设备',
    productName: '',
    model: '',
    specParams: '',
    dimensions: '',
    refPrice: 0,
    weight: '',
    deliveryCycle: '30天',
    remark: ''
  })
  showProdModal.value = true
}

async function onUploadProdFile(e: Event) {
  const f = (e.target as HTMLInputElement).files?.[0]
  if (!f) return
  try {
    const r = await uploadMember1FileApi(f)
    prodAttachments.value.push({ originalName: r.originalName, storedName: r.storedName })
    notify(`样本附件 ${r.originalName} 已上传`)
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '上传失败', 'err')
  }
}

async function saveProduct() {
  try {
    const payload = { ...prodForm, refPrice: Number(prodForm.refPrice), attachmentsJson: JSON.stringify(prodAttachments.value) }
    if (editingProdId.value) await updateProductApi(editingProdId.value, payload)
    else await createProductApi(payload)
    showProdModal.value = false
    notify('产品主数据及样本附件已保存')
    await loadProducts()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function removeProduct(p: ProductRow) {
  if (!confirm(`确认删除产品【${p.productName}】吗？`)) return
  await deleteProductApi(p.id)
  notify('产品档案已删除')
  await loadProducts()
}

// RBAC & Dict
async function saveUser() {
  try {
    await createUserApi({ ...userForm })
    showUserModal.value = false
    notify('系统账号已创建，请通知员工首次登录后修改密码')
    await loadRbac()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '创建失败', 'err')
  }
}

async function toggleUserEnabled(u: SysUserRow) {
  try {
    await updateUserApi(u.id, {
      realName: u.realName,
      roleCode: u.roleCode,
      deptName: u.deptName,
      areaName: u.areaName,
      phone: u.phone,
      enabled: !u.enabled
    })
    notify(`账号 ${u.username} 已${u.enabled ? '停用' : '启用'}`)
    await loadRbac()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '操作失败', 'err')
  }
}

async function saveDict() {
  try {
    await createDictApi({ ...dictForm })
    showDictModal.value = false
    notify('数据字典项已新增')
    await loadRbac()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '新增失败', 'err')
  }
}

async function removeDict(d: SysDictRow) {
  try {
    await deleteDictApi(d.id)
    notify('字典项已删除')
    await loadRbac()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '删除失败', 'err')
  }
}

onMounted(async () => {
  await Promise.all([loadTeam(), loadProducts(), loadRbac()])
})
</script>

<template>
  <div class="tp-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <section class="panel main-box">
      <div class="tabs-bar">
        <button class="tab-btn" :class="{ active: activeTab === 'team' }" @click="activeTab = 'team'">
          <Users :size="14" /> 销售片区、营销人员与批量调动（{{ marketers.length }}）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'products' }" @click="activeTab = 'products'">
          <Boxes :size="14" /> 三类产品档案与多附件样本（{{ prodCounts.total }}）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'rbac' }" @click="activeTab = 'rbac'">
          <Shield :size="14" /> 系统账号RBAC与数据字典中心（{{ users.length }} / {{ dicts.length }}）
        </button>
      </div>

      <!-- TAB 1: 片区 + 营销人员 + 批量调动 -->
      <div v-show="activeTab === 'team'" class="tab-body">
        <div class="sec-head">
          <strong>① 销售片区架构（引用保护不可误删）</strong>
          <button class="btn btn-sm btn-primary" @click="openAreaModal()"><Plus :size="13" /> 新建片区</button>
        </div>
        <div class="area-grid">
          <div v-for="a in areas" :key="a.id" class="area-card" :class="{ active: areaFilter === a.areaName }" @click="areaFilter = areaFilter === a.areaName ? 'ALL' : a.areaName; loadTeam()">
            <div class="ac-top">
              <span class="mono blue-c bold">{{ a.areaCode }}</span>
              <span class="badge badge-info">{{ a.parentDept }}</span>
            </div>
            <div class="ac-name">{{ a.areaName }}</div>
            <div class="sub">负责人：{{ a.leaderName || '-' }} · 在编 <strong class="mono">{{ a.marketerCount }}</strong> 人</div>
            <div class="ac-ops" @click.stop>
              <button class="btn btn-sm" @click="openAreaModal(a)"><Pencil :size="11" /></button>
              <button class="btn btn-sm" @click="removeArea(a)"><Trash2 :size="11" /></button>
            </div>
          </div>
        </div>

        <div class="sec-head" style="margin-top: 18px">
          <div class="filters">
            <strong>② 营销人员档案与跨片区批量调动</strong>
            <input v-model="mkKeyword" class="input" style="width: 200px" placeholder="搜索工号/姓名/职务" @keyup.enter="loadTeam" />
            <button class="btn btn-sm" @click="loadTeam">筛选</button>
          </div>
          <div class="op-row">
            <button class="btn btn-sm btn-primary" :disabled="!selectedIds.length" @click="openBatchTransfer">
              <ArrowRightLeft :size="13" /> 批量调动人员（已选 {{ selectedIds.length }}）
            </button>
            <button class="btn btn-sm" @click="openMkModal()"><Plus :size="13" /> 新增营销人员</button>
          </div>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th style="width: 40px">选</th>
                <th style="min-width: 90px">工号</th>
                <th>姓名 / 关联账号</th>
                <th>所属片区</th>
                <th>职务</th>
                <th>联系方式</th>
                <th style="width: 100px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="m in marketers" :key="m.id">
                <td><input type="checkbox" :checked="selectedIds.includes(m.id)" @change="toggleSelect(m.id)" /></td>
                <td class="mono bold nowrap">{{ m.empCode }}</td>
                <td class="nowrap">
                  <span class="bold">{{ m.name }}</span>
                  <span v-if="m.username" class="badge badge-neutral" style="margin-left: 6px">{{ m.username }}</span>
                </td>
                <td class="nowrap"><span class="badge badge-info">{{ m.areaName }}</span></td>
                <td class="nowrap">{{ m.position }}</td>
                <td class="mono nowrap">{{ m.phone || '-' }}</td>
                <td>
                  <div class="op-row op-nowrap">
                    <button class="btn btn-sm" @click="openMkModal(m)"><Pencil :size="12" /></button>
                    <button class="btn btn-sm" @click="removeMarketer(m)"><Trash2 :size="12" /></button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="sec-head" style="margin-top: 18px">
          <strong>③ 跨片区人员调动审计日志（{{ logs.length }} 条）</strong>
        </div>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>调动时间</th><th>工号 / 姓名</th><th>原片区 → 目标片区</th><th>调动原因</th><th>操作人</th></tr></thead>
            <tbody>
              <tr v-for="l in logs" :key="l.id">
                <td class="mono sub nowrap">{{ l.transferTime?.replace('T', ' ').slice(0, 16) }}</td>
                <td class="nowrap"><span class="mono">{{ l.empCode }}</span> <strong>{{ l.marketerName }}</strong></td>
                <td class="nowrap"><span class="badge badge-neutral">{{ l.fromAreaName }}</span> → <span class="badge badge-ok">{{ l.toAreaName }}</span></td>
                <td>{{ l.reason }}</td>
                <td class="nowrap">{{ l.operatorName }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: 4.1.3 三类产品档案 -->
      <div v-show="activeTab === 'products'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <button class="btn btn-sm" :class="{ 'btn-primary': prodType === 'ALL' }" @click="prodType = 'ALL'; loadProducts()">全部({{ prodCounts.total }})</button>
            <button class="btn btn-sm" :class="{ 'btn-primary': prodType === '单体设备' }" @click="prodType = '单体设备'; loadProducts()">单体设备({{ prodCounts.singleCount }})</button>
            <button class="btn btn-sm" :class="{ 'btn-primary': prodType === '备品备件' }" @click="prodType = '备品备件'; loadProducts()">备品备件({{ prodCounts.partCount }})</button>
            <button class="btn btn-sm" :class="{ 'btn-primary': prodType === '设备成套' }" @click="prodType = '设备成套'; loadProducts()">设备成套({{ prodCounts.completeCount }})</button>
            <input v-model="prodKeyword" class="input" style="width: 210px" placeholder="搜索产品名 / 型号 / 参数" @keyup.enter="loadProducts" />
          </div>
          <button class="btn btn-primary" @click="openProdModal()"><Plus :size="14" /> 新增产品档案</button>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th style="min-width: 100px">编号 / 分类</th>
                <th>产品名称 / 型号</th>
                <th>核心技术参数 / 尺寸重量</th>
                <th style="min-width: 120px">参考价 / 交期</th>
                <th>技术样本附件</th>
                <th style="width: 100px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="p in products" :key="p.id">
                <td class="nowrap">
                  <div class="mono bold blue-c">{{ p.productCode }}</div>
                  <span class="badge" :class="p.productType === '设备成套' ? 'badge-warn' : p.productType === '单体设备' ? 'badge-info' : 'badge-neutral'">{{ p.productType }}</span>
                </td>
                <td>
                  <div class="bold">{{ p.productName }}</div>
                  <div class="mono sub">{{ p.model }}</div>
                </td>
                <td>
                  <div style="font-size: 12px">{{ p.specParams }}</div>
                  <div class="sub mono">外形 {{ p.dimensions || '-' }} · 重 {{ p.weight || '-' }}</div>
                </td>
                <td class="nowrap">
                  <div class="mono bold ok-c">{{ fmtMoney(p.refPrice) }}</div>
                  <div class="sub">交期：{{ p.deliveryCycle || '-' }}</div>
                </td>
                <td>
                  <div class="att-col">
                    <template v-for="(att, i) in parseAttachments(p.attachmentsJson)" :key="i">
                      <a v-if="att.storedName" :href="member1DownloadUrl(att.storedName)" class="att-link"><Download :size="11" /> {{ att.originalName }}</a>
                      <span v-else class="sub">📄 {{ att.originalName }}</span>
                    </template>
                    <span v-if="!parseAttachments(p.attachmentsJson).length" class="sub">无样本附件</span>
                  </div>
                </td>
                <td>
                  <div class="op-row op-nowrap">
                    <button class="btn btn-sm" @click="openProdModal(p)"><Pencil :size="12" /></button>
                    <button class="btn btn-sm" @click="removeProduct(p)"><Trash2 :size="12" /></button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 3: RBAC账号与数据字典 -->
      <div v-show="activeTab === 'rbac'" class="tab-body">
        <div class="rbac-grid">
          <div>
            <div class="sec-head">
              <strong>系统用户与RBAC角色权限（{{ users.length }}）</strong>
              <button class="btn btn-sm btn-primary" @click="showUserModal = true"><Plus :size="12" /> 新增账号</button>
            </div>
            <div class="table-wrap">
              <table class="data-table">
                <thead><tr><th>账号 / 姓名</th><th>RBAC角色</th><th>部门 / 片区</th><th>状态</th><th>操作</th></tr></thead>
                <tbody>
                  <tr v-for="u in users" :key="u.id">
                    <td class="nowrap"><div class="mono bold">{{ u.username }}</div><div class="sub">{{ u.realName }}</div></td>
                    <td class="nowrap"><span class="badge badge-info mono">{{ u.roleCode }}</span></td>
                    <td class="nowrap">{{ u.deptName }} · {{ u.areaName }}</td>
                    <td class="nowrap"><span class="badge" :class="u.enabled ? 'badge-ok' : 'badge-danger'">{{ u.enabled ? '启用' : '停用' }}</span></td>
                    <td class="nowrap"><button class="btn btn-sm" @click="toggleUserEnabled(u)">{{ u.enabled ? '停用' : '启用' }}</button></td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div>
            <div class="sec-head">
              <strong>全系统数据字典（{{ dicts.length }}）</strong>
              <button class="btn btn-sm btn-primary" @click="showDictModal = true"><Plus :size="12" /> 新增字典</button>
            </div>
            <div class="table-wrap">
              <table class="data-table">
                <thead><tr><th>字典类型</th><th>名称 / 编码</th><th>备注</th><th>删</th></tr></thead>
                <tbody>
                  <tr v-for="d in dicts" :key="d.id">
                    <td class="mono nowrap">{{ d.dictType }}</td>
                    <td class="nowrap"><strong>{{ d.dictLabel }}</strong> <span class="sub mono">({{ d.dictValue }})</span></td>
                    <td class="sub">{{ d.remark || '-' }}</td>
                    <td><button class="btn btn-sm" @click="removeDict(d)"><Trash2 :size="11" /></button></td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 批量调动弹窗 -->
    <div v-if="showTransferModal" class="modal-backdrop" @click.self="showTransferModal = false">
      <div class="modal-box" style="max-width: 480px">
        <div class="modal-head">
          <h3>批量跨片区调动营销人员</h3>
          <button class="btn btn-sm" @click="showTransferModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <p class="sub" style="margin: 0 0 12px">已选中 <strong>{{ selectedIds.length }}</strong> 名营销人员，将在数据库单一事务中批量更新所属片区并写入调动日志。</p>
          <div class="f-item" style="margin-bottom: 10px">
            <label>目标销售片区 *</label>
            <select v-model="transferTargetArea" class="select">
              <option v-for="a in areas" :key="a.id" :value="a.areaName">{{ a.areaName }}（{{ a.parentDept }}）</option>
            </select>
          </div>
          <div class="f-item">
            <label>调动原因说明</label>
            <input v-model="transferReason" class="input" placeholder="如：支援华东核电重点标段营销攻关" />
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showTransferModal = false">取消</button>
          <button class="btn btn-primary" @click="confirmBatchTransfer">确认事务调动</button>
        </div>
      </div>
    </div>

    <!-- 片区弹窗 -->
    <div v-if="showAreaModal" class="modal-backdrop" @click.self="showAreaModal = false">
      <div class="modal-box" style="max-width: 460px">
        <div class="modal-head"><h3>{{ editingAreaId ? '编辑销售片区' : '新建销售片区' }}</h3><button class="btn btn-sm" @click="showAreaModal = false"><X :size="15" /></button></div>
        <div class="modal-body">
          <div class="f-item"><label>片区名称 *</label><input v-model="areaForm.areaName" class="input" /></div>
          <div class="f-item" style="margin-top: 8px"><label>上级部门 *</label><select v-model="areaForm.parentDept" class="select"><option>销售处</option><option>成套处</option><option>外贸处</option></select></div>
          <div class="f-item" style="margin-top: 8px"><label>片区负责人</label><input v-model="areaForm.leaderName" class="input" /></div>
          <div class="f-item" style="margin-top: 8px"><label>备注</label><input v-model="areaForm.remark" class="input" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showAreaModal = false">取消</button><button class="btn btn-primary" @click="saveArea">保存</button></div>
      </div>
    </div>

    <!-- 营销人员弹窗 -->
    <div v-if="showMkModal" class="modal-backdrop" @click.self="showMkModal = false">
      <div class="modal-box" style="max-width: 500px">
        <div class="modal-head"><h3>{{ editingMkId ? '编辑营销人员' : '新增营销人员' }}</h3><button class="btn btn-sm" @click="showMkModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item"><label>姓名 *</label><input v-model="mkForm.name" class="input" /></div>
          <div class="f-item"><label>性别</label><select v-model="mkForm.gender" class="select"><option>男</option><option>女</option></select></div>
          <div class="f-item"><label>所属片区 *</label><select v-model="mkForm.areaName" class="select"><option v-for="a in areas" :key="a.id" :value="a.areaName">{{ a.areaName }}</option></select></div>
          <div class="f-item"><label>职务</label><input v-model="mkForm.position" class="input" /></div>
          <div class="f-item"><label>联系方式</label><input v-model="mkForm.phone" class="input mono" /></div>
          <div class="f-item"><label>关联登录账号</label><input v-model="mkForm.username" class="input mono" placeholder="选填" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showMkModal = false">取消</button><button class="btn btn-primary" @click="saveMarketer">保存</button></div>
      </div>
    </div>

    <!-- 产品弹窗 -->
    <div v-if="showProdModal" class="modal-backdrop" @click.self="showProdModal = false">
      <div class="modal-box" style="max-width: 680px">
        <div class="modal-head"><h3>{{ editingProdId ? '编辑产品档案' : '新增产品档案' }}</h3><button class="btn btn-sm" @click="showProdModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item"><label>产品分类 *</label><select v-model="prodForm.productType" class="select"><option>单体设备</option><option>备品备件</option><option>设备成套</option></select></div>
          <div class="f-item"><label>参考价格(元) *</label><input v-model.number="prodForm.refPrice" type="number" class="input mono" /></div>
          <div class="f-item"><label>产品名称 *</label><input v-model="prodForm.productName" class="input" /></div>
          <div class="f-item"><label>规格型号 *</label><input v-model="prodForm.model" class="input mono" /></div>
          <div class="f-item span-2"><label>技术参数</label><input v-model="prodForm.specParams" class="input" /></div>
          <div class="f-item"><label>外形尺寸</label><input v-model="prodForm.dimensions" class="input" /></div>
          <div class="f-item"><label>重量 / 交期</label><input v-model="prodForm.deliveryCycle" class="input" placeholder="如 45天" /></div>
          <div class="f-item span-2">
            <label>多附件技术样本</label>
            <div class="op-row">
              <label class="btn btn-sm"><Upload :size="12" /> 上传技术样本PDF<input type="file" hidden @change="onUploadProdFile" /></label>
              <span v-for="(a, i) in prodAttachments" :key="i" class="badge badge-info">{{ a.originalName }}</span>
            </div>
          </div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showProdModal = false">取消</button><button class="btn btn-primary" @click="saveProduct">保存产品</button></div>
      </div>
    </div>

    <!-- 新增RBAC账号弹窗 -->
    <div v-if="showUserModal" class="modal-backdrop" @click.self="showUserModal = false">
      <div class="modal-box" style="max-width: 480px">
        <div class="modal-head"><h3>新增系统RBAC账号</h3><button class="btn btn-sm" @click="showUserModal = false"><X :size="15" /></button></div>
        <div class="modal-body grid-2">
          <div class="f-item"><label>登录账号 *</label><input v-model="userForm.username" class="input mono" /></div>
          <div class="f-item"><label>姓名 *</label><input v-model="userForm.realName" class="input" /></div>
          <div class="f-item">
            <label>角色编码 *</label>
            <select v-model="userForm.roleCode" class="select">
              <option>ADMIN</option><option>AREA_MGR</option><option>DEPT_MGR</option><option>EXEC_LEAD</option><option>CFO</option><option>SALES_CLERK</option><option>SALES</option><option>AFTERSALES</option>
            </select>
          </div>
          <div class="f-item"><label>所属部门</label><input v-model="userForm.deptName" class="input" /></div>
          <div class="f-item"><label>所属片区</label><input v-model="userForm.areaName" class="input" /></div>
          <div class="f-item"><label>电话</label><input v-model="userForm.phone" class="input mono" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showUserModal = false">取消</button><button class="btn btn-primary" @click="saveUser">创建账号</button></div>
      </div>
    </div>

    <!-- 新增字典弹窗 -->
    <div v-if="showDictModal" class="modal-backdrop" @click.self="showDictModal = false">
      <div class="modal-box" style="max-width: 440px">
        <div class="modal-head"><h3>新增数据字典项</h3><button class="btn btn-sm" @click="showDictModal = false"><X :size="15" /></button></div>
        <div class="modal-body">
          <div class="f-item"><label>字典类型 *</label><select v-model="dictForm.dictType" class="select"><option>INDUSTRY</option><option>BUYER_TYPE</option><option>DEPT_TYPE</option><option>CREDIT_LEVEL</option><option>SERVICE_TYPE</option></select></div>
          <div class="f-item" style="margin-top: 8px"><label>显示名称 *</label><input v-model="dictForm.dictLabel" class="input" /></div>
          <div class="f-item" style="margin-top: 8px"><label>编码值 *</label><input v-model="dictForm.dictValue" class="input mono" /></div>
          <div class="f-item" style="margin-top: 8px"><label>备注</label><input v-model="dictForm.remark" class="input" /></div>
        </div>
        <div class="modal-foot"><button class="btn" @click="showDictModal = false">取消</button><button class="btn btn-primary" @click="saveDict">保存</button></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.tp-page { display: flex; flex-direction: column; gap: 16px; }
.main-box { overflow: hidden; }
.tabs-bar { display: flex; gap: 4px; padding: 10px 18px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); }
.tab-btn { display: inline-flex; align-items: center; gap: 6px; padding: 10px 16px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-body { padding: 18px 20px; }
.sec-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 10px; font-size: 13px; }
.area-grid { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 10px; }
.area-card { padding: 12px; border: 1px solid var(--border-hairline); border-radius: 6px; background: var(--surface-subtle); cursor: pointer; display: flex; flex-direction: column; gap: 4px; position: relative; }
.area-card.active { border-color: var(--accent-hydraulic); background: var(--accent-hydraulic-soft); }
.ac-top { display: flex; justify-content: space-between; align-items: center; font-size: 11px; }
.ac-name { font-size: 14px; font-weight: 700; }
.ac-ops { display: flex; gap: 4px; margin-top: 6px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 12px; }
.filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.blue-c { color: var(--accent-hydraulic); }
.ok-c { color: var(--signal-emerald); }
.nowrap { white-space: nowrap; }
.op-row { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.op-nowrap { flex-wrap: nowrap; }
.att-col { display: flex; flex-direction: column; gap: 3px; font-size: 11px; }
.att-link { display: inline-flex; align-items: center; gap: 4px; color: var(--accent-hydraulic); text-decoration: none; }
.rbac-grid { display: grid; grid-template-columns: 1.2fr 1fr; gap: 18px; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
@media (max-width: 1120px) { .area-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); } .rbac-grid { grid-template-columns: 1fr; } }
</style>
