<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  createPriceItemApi,
  createQuoteApi,
  deletePriceItemApi,
  deleteQuoteApi,
  downloadQuoteCsvApi,
  fetchPriceBookApi,
  fetchQuoteCatalogApi,
  fetchQuotesApi,
  searchOpportunitiesApi,
  updatePriceItemApi,
  type OpportunityRow,
  type PriceBookRow,
  type QuoteCatalogItem,
  type QuoteCompetitorDto,
  type QuoteItemDto,
  type QuoteRow
} from '@/api/member2'
import { Download, Eye, Pencil, Plus, Printer, RefreshCw, Search, Trash2, X } from 'lucide-vue-next'

const activeTab = ref<'price' | 'quote'>('price')
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)
function showToast(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3200)
}

// 4.4 价格本状态
const priceDept = ref('销售处')
const priceType = ref('单泵')
const priceKeyword = ref('')
const priceRows = ref<PriceBookRow[]>([])
const showPriceModal = ref(false)
const editingPriceId = ref<number | null>(null)
const priceForm = reactive({
  deptCode: '销售处',
  productType: '单泵',
  productCode: '',
  productName: '',
  productModel: '',
  unit: '台',
  baseQuantity: 1,
  unitPrice: 0,
  specDesc: '',
  remark: ''
})

// 4.2.4 报价单状态
const quotes = ref<QuoteRow[]>([])
const quoteKeyword = ref('')
const opportunities = ref<OpportunityRow[]>([])
const showQuoteModal = ref(false)
const previewQuote = ref<QuoteRow | null>(null)
const catalog = ref<QuoteCatalogItem[]>([])

const quoteForm = reactive({
  oppId: null as number | null,
  oppNo: '',
  customerId: null as number | null,
  customerName: '',
  projectName: '',
  quoteName: '',
  quoteType: '初次报价',
  deptCode: '销售处',
  taxRate: 13,
  quoteDate: new Date().toISOString().slice(0, 10),
  remark: ''
})
const selectedQuoteItems = ref<QuoteItemDto[]>([])
const competitors = ref<QuoteCompetitorDto[]>([])

const quoteSubtotal = computed(() =>
  Number(selectedQuoteItems.value.reduce((acc, i) => acc + Number(i.quantity || 0) * Number(i.unitPrice || 0), 0).toFixed(2))
)
const quoteTotalWithTax = computed(() =>
  Number((quoteSubtotal.value * (1 + Number(quoteForm.taxRate || 0) / 100)).toFixed(2))
)

function fmtMoney(v: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function loadPrices() {
  priceRows.value = await fetchPriceBookApi({
    deptCode: priceDept.value,
    productType: priceType.value,
    keyword: priceKeyword.value || undefined
  })
}

async function loadQuotes() {
  quotes.value = await fetchQuotesApi(quoteKeyword.value || undefined)
}

function openAddPrice() {
  editingPriceId.value = null
  Object.assign(priceForm, {
    deptCode: priceDept.value === 'ALL' ? '销售处' : priceDept.value,
    productType: priceType.value === 'ALL' ? '单泵' : priceType.value,
    productCode: '',
    productName: '',
    productModel: '',
    unit: '台',
    baseQuantity: 1,
    unitPrice: 0,
    specDesc: '',
    remark: ''
  })
  showPriceModal.value = true
}

function openEditPrice(p: PriceBookRow) {
  editingPriceId.value = p.id
  Object.assign(priceForm, {
    deptCode: p.deptCode,
    productType: p.productType,
    productCode: p.productCode,
    productName: p.productName,
    productModel: p.productModel,
    unit: p.unit,
    baseQuantity: p.baseQuantity,
    unitPrice: Number(p.unitPrice),
    specDesc: p.specDesc || '',
    remark: p.remark || ''
  })
  showPriceModal.value = true
}

async function handleSavePrice() {
  try {
    const payload = { ...priceForm, unitPrice: Number(priceForm.unitPrice), effective: true }
    if (editingPriceId.value) {
      await updatePriceItemApi(editingPriceId.value, payload)
      showToast('价格本条目已更新')
    } else {
      await createPriceItemApi(payload)
      showToast(`已在[${priceForm.deptCode}]新增价格本条目`)
    }
    showPriceModal.value = false
    await loadPrices()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '保存失败', 'err')
  }
}

