<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  reduceStagnantApi,
  releaseStagnantApi,
  searchStagnantApi,
  searchStockApi,
  updateStagnantPriceApi,
  type InvStockRow,
  type StagnantItemRow
} from '@/api/member2'
import { Boxes, CheckCircle2, DollarSign, Filter, Lock, RotateCcw, Search, Unlock, X } from 'lucide-vue-next'

const activeTab = ref<'stagnant' | 'stock'>('stagnant')
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)
function showToast(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3400)
}

// 4.2.5 七项技术参数检索条件
const stagFilter = reactive({
  keyword: '',
  minCaliber: '',
  maxCaliber: '',
  minPower: '',
  minFlow: '',
  minHead: '',
  filterMaterial: '',
  minInletPressure: '',
  minOutletPressure: '',
  includeLockedMine: true
})

const stagnantRows = ref<StagnantItemRow[]>([])
const stagStats = reactive({ availableCount: 0, lockedCount: 0, usedCount: 0, totalStagnantValue: 0, canEditPrice: false })

// 领导调价弹窗
const priceTarget = ref<StagnantItemRow | null>(null)
const newPrice = ref(0)

// 4.2.3 常规库存
const stockRows = ref<InvStockRow[]>([])
const stockFilter = reactive({ keyword: '', category: 'ALL' })

function fmtMoney(v?: number) {
  return '¥' + Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

function discountRate(orig?: number, stag?: number) {
  if (!orig || !stag || orig <= 0) return ''
  const pct = Math.round(((orig - stag) / orig) * 100)
  return pct > 0 ? `直降 ${pct}%` : ''
}

async function loadStagnant() {
  const numOrUndef = (v: string) => (v !== '' && !Number.isNaN(Number(v)) ? Number(v) : undefined)
  const res = await searchStagnantApi({
    keyword: stagFilter.keyword || undefined,
    minCaliber: numOrUndef(stagFilter.minCaliber),
    maxCaliber: numOrUndef(stagFilter.maxCaliber),
    minPower: numOrUndef(stagFilter.minPower),
    minFlow: numOrUndef(stagFilter.minFlow),
    minHead: numOrUndef(stagFilter.minHead),
    filterMaterial: stagFilter.filterMaterial || undefined,
    minInletPressure: numOrUndef(stagFilter.minInletPressure),
    minOutletPressure: numOrUndef(stagFilter.minOutletPressure),
    includeLockedMine: stagFilter.includeLockedMine
  })
  stagnantRows.value = res.records
  Object.assign(stagStats, res.stats)
}

function resetParams() {
  Object.assign(stagFilter, {
    keyword: '',
    minCaliber: '',
    maxCaliber: '',
    minPower: '',
    minFlow: '',
    minHead: '',
    filterMaterial: '',
    minInletPressure: '',
    minOutletPressure: '',
    includeLockedMine: true
  })
  loadStagnant()
}

async function handleReduce(item: StagnantItemRow) {
  if (!confirm(`确认对【${item.name}（${item.drawingNo}）】执行降库锁定？锁定后其他销售员将不可见，并自动同步至合同细目可选库。`)) return
  try {
    await reduceStagnantApi(item.id)
    showToast(`降库锁定成功！${item.drawingNo} 已同步至合同细目可选库`)
    await loadStagnant()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '降库锁定失败', 'err')
  }
}

async function handleRelease(item: StagnantItemRow) {
  try {
    await releaseStagnantApi(item.id)
    showToast(`已释放 ${item.drawingNo} 的降库锁定`)
    await loadStagnant()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '释放失败', 'err')
  }
}

function openPriceModal(item: StagnantItemRow) {
  priceTarget.value = item
  newPrice.value = Number(item.stagnantPrice)
}

async function handleSavePrice() {
  if (!priceTarget.value) return
  try {
    await updateStagnantPriceApi(priceTarget.value.id, Number(newPrice.value))
    showToast(`呆滞产品 ${priceTarget.value.drawingNo} 指导价已调整为 ${fmtMoney(newPrice.value)}`)
    priceTarget.value = null
    await loadStagnant()
  } catch (e: unknown) {
    showToast(e instanceof Error ? e.message : '调价失败', 'err')
  }
}

