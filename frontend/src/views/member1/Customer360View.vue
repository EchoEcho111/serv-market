<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  addContactApi,
  createCustomerApi,
  deleteContactApi,
  deleteCustomerApi,
  getCustomerAggregateApi,
  searchCustomersApi,
  updateContactApi,
  updateCustomerApi,
  type CustomerAggregateDto,
  type CustomerContactRow,
  type CustomerRow
} from '@/api/member1'
import { Building2, Eye, Pencil, Plus, Search, ShieldCheck, Trash2, UserPlus, X } from 'lucide-vue-next'

const areas = ['西南片区', '华东片区', '华北片区', '华南片区', '西北片区']
const industries = ['石油化工', '电力核电', '冶金钢铁', '海洋油气', '建材环保', '工业制造']

const filter = reactive({ keyword: '', areaName: 'ALL', industry: 'ALL', creditLevel: 'ALL' })
const stats = ref({ totalCustomers: 0, aaaCount: 0, totalContacts: 0, totalDebtAmount: 0 })
const rows = ref<CustomerRow[]>([])
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

// 客户弹窗
const showCustModal = ref(false)
const editingCustId = ref<number | null>(null)
const custForm = reactive({
  customerName: '',
  areaName: '西南片区',
  industry: '石油化工',
  buyerType: '国企终端',
  orderRep: '',
  phone: '',
  region: '',
  address: '',
  creditLevel: 'AA',
  invoicePhone: '',
  invoiceAddr: '',
  bankName: '',
  bankAccount: '',
  taxNo: '',
  fax: '',
  zipCode: '',
  remark: ''
})

// 360抽屉
const detail = ref<CustomerAggregateDto | null>(null)
const activeTab = ref<'contacts' | 'opps' | 'contracts' | 'ar' | 'visits'>('contacts')

// 关键人物表单
const showContactModal = ref(false)
const editingContactId = ref<number | null>(null)
const contactForm = reactive({
  name: '',
  gender: '男',
  birthday: '',
  title: '',
  phone: '',
  directLeader: '',
  dutyRole: '部门主管',
  primaryContact: false,
  remark: ''
})

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3600)
}

function fmtMoney(v?: number | null) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadList() {
  const res = await searchCustomersApi({
    keyword: filter.keyword || undefined,
    areaName: filter.areaName,
    industry: filter.industry,
    creditLevel: filter.creditLevel
  })
  rows.value = res.records
  stats.value = res.stats
}

function openCreateCust() {
  editingCustId.value = null
  Object.assign(custForm, {
    customerName: '',
    areaName: '西南片区',
    industry: '石油化工',
    buyerType: '国企终端',
    orderRep: '',
    phone: '',
    region: '',
    address: '',
    creditLevel: 'AA',
    invoicePhone: '',
    invoiceAddr: '',
    bankName: '',
    bankAccount: '',
    taxNo: '',
    fax: '',
    zipCode: '',
    remark: ''
  })
  showCustModal.value = true
}

function openEditCust(c: CustomerRow) {
  editingCustId.value = c.id
  Object.assign(custForm, {
    customerName: c.customerName,
    areaName: c.areaName || '西南片区',
    industry: c.industry || '石油化工',
    buyerType: c.buyerType || '国企终端',
    orderRep: c.orderRep || '',
    phone: c.phone || '',
    region: c.region || '',
    address: c.address || '',
    creditLevel: c.creditLevel || 'A',
    invoicePhone: c.invoicePhone || '',
    invoiceAddr: c.invoiceAddr || '',
    bankName: c.bankName || '',
    bankAccount: c.bankAccount || '',
    taxNo: c.taxNo || '',
    fax: c.fax || '',
    zipCode: c.zipCode || '',
    remark: c.remark || ''
  })
  showCustModal.value = true
}