async function handleDeletePrice(p: PriceBookRow) {
  if (!confirm(`确认从[${p.deptCode}]删除价格本条目 ${p.productName} 吗？`)) return
  try {
    await deletePriceItemApi(p.id)
    showToast('已删除价格本条目')
    await loadPrices()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '删除失败', 'err')
  }
}

// 4.2.4 菜单式报价单
async function openCreateQuote() {
  Object.assign(quoteForm, {
    oppId: null,
    oppNo: '',
    customerId: null,
    customerName: '',
    projectName: '',
    quoteName: '',
    quoteType: '初次报价',
    deptCode: '销售处',
    taxRate: 13,
    quoteDate: new Date().toISOString().slice(0, 10),
    remark: ''
  })
  selectedQuoteItems.value = []
  competitors.value = [{ competitorName: '', competitorPrice: 0, remark: '' }]
  catalog.value = await fetchQuoteCatalogApi(quoteForm.deptCode)
  showQuoteModal.value = true
}

async function onQuoteDeptChange() {
  catalog.value = await fetchQuoteCatalogApi(quoteForm.deptCode)
}

function onQuoteSelectOpp(e: Event) {
  const id = Number((e.target as HTMLSelectElement).value)
  const o = opportunities.value.find((x) => x.id === id)
  if (o) {
    quoteForm.oppId = o.id
    quoteForm.oppNo = o.oppNo
    quoteForm.customerId = o.customerId ?? null
    quoteForm.customerName = o.customerName
    quoteForm.projectName = o.projectName
    if (!quoteForm.quoteName) quoteForm.quoteName = `${o.projectName}报价单`
  }
}

function addFromCatalog(item: QuoteCatalogItem) {
  const existing = selectedQuoteItems.value.find((x) => x.productCode === item.productCode)
  if (existing) {
    existing.quantity += 1
    existing.lineTotal = existing.quantity * existing.unitPrice
    return
  }
  selectedQuoteItems.value.push({
    productCode: item.productCode,
    productName: item.productName,
    productModel: item.productModel,
    partStock: item.partStock,
    inventoryQty: item.inventoryQty,
    quantity: 1,
    unitPrice: Number(item.unitPrice),
    lineTotal: Number(item.unitPrice),
    stagnant: item.stagnant
  })
}

async function handleSaveQuote() {
  if (!quoteForm.customerName.trim() || !quoteForm.quoteName.trim()) {
    showToast('请填写报价名称与客户名称', 'err')
    return
  }
  if (selectedQuoteItems.value.length === 0) {
    showToast('请从左侧价格本产品目录勾选至少一项产品', 'err')
    return
  }
  try {
    await createQuoteApi({
      ...quoteForm,
      taxRate: Number(quoteForm.taxRate),
      items: selectedQuoteItems.value,
      competitors: competitors.value.filter((c) => c.competitorName.trim())
    })
    showToast('报价单已自动汇总税额并保存')
    showQuoteModal.value = false
    await loadQuotes()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '保存报价单失败', 'err')
  }
}

async function handleDeleteQuote(q: QuoteRow) {
  if (!confirm(`确定删除报价单【${q.quoteNo}】吗？`)) return
  await deleteQuoteApi(q.id)
  showToast('报价单已删除')
  await loadQuotes()
}

function printSheet() {
  window.print()
}

onMounted(async () => {
  const [, , oppRes] = await Promise.all([loadPrices(), loadQuotes(), searchOpportunitiesApi({ status: 'ALL' })])
  opportunities.value = oppRes.records.filter((o) => o.status !== 'CLOSED')
})
</script>