async function loadStock() {
  stockRows.value = await searchStockApi({
    keyword: stockFilter.keyword || undefined,
    category: stockFilter.category
  })
}

onMounted(async () => {
  await Promise.all([loadStagnant(), loadStock()])
})
</script>

<template>
  <div class="inv-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <!-- 降库kpi总览带 -->
    <section class="kpi-4">
      <div class="panel kpi"><span class="k-lbl">可推荐呆滞替代品</span><strong class="k-val mono ok-c">{{ stagStats.availableCount }} 项</strong></div>
      <div class="panel kpi"><span class="k-lbl">已降库锁定（待签合同）</span><strong class="k-val mono warn-c">{{ stagStats.lockedCount }} 项</strong></div>
      <div class="panel kpi"><span class="k-lbl">已签约消化降库</span><strong class="k-val mono blue-c">{{ stagStats.usedCount }} 项</strong></div>
      <div class="panel kpi"><span class="k-lbl">在库待消化呆滞货值</span><strong class="k-val mono">{{ (stagStats.totalStagnantValue / 10000).toFixed(2) }} 万元</strong></div>
    </section>

    <section class="panel main-box">
      <div class="tabs-bar">
        <button class="tab-btn" :class="{ active: activeTab === 'stagnant' }" @click="activeTab = 'stagnant'">
          <Filter :size="14" /> 销售降库管理（7项技术参数精准匹配与并发防重锁定）
        </button>
        <button class="tab-btn" :class="{ active: activeTab === 'stock' }" @click="activeTab = 'stock'">
          <Boxes :size="14" /> 成品与零件库存及预计交货期查询（{{ stockRows.length }}）
        </button>
      </div>

      <!-- TAB 1: 4.2.5 7参数呆滞降库 -->
      <div v-show="activeTab === 'stagnant'" class="tab-body">
        <div class="param-panel">
          <div class="param-head">
            <strong>泵类工况7项技术参数检索器（口径 / 电机功率 / 流量 / 扬程 / 过滤材质 / 入口压力 / 出口压力）</strong>
            <div class="op-row">
              <label class="chk-lbl"><input v-model="stagFilter.includeLockedMine" type="checkbox" @change="loadStagnant" /> 显示我/领导可见的已锁定项</label>
              <button class="btn btn-sm" @click="resetParams"><RotateCcw :size="12" /> 重置</button>
              <button class="btn btn-sm btn-primary" @click="loadStagnant"><Search :size="12" /> 参数匹配</button>
            </div>
          </div>

          <div class="param-grid">
            <div class="f-item"><label>图号/型号/名称</label><input v-model="stagFilter.keyword" class="input" placeholder="如 DG150 / 316L" /></div>
            <div class="f-item"><label>①最小口径(mm)</label><input v-model="stagFilter.minCaliber" type="number" class="input mono" placeholder=">= mm" /></div>
            <div class="f-item"><label>②最小功率(kW)</label><input v-model="stagFilter.minPower" type="number" class="input mono" placeholder=">= kW" /></div>
            <div class="f-item"><label>③最小流量(m³/h)</label><input v-model="stagFilter.minFlow" type="number" class="input mono" placeholder=">= m³/h" /></div>
            <div class="f-item"><label>④最小扬程(m)</label><input v-model="stagFilter.minHead" type="number" class="input mono" placeholder=">= m" /></div>
            <div class="f-item"><label>⑤过滤材质</label><input v-model="stagFilter.filterMaterial" class="input" placeholder="如 316L / 双相钢" /></div>
            <div class="f-item"><label>⑥入口压力≥(MPa)</label><input v-model="stagFilter.minInletPressure" type="number" step="0.1" class="input mono" /></div>
            <div class="f-item"><label>⑦出口压力≥(MPa)</label><input v-model="stagFilter.minOutletPressure" type="number" step="0.1" class="input mono" /></div>
          </div>
        </div>

        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr>
                <th>图号 / 名称型号</th>
                <th>材质 / 库龄</th>
                <th>七项核心技术参数</th>
                <th>原价 / 呆滞指导价</th>
                <th style="min-width: 155px">降库状态</th>
                <th style="width: 195px">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!stagnantRows.length"><td colspan="6" class="empty">当前工况参数下未匹配到可用呆滞替代产品</td></tr>
              <tr v-for="s in stagnantRows" :key="s.id">
                <td>
                  <div class="mono bold blue-c">{{ s.drawingNo }}</div>
                  <div class="bold">{{ s.name }}</div>
                  <div class="mono sub">{{ s.model }} · {{ s.productCategory }} · 数量 {{ s.qty }}</div>
                </td>
                <td>
                  <div>{{ s.material }}</div>
                  <div class="sub mono">库龄 {{ s.stockAgeDays }} 天</div>
                </td>
                <td>
                  <div class="param-tags mono">
                    <span>口径 {{ s.caliber }}mm</span>
                    <span>功率 {{ s.motorPower }}kW</span>
                    <span>流量 {{ s.flowRate }}m³/h</span>
                    <span>扬程 {{ s.headLift }}m</span>
                    <span>入口 {{ s.inletPressure }}MPa</span>
                    <span>出口 {{ s.outletPressure }}MPa</span>
                    <span>滤材 {{ s.filterMaterial }}</span>
                  </div>
                </td>
                <td>
                  <div class="mono sub strike" v-if="s.originalPrice">{{ fmtMoney(s.originalPrice) }}</div>
                  <div class="mono bold ok-c">{{ fmtMoney(s.stagnantPrice) }}</div>
                  <span v-if="discountRate(s.originalPrice, s.stagnantPrice)" class="badge badge-warn">
                    {{ discountRate(s.originalPrice, s.stagnantPrice) }}
                  </span>
                </td>
                <td class="nowrap">
                  <span class="badge" :class="s.status === 'AVAILABLE' ? 'badge-ok' : s.status === 'LOCKED' ? 'badge-warn' : 'badge-info'">
                    <Lock v-if="s.status !== 'AVAILABLE'" :size="11" />
                    {{ s.status === 'AVAILABLE' ? '可推荐降库' : s.status === 'LOCKED' ? '已降库锁定' : '已签合同消耗' }}
                  </span>
                  <div v-if="s.status === 'LOCKED'" class="sub mono">锁定人：{{ s.lockedBy }}</div>
                  <div v-if="s.status === 'LOCKED'" class="sub">已同步合同选品</div>
                  <div v-if="s.contractNo" class="sub mono">合同：{{ s.contractNo }}</div>
                </td>
                <td>
                  <div class="op-row">
                    <button v-if="s.status === 'AVAILABLE'" class="btn btn-sm btn-primary" @click="handleReduce(s)">
                      <CheckCircle2 :size="13" /> 执行降库
                    </button>
                    <button v-if="s.status === 'LOCKED'" class="btn btn-sm" @click="handleRelease(s)">
                      <Unlock :size="13" /> 释放锁定
                    </button>
                    <button v-if="stagStats.canEditPrice && s.status !== 'USED'" class="btn btn-sm" title="领导维护呆滞价" @click="openPriceModal(s)">
                      <DollarSign :size="13" /> 调价
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- TAB 2: 4.2.3 成品与零件库存查询 -->
      <div v-show="activeTab === 'stock'" class="tab-body">
        <div class="toolbar">
          <div class="filters">
            <div class="search-box">
              <Search :size="14" class="s-ic" />
              <input v-model="stockFilter.keyword" class="input s-inp" placeholder="搜索物料编码 / 图号 / 名称 / 型号" @keyup.enter="loadStock" />
            </div>
            <select v-model="stockFilter.category" class="select" @change="loadStock">
              <option value="ALL">全部类别</option>
              <option value="成品">成品泵组</option>
              <option value="零件">核心零部件</option>
            </select>
            <button class="btn" @click="loadStock">查询库存</button>
          </div>
        </div>

        <div class="table-wrap">
          <table class="data-table">
          <thead>
            <tr>
              <th>物料编码 / 图号</th>
              <th>产品或零件名称</th>
              <th>型号规格</th>
              <th>类别 / 库房</th>
              <th>在库总数</th>
              <th>预占 / 可用数</th>
              <th>预计交货期</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="st in stockRows" :key="st.id">
              <td>
                <div class="mono bold">{{ st.itemCode }}</div>
                <div class="mono sub">{{ st.drawingNo }}</div>
              </td>
              <td class="bold">{{ st.itemName }}</td>
              <td class="mono">{{ st.model }}</td>
              <td><span class="badge" :class="st.itemCategory === '成品' ? 'badge-info' : 'badge-neutral'">{{ st.itemCategory }}</span> <span class="sub">{{ st.warehouse }}</span></td>
              <td class="mono">{{ st.stockQty }} {{ st.unit }}</td>
              <td class="mono">
                <span>预占 {{ st.reservedQty }}</span> /
                <strong class="ok-c">可用 {{ Math.max(0, st.stockQty - st.reservedQty) }}</strong>
              </td>
              <td class="mono">{{ st.expectedDeliveryDate || '现货直发' }}</td>
            </tr>
          </tbody>
          </table>
        </div>
      </div>
    </section>

    <!-- 领导调整呆滞设备价格弹窗 -->
    <div v-if="priceTarget" class="modal-backdrop" @click.self="priceTarget = null">
      <div class="modal-box" style="max-width: 440px">
        <div class="modal-head">
          <h3>领导维护呆滞设备指导价</h3>
          <button class="btn btn-sm" @click="priceTarget = null"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="sub" style="margin-bottom: 12px">{{ priceTarget.name }}（{{ priceTarget.drawingNo }}）· 原价 {{ fmtMoney(priceTarget.originalPrice) }}</div>
          <div class="f-item">
            <label>最新呆滞降库指导价(元) *</label>
            <input v-model.number="newPrice" type="number" step="0.01" class="input mono" />
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="priceTarget = null">取消</button>
          <button class="btn btn-primary" @click="handleSavePrice">保存最新指导价</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.inv-page { display: flex; flex-direction: column; gap: 16px; }