async function saveCustomer() {
  try {
    if (editingCustId.value) {
      await updateCustomerApi(editingCustId.value, { ...custForm })
      notify('客户档案已更新')
    } else {
      await createCustomerApi({ ...custForm })
      notify('新客户档案已入库（通过名称唯一性校验）')
    }
    showCustModal.value = false
    await loadList()
    if (detail.value && editingCustId.value === detail.value.customer.id) {
      detail.value = await getCustomerAggregateApi(detail.value.customer.id)
    }
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function removeCustomer(c: CustomerRow) {
  if (!confirm(`确认删除客户档案【${c.customerName}】吗？`)) return
  try {
    await deleteCustomerApi(c.id)
    notify(`已删除客户 ${c.customerCode}`)
    await loadList()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '删除失败', 'err')
  }
}

async function open360(c: CustomerRow) {
  detail.value = await getCustomerAggregateApi(c.id)
  activeTab.value = 'contacts'
}

function openAddContact() {
  editingContactId.value = null
  Object.assign(contactForm, {
    name: '',
    gender: '男',
    birthday: '',
    title: '',
    phone: '',
    directLeader: '',
    dutyRole: '部门主管',
    primaryContact: false,
    remark: ''
  })
  showContactModal.value = true
}

function openEditContact(ct: CustomerContactRow) {
  editingContactId.value = ct.id
  Object.assign(contactForm, {
    name: ct.name,
    gender: ct.gender || '男',
    birthday: ct.birthday || '',
    title: ct.title || '',
    phone: ct.phone || '',
    directLeader: ct.directLeader || '',
    dutyRole: ct.dutyRole || '部门主管',
    primaryContact: ct.primaryContact,
    remark: ct.remark || ''
  })
  showContactModal.value = true
}

async function saveContact() {
  if (!detail.value) return
  try {
    const payload = { ...contactForm, birthday: contactForm.birthday || null }
    if (editingContactId.value) {
      await updateContactApi(detail.value.customer.id, editingContactId.value, payload)
      notify('关键人物信息已更新')
    } else {
      await addContactApi(detail.value.customer.id, payload)
      notify('已添加客户关键人物')
    }
    showContactModal.value = false
    detail.value = await getCustomerAggregateApi(detail.value.customer.id)
    await loadList()
  } catch (e: unknown) {
    notify(e instanceof Error ? e.message : '操作失败', 'err')
  }
}

async function removeContact(ct: CustomerContactRow) {
  if (!detail.value || !confirm(`确认删除关键人物【${ct.name}】吗？`)) return
  await deleteContactApi(ct.id)
  notify('关键人物已删除')
  detail.value = await getCustomerAggregateApi(detail.value.customer.id)
  await loadList()
}

onMounted(loadList)
</script>

<template>
  <div class="c360-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- KPI 汇总带 -->
    <section class="kpi-4">
      <div class="panel kpi">
        <span class="k-lbl">在册客户单位总数</span>
        <strong class="k-val mono blue-c">{{ stats.totalCustomers }} 家</strong>
      </div>
      <div class="panel kpi">
        <span class="k-lbl">AAA 战略优信客户</span>
        <strong class="k-val mono ok-c">{{ stats.aaaCount }} 家</strong>
      </div>
      <div class="panel kpi">
        <span class="k-lbl">建档关键决策人物</span>
        <strong class="k-val mono">{{ stats.totalContacts }} 人</strong>
      </div>
      <div class="panel kpi">
        <span class="k-lbl">全厂客户当前欠款总额</span>
        <strong class="k-val mono warn-c">{{ (stats.totalDebtAmount / 10000).toFixed(2) }} 万元</strong>
      </div>
    </section>

    <section class="panel box">
      <div class="toolbar">
        <div class="filters">
          <div class="search-box">
            <Search :size="14" class="s-ic" />
            <input v-model="filter.keyword" class="input s-inp" placeholder="搜索客户编号 / 单位名称 / 订货代表" @keyup.enter="loadList" />
          </div>
          <select v-model="filter.areaName" class="select" @change="loadList">
            <option value="ALL">全部片区</option>
            <option v-for="a in areas" :key="a" :value="a">{{ a }}</option>
          </select>
          <select v-model="filter.industry" class="select" @change="loadList">
            <option value="ALL">全部行业</option>
            <option v-for="i in industries" :key="i" :value="i">{{ i }}</option>
          </select>
          <select v-model="filter.creditLevel" class="select" @change="loadList">
            <option value="ALL">全部信用等级</option>
            <option value="AAA">AAA 战略优信</option>
            <option value="AA">AA 优质客户</option>
            <option value="A">A 标准客户</option>
          </select>
          <button class="btn" @click="loadList">查询</button>
        </div>
        <button class="btn btn-primary" @click="openCreateCust">
          <Plus :size="14" /> 新增客户档案
        </button>
      </div>

      <div class="table-wrap">
        <table class="data-table">
          <thead>
            <tr>
              <th style="min-width: 120px">客户编号</th>
              <th>单位名称 / 税务识别号</th>
              <th style="min-width: 110px">片区 / 行业</th>
              <th style="min-width: 110px">订货代表 / 电话</th>
              <th style="min-width: 90px">信用等级</th>
              <th style="min-width: 120px">当前欠款(元)</th>
              <th style="width: 220px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="c in rows" :key="c.id">
              <td class="mono bold blue-c nowrap link" @click="open360(c)">{{ c.customerCode }}</td>
              <td>
                <div class="bold">{{ c.customerName }}</div>
                <div class="sub mono">税号：{{ c.taxNo || '未维护' }} · {{ c.buyerType }}</div>
              </td>
              <td class="nowrap">
                <div>{{ c.areaName }}</div>
                <div class="sub">{{ c.industry }}</div>
              </td>
              <td class="nowrap">
                <div>{{ c.orderRep || '-' }}</div>
                <div class="sub mono">{{ c.phone || '-' }}</div>
              </td>
              <td class="nowrap">
                <span class="badge" :class="c.creditLevel === 'AAA' ? 'badge-ok' : c.creditLevel === 'AA' ? 'badge-info' : 'badge-neutral'">
                  <ShieldCheck :size="11" /> {{ c.creditLevel }}
                </span>
              </td>
              <td class="mono bold nowrap" :class="Number(c.debtAmount) > 0 ? 'warn-c' : 'ok-c'">
                {{ fmtMoney(c.debtAmount) }}
              </td>
              <td>
                <div class="op-row op-nowrap">
                  <button class="btn btn-sm btn-primary" @click="open360(c)"><Eye :size="13" /> 360°全景</button>
                  <button class="btn btn-sm" title="编辑客户" @click="openEditCust(c)"><Pencil :size="13" /></button>
                  <button class="btn btn-sm" title="删除客户" @click="removeCustomer(c)"><Trash2 :size="13" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- 4.1.1.2 客户360°全景大抽屉（5大关联页签） -->
    <div v-if="detail" class="drawer-backdrop" @click.self="detail = null">
      <div class="drawer-box" style="width: min(800px, 96vw)">
        <div class="modal-head">
          <div>
            <div class="mono blue-c" style="font-size: 12px">{{ detail.customer.customerCode }} · {{ detail.customer.areaName }} · {{ detail.customer.industry }}</div>
            <h3 style="margin: 2px 0 0; display: flex; align-items: center; gap: 8px">
              <Building2 :size="17" /> {{ detail.customer.customerName }}
            </h3>
          </div>
          <button class="btn btn-sm" @click="detail = null"><X :size="15" /></button>
        </div>

        <div class="modal-body drawer-bg">
          <!-- 客户全景指标卡 -->
          <div class="mini-kpi">
            <div class="panel mk"><span>关键人物</span><strong class="mono">{{ detail.kpi.contactCount }} 人</strong></div>
            <div class="panel mk"><span>项目机会</span><strong class="mono blue-c">{{ detail.kpi.oppCount }} 项</strong></div>
            <div class="panel mk"><span>签约合同额</span><strong class="mono">{{ (detail.kpi.totalContractAmount / 10000).toFixed(1) }} 万</strong></div>
            <div class="panel mk"><span>当前欠款 / 逾期</span><strong class="mono warn-c">{{ (detail.customer.debtAmount / 10000).toFixed(1) }} 万 / {{ detail.kpi.overdueArCount }} 笔</strong></div>
          </div>

          <!-- 开票与财务资料速览 -->
          <div class="panel tax-box">
            <div><span class="sub">开户银行：</span><strong>{{ detail.customer.bankName || '-' }}</strong></div>
            <div><span class="sub">银行账号：</span><span class="mono">{{ detail.customer.bankAccount || '-' }}</span></div>
            <div><span class="sub">纳税识别号：</span><span class="mono">{{ detail.customer.taxNo || '-' }}</span></div>
            <div><span class="sub">开票地址电话：</span><span>{{ detail.customer.invoiceAddr || detail.customer.address || '-' }} · {{ detail.customer.invoicePhone || detail.customer.phone || '-' }}</span></div>
          </div>

          <!-- 5大关联页签 -->
          <div class="panel tab-card">
            <div class="tabs-bar">
              <button class="tab-btn" :class="{ active: activeTab === 'contacts' }" @click="activeTab = 'contacts'">① 关键人物({{ detail.contacts.length }})</button>
              <button class="tab-btn" :class="{ active: activeTab === 'opps' }" @click="activeTab = 'opps'">② 项目机会({{ detail.opportunities.length }})</button>
              <button class="tab-btn" :class="{ active: activeTab === 'contracts' }" @click="activeTab = 'contracts'">③ 合同信息({{ detail.contracts.length }})</button>
              <button class="tab-btn" :class="{ active: activeTab === 'ar' }" @click="activeTab = 'ar'">④ 应收回款({{ detail.arPlans.length }})</button>
              <button class="tab-btn" :class="{ active: activeTab === 'visits' }" @click="activeTab = 'visits'">⑤ 售后与来访</button>
            </div>

            <!-- Tab 1: 关键人物CRUD -->
            <div v-show="activeTab === 'contacts'" class="tab-inner">
              <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px">
                <span class="sub">维护客户决策链（决策者 / 部门主管 / 普通员工）</span>
                <button class="btn btn-sm btn-primary" @click="openAddContact"><UserPlus :size="13" /> 添加关键人物</button>
              </div>
              <div class="table-wrap">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>姓名 / 编号</th>
                      <th>职位 / 决策角色</th>
                      <th>联系方式 / 上级</th>
                      <th>备注</th>
                      <th style="width: 90px">操作</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-if="!detail.contacts.length"><td colspan="5" class="empty">暂无关键人物记录</td></tr>
                    <tr v-for="ct in detail.contacts" :key="ct.id">
                      <td class="nowrap">
                        <div class="bold">{{ ct.name }} <span v-if="ct.primaryContact" class="badge badge-ok">主联系人</span></div>
                        <div class="sub mono">{{ ct.contactCode }} · {{ ct.gender }}</div>
                      </td>
                      <td class="nowrap">
                        <div>{{ ct.title || '-' }}</div>
                        <span class="badge" :class="ct.dutyRole === '决策者' ? 'badge-warn' : 'badge-info'">{{ ct.dutyRole }}</span>
                      </td>
                      <td class="nowrap">
                        <div class="mono">{{ ct.phone || '-' }}</div>
                        <div class="sub">上级：{{ ct.directLeader || '-' }}</div>
                      </td>
                      <td class="sub">{{ ct.remark || '-' }}</td>
                      <td>
                        <div class="op-row op-nowrap">
                          <button class="btn btn-sm" @click="openEditContact(ct)"><Pencil :size="12" /></button>
                          <button class="btn btn-sm" @click="removeContact(ct)"><Trash2 :size="12" /></button>
                        </div>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <!-- Tab 2: 关联商机 -->
            <div v-show="activeTab === 'opps'" class="tab-inner">
              <div class="table-wrap">
                <table class="data-table">
                  <thead><tr><th>机会编号</th><th>商机名称 / 项目</th><th>片区</th><th>预算(元)</th><th>状态</th></tr></thead>
                  <tbody>
                    <tr v-if="!detail.opportunities.length"><td colspan="5" class="empty">暂无关联项目机会</td></tr>
                    <tr v-for="o in detail.opportunities" :key="o.id">
                      <td class="mono bold blue-c nowrap">{{ o.oppNo }}</td>
                      <td><div class="bold">{{ o.oppName }}</div><div class="sub">{{ o.projectName }}</div></td>
                      <td class="nowrap">{{ o.areaName }}</td>
                      <td class="mono nowrap">{{ fmtMoney(o.budgetAmount) }}</td>
                      <td class="nowrap"><span class="badge badge-info">{{ o.status }}</span></td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <!-- Tab 3: 关联合同 -->
            <div v-show="activeTab === 'contracts'" class="tab-inner">
              <div class="table-wrap">
                <table class="data-table">
                  <thead><tr><th>合同号</th><th>项目名称 / 部门</th><th>总额 / 已回款</th><th>生产进度</th><th>审批状态</th></tr></thead>
                  <tbody>
                    <tr v-if="!detail.contracts.length"><td colspan="5" class="empty">暂无关联销售合同</td></tr>
                    <tr v-for="con in detail.contracts" :key="con.id">
                      <td class="mono bold blue-c nowrap">{{ con.contractNo }}</td>
                      <td><div class="bold">{{ con.contractName }}</div><div class="sub">{{ con.deptName }} · 交期 {{ con.deliveryDate || '-' }}</div></td>
                      <td class="mono nowrap">
                        <div class="bold">{{ fmtMoney(con.totalAmount) }}</div>
                        <div class="sub ok-c">已收 {{ fmtMoney(con.paidAmount) }}</div>
                      </td>
                      <td class="mono nowrap">{{ con.overallProgress }}%</td>
                      <td class="nowrap"><span class="badge" :class="con.approvalStatus === 'APPROVED' ? 'badge-ok' : 'badge-warn'">{{ con.approvalStatus }}</span></td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <!-- Tab 4: 应收计划 -->
            <div v-show="activeTab === 'ar'" class="tab-inner">
              <div class="table-wrap">
                <table class="data-table">
                  <thead><tr><th>应收单号</th><th>期次 / 合同号</th><th>应收 / 已核销</th><th>到期日</th><th>状态</th></tr></thead>
                  <tbody>
                    <tr v-if="!detail.arPlans.length"><td colspan="5" class="empty">暂无应收账款计划</td></tr>
                    <tr v-for="ar in detail.arPlans" :key="ar.id">
                      <td class="mono nowrap">{{ ar.arNo }}</td>
                      <td><div class="bold">{{ ar.stageName }}</div><div class="sub mono">{{ ar.contractNo }}</div></td>
                      <td class="mono nowrap">{{ fmtMoney(ar.planAmount) }} / <span class="ok-c">{{ fmtMoney(ar.receivedAmount) }}</span></td>
                      <td class="mono nowrap">{{ ar.dueDate }}</td>
                      <td class="nowrap">
                        <span class="badge" :class="ar.arStatus === 'PAID' ? 'badge-ok' : ar.arStatus === 'OVERDUE' ? 'badge-danger' : 'badge-warn'">
                          {{ ar.arStatus === 'OVERDUE' ? `逾期${ar.overdueDays}天` : ar.arStatus }}
                        </span>
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <!-- Tab 5: 来访与售后摘要 -->
            <div v-show="activeTab === 'visits'" class="tab-inner">
              <div class="sec-t">客户来访记录</div>
              <div v-for="(v, idx) in detail.visits" :key="idx" class="feed-card">
                <div class="f-row"><strong>{{ v.matter }}</strong><span class="mono sub">{{ v.date }}</span></div>
                <div class="sub">{{ v.liaison }} · {{ v.status }}</div>
              </div>
              <div class="sec-t" style="margin-top: 12px">售后与4S维保记录</div>
              <div v-for="(af, idx) in detail.afterSales" :key="idx" class="feed-card">
                <div class="f-row"><strong class="mono">{{ af.contractNo }} · {{ af.contractName }}</strong><span class="badge badge-ok">{{ af.status }}</span></div>
                <div class="sub">{{ af.serviceScope }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 客户新增/编辑弹窗 -->
    <div v-if="showCustModal" class="modal-backdrop" @click.self="showCustModal = false">
      <div class="modal-box" style="max-width: 760px">
        <div class="modal-head">
          <h3>{{ editingCustId ? '编辑客户档案' : '新增客户档案（强制名称唯一性防重）' }}</h3>
          <button class="btn btn-sm" @click="showCustModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="grid-3">
            <div class="f-item span-2">
              <label>单位名称 *（唯一不可重复）</label>
              <input v-model="custForm.customerName" class="input" placeholder="请输入工商注册完整单位名称" />
            </div>
            <div class="f-item">
              <label>信用等级</label>
              <select v-model="custForm.creditLevel" class="select">
                <option value="AAA">AAA 战略优信</option>
                <option value="AA">AA 优质客户</option>
                <option value="A">A 标准客户</option>
              </select>
            </div>
            <div class="f-item">
              <label>所属片区</label>
              <select v-model="custForm.areaName" class="select">
                <option v-for="a in areas" :key="a" :value="a">{{ a }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>所属行业</label>
              <select v-model="custForm.industry" class="select">
                <option v-for="i in industries" :key="i" :value="i">{{ i }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>买方属性</label>
              <select v-model="custForm.buyerType" class="select">
                <option>国企终端</option><option>成套总包</option><option>外贸合作</option><option>终端客户</option>
              </select>
            </div>
            <div class="f-item"><label>订货代表</label><input v-model="custForm.orderRep" class="input" /></div>
            <div class="f-item"><label>联系电话</label><input v-model="custForm.phone" class="input mono" /></div>
            <div class="f-item"><label>所在地区</label><input v-model="custForm.region" class="input" /></div>
            <div class="f-item span-2"><label>公司地址</label><input v-model="custForm.address" class="input" /></div>
            <div class="f-item"><label>邮政编码</label><input v-model="custForm.zipCode" class="input mono" /></div>
            <div class="f-item"><label>开户银行</label><input v-model="custForm.bankName" class="input" /></div>
            <div class="f-item"><label>银行账号</label><input v-model="custForm.bankAccount" class="input mono" /></div>
            <div class="f-item"><label>纳税人识别号</label><input v-model="custForm.taxNo" class="input mono" /></div>
            <div class="f-item"><label>开票电话</label><input v-model="custForm.invoicePhone" class="input mono" /></div>
            <div class="f-item span-2"><label>开票地址</label><input v-model="custForm.invoiceAddr" class="input" /></div>
            <div class="f-item span-3"><label>备注说明</label><input v-model="custForm.remark" class="input" /></div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showCustModal = false">取消</button>
          <button class="btn btn-primary" @click="saveCustomer">保存客户档案</button>
        </div>
      </div>
    </div>

    <!-- 关键人物弹窗 -->
    <div v-if="showContactModal" class="modal-backdrop" @click.self="showContactModal = false">
      <div class="modal-box" style="max-width: 560px">
        <div class="modal-head">
          <h3>{{ editingContactId ? '编辑关键人物' : '新增客户关键人物' }}</h3>
          <button class="btn btn-sm" @click="showContactModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="grid-2">
            <div class="f-item"><label>姓名 *</label><input v-model="contactForm.name" class="input" /></div>
            <div class="f-item">
              <label>性别</label>
              <select v-model="contactForm.gender" class="select"><option>男</option><option>女</option></select>
            </div>
            <div class="f-item"><label>职位</label><input v-model="contactForm.title" class="input" /></div>
            <div class="f-item">
              <label>决策角色</label>
              <select v-model="contactForm.dutyRole" class="select">
                <option>决策者</option><option>部门主管</option><option>普通员工</option>
              </select>
            </div>
            <div class="f-item"><label>联系方式</label><input v-model="contactForm.phone" class="input mono" /></div>
            <div class="f-item"><label>直接上级</label><input v-model="contactForm.directLeader" class="input" /></div>
            <div class="f-item"><label>生日</label><input v-model="contactForm.birthday" type="date" class="input mono" /></div>
            <div class="f-item" style="justify-content: flex-end">
              <label class="chk-lbl"><input v-model="contactForm.primaryContact" type="checkbox" /> 设为主要联系人</label>
            </div>
            <div class="f-item span-2"><label>备注</label><input v-model="contactForm.remark" class="input" /></div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showContactModal = false">取消</button>
          <button class="btn btn-primary" @click="saveContact">保存人物信息</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.c360-page { display: flex; flex-direction: column; gap: 16px; }
.kpi-4 { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.kpi { padding: 14px 16px; display: flex; flex-direction: column; gap: 4px; }
.k-lbl { font-size: 12px; color: var(--ink-muted); }
.k-val { font-size: 20px; font-weight: 800; }
.ok-c { color: var(--signal-emerald); }
.warn-c { color: var(--signal-amber); }
.blue-c { color: var(--accent-hydraulic); }
.box { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 250px; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.nowrap { white-space: nowrap; }
.link { cursor: pointer; }
.link:hover { text-decoration: underline; }
.op-row { display: flex; gap: 6px; align-items: center; }
.op-nowrap { flex-wrap: nowrap; }
.drawer-bg { background: var(--surface-canvas); display: flex; flex-direction: column; gap: 12px; }
.mini-kpi { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 8px; }
.mk { padding: 10px 12px; display: flex; flex-direction: column; gap: 2px; font-size: 11px; color: var(--ink-muted); }
.mk strong { font-size: 15px; color: var(--ink-primary); }
.tax-box { padding: 12px 14px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 6px 14px; font-size: 12px; }
.tab-card { overflow: hidden; }
.tabs-bar { display: flex; gap: 2px; padding: 8px 12px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); overflow-x: auto; overflow-y: hidden; }
.tab-btn { padding: 8px 12px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 12px; font-weight: 600; cursor: pointer; white-space: nowrap; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-inner { padding: 14px; }
.sec-t { font-size: 12px; font-weight: 700; color: var(--ink-secondary); margin-bottom: 8px; }
.feed-card { padding: 9px 12px; border: 1px solid var(--border-hairline); border-radius: 6px; background: var(--surface-subtle); margin-bottom: 6px; font-size: 12px; }
.f-row { display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 3px; }
.grid-3 { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.span-2 { grid-column: span 2; }
.span-3 { grid-column: span 3; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.chk-lbl { display: inline-flex; flex-direction: row !important; align-items: center; gap: 6px; cursor: pointer; }
.empty { text-align: center; padding: 24px; color: var(--ink-muted); }
@media (max-width: 1120px) { .kpi-4, .mini-kpi { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
</style>