<template>
  <div class="pq-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <section class="panel main-box">
      <div class="tabs-bar">
        <button class="tab-btn" :class="{ active: activeTab === 'price' }" @click="activeTab = 'price'">
          分部门价格本管理（销售/成套/外贸独立定价）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'quote' }" @click="activeTab = 'quote'">
          菜单式销售报价单与竞品对比（{{ quotes.length }}）
        </button>
      </div>

      <!-- TAB 1: 4.4 分部门价格本 -->
      <div v-show="activeTab === 'price'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <div class="seg-group">
              <button v-for="d in ['销售处', '成套处', '外贸处', 'ALL']" :key="d"
                class="seg-btn" :class="{ active: priceDept === d }"
                @click="priceDept = d; loadPrices()"
              >{{ d === 'ALL' ? '全部部门对照' : d }}</button>
            </div>
            <div class="seg-group">
              <button v-for="t in ['单泵', '成套设备', '备品备件', 'ALL']" :key="t"
                class="seg-btn" :class="{ active: priceType === t }"
                @click="priceType = t; loadPrices()"
              >{{ t === 'ALL' ? '全部分类' : t }}</button>
            </div>
            <div class="search-box">
              <Search :size="14" class="s-ic" />
              <input v-model="priceKeyword" class="input s-inp" placeholder="搜索编码 / 名称 / 型号" @keyup.enter="loadPrices" />
            </div>
          </div>
          <div class="op-row">
            <button class="btn btn-sm" @click="loadPrices"><RefreshCw :size="13" /> 刷新</button>
            <button class="btn btn-primary" @click="openAddPrice"><Plus :size="14" /> 添加价格行</button>
          </div>
        </div>

        <table class="data-table">
          <thead>
            <tr>
              <th>所属部门</th>
              <th>产品分类</th>
              <th>产品编码 / 型号</th>
              <th>产品名称</th>
              <th>基准数量</th>
              <th>部门定价(元)</th>
              <th>技术规格说明</th>
              <th style="width: 120px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="p in priceRows" :key="p.id">
              <td><span class="badge" :class="p.deptCode === '销售处' ? 'badge-info' : p.deptCode === '成套处' ? 'badge-ok' : 'badge-warn'">{{ p.deptCode }}</span></td>
              <td>{{ p.productType }}</td>
              <td>
                <div class="mono bold">{{ p.productCode }}</div>
                <div class="mono sub">{{ p.productModel }}</div>
              </td>
              <td class="bold">{{ p.productName }}</td>
              <td class="mono">{{ p.baseQuantity }} {{ p.unit }}</td>
              <td class="mono price-val">{{ fmtMoney(p.unitPrice) }}</td>
              <td class="sub">{{ p.specDesc || '-' }}</td>
              <td>
                <div class="op-row">
                  <button class="btn btn-sm" @click="openEditPrice(p)"><Pencil :size="13" /></button>
                  <button class="btn btn-sm" @click="handleDeletePrice(p)"><Trash2 :size="13" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- TAB 2: 4.2.4 销售报价管理 -->
      <div v-show="activeTab === 'quote'" class="tab-body">
        <div class="toolbar">
          <div class="search-box">
            <Search :size="14" class="s-ic" />
            <input v-model="quoteKeyword" class="input s-inp" placeholder="搜索报价编号 / 客户 / 项目" @keyup.enter="loadQuotes" />
          </div>
          <button class="btn btn-primary" @click="openCreateQuote"><Plus :size="14" /> 菜单式新建报价单</button>
        </div>

        <table class="data-table">
          <thead>
            <tr>
              <th>报价编号 / 日期</th>
              <th>报价名称 / 关联机会</th>
              <th>报价客户 / 项目</th>
              <th>报价部门 / 税率</th>
              <th>明细 / 竞品数</th>
              <th>含税报价总额</th>
              <th style="width: 240px">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="q in quotes" :key="q.id">
              <td>
                <div class="mono bold">{{ q.quoteNo }}</div>
                <div class="mono sub">{{ q.quoteDate }}</div>
              </td>
              <td>
                <div class="bold">{{ q.quoteName }}</div>
                <div class="sub">{{ q.quoteType }} <span v-if="q.oppNo" class="mono">· {{ q.oppNo }}</span></div>
              </td>
              <td>
                <div>{{ q.customerName }}</div>
                <div class="sub">{{ q.projectName }}</div>
              </td>
              <td><span class="badge badge-info">{{ q.deptCode }}</span> <span class="mono sub">{{ q.taxRate }}%</span></td>
              <td class="mono">{{ q.items.length }} 项 / {{ q.competitors.length }} 竞品</td>
              <td class="mono price-val">{{ fmtMoney(q.totalAmount) }}</td>
              <td>
                <div class="op-row">
                  <button class="btn btn-sm btn-primary" @click="previewQuote = q"><Printer :size="13" /> 预览/导出PDF</button>
                  <button class="btn btn-sm" @click="downloadQuoteCsvApi(q.id, q.quoteNo)"><Download :size="13" /> CSV</button>
                  <button class="btn btn-sm" @click="handleDeleteQuote(q)"><Trash2 :size="13" /></button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- 价格本编辑弹窗 -->
    <div v-if="showPriceModal" class="modal-backdrop" @click.self="showPriceModal = false">
      <div class="modal-box" style="max-width: 580px">
        <div class="modal-head">
          <h3>{{ editingPriceId ? '修改价格本条目' : '新增价格本条目' }}</h3>
          <button class="btn btn-sm" @click="showPriceModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="grid-2">
            <div class="f-item">
              <label>所属部门 *</label>
              <select v-model="priceForm.deptCode" class="select">
                <option>销售处</option><option>成套处</option><option>外贸处</option>
              </select>
            </div>
            <div class="f-item">
              <label>产品分类 *</label>
              <select v-model="priceForm.productType" class="select">
                <option>单泵</option><option>成套设备</option><option>备品备件</option>
              </select>
            </div>
            <div class="f-item">
              <label>产品编码 *</label>
              <input v-model="priceForm.productCode" class="input mono" placeholder="如：SB-DG155" />
            </div>
            <div class="f-item">
              <label>产品型号 *</label>
              <input v-model="priceForm.productModel" class="input mono" placeholder="如：DG155-67x9" />
            </div>
            <div class="f-item">
              <label>产品名称 *</label>
              <input v-model="priceForm.productName" class="input" />
            </div>
            <div class="f-item">
              <label>部门基准单价(元) *</label>
              <input v-model.number="priceForm.unitPrice" type="number" step="0.01" class="input mono" />
            </div>
            <div class="f-item span-2">
              <label>规格说明</label>
              <input v-model="priceForm.specDesc" class="input" />
            </div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showPriceModal = false">取消</button>
          <button class="btn btn-primary" @click="handleSavePrice">保存价格本</button>
        </div>
      </div>
    </div>

    <!-- 菜单式新建报价单弹窗 (图4.2.4-2) -->
    <div v-if="showQuoteModal" class="modal-backdrop" @click.self="showQuoteModal = false">
      <div class="modal-box" style="max-width: 1020px">
        <div class="modal-head">
          <h3>菜单式销售报价单生成器（联动价格本、库存与竞争对手报价）</h3>
          <button class="btn btn-sm" @click="showQuoteModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="grid-4">
            <div class="f-item span-2">
              <label>关联销售机会</label>
              <select class="select" :value="quoteForm.oppId || ''" @change="onQuoteSelectOpp">
                <option value="">-- 选择在途销售机会自动带出客户与项目 --</option>
                <option v-for="o in opportunities" :key="o.id" :value="o.id">{{ o.oppNo }} · {{ o.oppName }}</option>
              </select>
            </div>
            <div class="f-item">
              <label>定价部门（决定价格本单价）*</label>
              <select v-model="quoteForm.deptCode" class="select" @change="onQuoteDeptChange">
                <option>销售处</option><option>成套处</option><option>外贸处</option>
              </select>
            </div>
            <div class="f-item">
              <label>增值税率(%)</label>
              <input v-model.number="quoteForm.taxRate" type="number" class="input mono" />
            </div>
            <div class="f-item">
              <label>报价客户 *</label>
              <input v-model="quoteForm.customerName" class="input" />
            </div>
            <div class="f-item">
              <label>项目名称 *</label>
              <input v-model="quoteForm.projectName" class="input" />
            </div>
            <div class="f-item">
              <label>报价名称 *</label>
              <input v-model="quoteForm.quoteName" class="input" />
            </div>
            <div class="f-item">
              <label>报价类型</label>
              <select v-model="quoteForm.quoteType" class="select">
                <option>初次报价</option><option>技术澄清报价</option><option>最终报价</option>
              </select>
            </div>
          </div>

          <!-- 左右联动菜单勾选器 -->
          <div class="menu-builder">
            <div class="catalog-box">
              <div class="box-title">[{{ quoteForm.deptCode }}] 可勾选产品菜单（含库存与呆滞标记）</div>
              <div class="cat-list">
                <div v-for="c in catalog" :key="c.productCode" class="cat-row" @click="addFromCatalog(c)">
                  <div>
                    <span class="badge" :class="c.stagnant ? 'badge-warn' : 'badge-neutral'">{{ c.stagnant ? '呆滞降库' : c.productType }}</span>
                    <strong style="margin-left: 6px">{{ c.productName }}</strong>
                    <div class="sub mono">{{ c.productModel }} · 库存 {{ c.inventoryQty }}</div>
                  </div>
                  <div class="cat-right">
                    <span class="mono price-val">{{ fmtMoney(c.unitPrice) }}</span>
                    <span class="add-tag">+ 勾选</span>
                  </div>
                </div>
              </div>
            </div>

            <div class="picked-box">
              <div class="box-title">已勾选报价明细（未税 {{ fmtMoney(quoteSubtotal) }} → 含税 <strong class="price-val">{{ fmtMoney(quoteTotalWithTax) }}</strong>）</div>
              <table class="data-table compact">
                <thead>
                  <tr><th>产品</th><th>呆滞</th><th style="width: 65px">数量</th><th style="width: 105px">单价</th><th>小计</th><th></th></tr>
                </thead>
                <tbody>
                  <tr v-if="!selectedQuoteItems.length"><td colspan="6" class="empty">点击左侧产品行即可加入报价单</td></tr>
                  <tr v-for="(it, idx) in selectedQuoteItems" :key="idx">
                    <td>{{ it.productName }}</td>
                    <td><span class="badge" :class="it.stagnant ? 'badge-warn' : 'badge-neutral'">{{ it.stagnant ? '是' : '否' }}</span></td>
                    <td><input v-model.number="it.quantity" type="number" min="1" class="input full mono" /></td>
                    <td><input v-model.number="it.unitPrice" type="number" class="input full mono" /></td>
                    <td class="mono">{{ fmtMoney(it.quantity * it.unitPrice) }}</td>
                    <td><button class="btn btn-sm" @click="selectedQuoteItems.splice(idx, 1)"><Trash2 :size="12" /></button></td>
                  </tr>
                </tbody>
              </table>

              <div class="comp-section">
                <div class="comp-head">
                  <strong>竞争对手报价记录</strong>
                  <button class="btn btn-sm" @click="competitors.push({ competitorName: '', competitorPrice: 0, remark: '' })">
                    <Plus :size="12" /> 添加竞品
                  </button>
                </div>
                <div v-for="(cp, idx) in competitors" :key="idx" class="comp-row">
                  <input v-model="cp.competitorName" class="input" placeholder="竞争对手名称" />
                  <input v-model.number="cp.competitorPrice" type="number" class="input mono" placeholder="对手报价(元)" />
                  <input v-model="cp.remark" class="input" placeholder="交期/优势备注" />
                  <button class="btn btn-sm" @click="competitors.splice(idx, 1)"><Trash2 :size="12" /></button>
                </div>
              </div>
            </div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showQuoteModal = false">取消</button>
          <button class="btn btn-primary" @click="handleSaveQuote">保存并生成正式报价单</button>
        </div>
      </div>
    </div>

    <!-- 正式报价单打印/导出PDF预览模态框 -->
    <div v-if="previewQuote" class="modal-backdrop" @click.self="previewQuote = null">
      <div class="modal-box" style="max-width: 780px">
        <div class="modal-head">
          <h3><Eye :size="15" style="vertical-align: -2px" /> 正式销售报价单预览（可打印另存为PDF）</h3>
          <button class="btn btn-sm" @click="previewQuote = null"><X :size="15" /></button>
        </div>
        <div class="modal-body sheet-wrap">
          <div class="quote-sheet">
            <div class="qs-title">重庆水泵厂有限责任公司 · 正式销售报价单</div>
            <div class="qs-meta mono">
              <span>报价编号：{{ previewQuote.quoteNo }}</span>
              <span>报价日期：{{ previewQuote.quoteDate }}</span>
              <span>部门：{{ previewQuote.deptCode }}</span>
            </div>
            <div class="qs-info">
              <div><strong>致报价客户：</strong>{{ previewQuote.customerName }}</div>
              <div><strong>项目名称：</strong>{{ previewQuote.projectName }}</div>
            </div>
            <table class="data-table compact">
              <thead>
                <tr><th>序号</th><th>产品型号 / 名称</th><th>数量</th><th>单价(元)</th><th>总价(元)</th><th>备注</th></tr>
              </thead>
              <tbody>
                <tr v-for="(it, i) in previewQuote.items" :key="i">
                  <td class="mono">{{ i + 1 }}</td>
                  <td><span class="mono">{{ it.productModel }}</span> {{ it.productName }}</td>
                  <td class="mono">{{ it.quantity }}</td>
                  <td class="mono">{{ fmtMoney(it.unitPrice) }}</td>
                  <td class="mono">{{ fmtMoney(it.lineTotal) }}</td>
                  <td>{{ it.stagnant ? '呆滞降库优先交货' : '标准排产' }}</td>
                </tr>
              </tbody>
            </table>
            <div class="qs-total mono">
              <span>未税小计：{{ fmtMoney(previewQuote.subtotalAmount) }}</span>
              <span>税率：{{ previewQuote.taxRate }}%</span>
              <strong class="price-val">含税报价总额：{{ fmtMoney(previewQuote.totalAmount) }}</strong>
            </div>
            <div v-if="previewQuote.competitors.length" class="qs-comp">
              <strong>内部竞品报价参考：</strong>
              <span v-for="cp in previewQuote.competitors" :key="cp.id" class="badge badge-neutral" style="margin-left: 6px">
                {{ cp.competitorName }}：{{ fmtMoney(cp.competitorPrice) }}
              </span>
            </div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="downloadQuoteCsvApi(previewQuote.id, previewQuote.quoteNo)"><Download :size="14" /> 导出CSV</button>
          <button class="btn btn-primary" @click="printSheet"><Printer :size="14" /> 打印 / 另存为PDF</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.pq-page { display: flex; flex-direction: column; gap: 16px; }