.kpi-4 { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; }
.kpi { padding: 14px 16px; display: flex; flex-direction: column; gap: 4px; }
.k-lbl { font-size: 12px; color: var(--ink-muted); }
.k-val { font-size: 20px; font-weight: 800; }
.ok-c { color: var(--signal-emerald); }
.warn-c { color: var(--signal-amber); }
.blue-c { color: var(--accent-hydraulic); }
.main-box { overflow: hidden; }
.tabs-bar { display: flex; gap: 4px; padding: 10px 18px 0; background: var(--surface-subtle); border-bottom: 1px solid var(--border-hairline); }
.tab-btn { display: inline-flex; align-items: center; gap: 6px; padding: 10px 16px; border: 1px solid transparent; border-bottom: none; border-radius: 6px 6px 0 0; background: transparent; color: var(--ink-secondary); font-size: 13px; font-weight: 600; cursor: pointer; }
.tab-btn.active { background: #fff; color: var(--accent-hydraulic); border-color: var(--border-hairline); margin-bottom: -1px; }
.tab-body { padding: 18px 20px; }
.param-panel { padding: 14px 16px; background: var(--surface-subtle); border: 1px solid var(--border-hairline); border-radius: 6px; margin-bottom: 14px; }
.param-head { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 10px; font-size: 13px; }
.param-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; }
.f-item { display: flex; flex-direction: column; gap: 3px; }
.f-item label { font-size: 11px; font-weight: 600; color: var(--ink-secondary); }
.chk-lbl { display: inline-flex; align-items: center; gap: 5px; font-size: 12px; color: var(--ink-secondary); cursor: pointer; }
.param-tags { display: flex; flex-wrap: wrap; gap: 4px; max-width: 340px; }
.param-tags span { font-size: 11px; padding: 2px 6px; background: var(--surface-subtle); border: 1px solid var(--border-hairline); border-radius: 4px; }
.strike { text-decoration: line-through; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 14px; }
.filters { display: flex; gap: 8px; flex-wrap: wrap; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 10px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 250px; }
.table-wrap { overflow-x: auto; }
.bold { font-weight: 700; }
.sub { font-size: 11px; color: var(--ink-muted); }
.op-row { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.nowrap { white-space: nowrap; }
.empty { text-align: center; padding: 28px; color: var(--ink-muted); }
@media (max-width: 1120px) {
  .kpi-4, .param-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