.main-box { overflow: hidden; }
.tabs-bar { display: flex; gap: 4px; padding: 10px 18px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); }
.tab-btn { padding: 10px 16px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-body { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 14px; }
.filters { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.seg-group { display: inline-flex; border: 1px solid var(--border-strong); border-radius: 5px; overflow: hidden; }
.seg-btn { padding: 6px 11px; border: none; background: #fff; font-size: 12px; font-weight: 600; color: var(--ink-secondary); cursor: pointer; }
.seg-btn.active { background: var(--accent-hydraulic); color: #fff; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 220px; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.price-val { font-weight: 700; color: var(--accent-hydraulic); }
.op-row { display: flex; gap: 6px; align-items: center; }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px; }
.grid-4 { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; margin-bottom: 14px; }
.span-2 { grid-column: span 2; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
.menu-builder { display: grid; grid-template-columns: 0.95fr 1.25fr; gap: 14px; }
.catalog-box, .picked-box { border: 1px solid var(--border-hairline); border-radius: 6px; padding: 12px; background: var(--surface-subtle); }
.box-title { font-size: 12px; font-weight: 700; margin-bottom: 8px; }
.cat-list { max-height: 300px; overflow-y: auto; display: flex; flex-direction: column; gap: 6px; }
.cat-row { display: flex; justify-content: space-between; align-items: center; padding: 8px 10px; background: #fff; border: 1px solid var(--border-hairline); border-radius: 5px; cursor: pointer; font-size: 12px; }
.cat-row:hover { border-color: var(--accent-hydraulic); background: #f4f9ff; }
.cat-right { display: flex; flex-direction: column; align-items: flex-end; gap: 2px; }
.add-tag { font-size: 11px; color: var(--accent-hydraulic); font-weight: 600; }
.compact td, .compact th { padding: 6px 7px; font-size: 12px; }
.full { width: 100%; }
.empty { text-align: center; padding: 18px; color: var(--ink-muted); }
.comp-section { margin-top: 12px; padding-top: 10px; border-top: 1px solid var(--border-hairline); }
.comp-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; font-size: 12px; }
.comp-row { display: grid; grid-template-columns: 1.1fr 0.9fr 1.1fr auto; gap: 6px; margin-bottom: 6px; }
.sheet-wrap { background: #edf1f5; }
.quote-sheet { background: #fff; border: 1px solid #cfd8e3; padding: 24px; border-radius: 4px; }
.qs-title { text-align: center; font-size: 18px; font-weight: 800; margin-bottom: 10px; color: var(--ink-primary); }
.qs-meta { display: flex; justify-content: space-between; font-size: 12px; color: var(--ink-secondary); padding-bottom: 10px; border-bottom: 2px solid var(--ink-primary); margin-bottom: 12px; }
.qs-info { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; font-size: 13px; margin-bottom: 14px; }
.qs-total { margin-top: 14px; padding-top: 10px; border-top: 1px solid var(--border-hairline); display: flex; justify-content: flex-end; gap: 20px; font-size: 13px; }
.qs-comp { margin-top: 12px; padding: 8px 10px; background: var(--surface-subtle); border-radius: 4px; font-size: 12px; }
</style>
