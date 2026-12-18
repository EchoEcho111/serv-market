<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import {
  createCompanyInfoApi,
  deleteCompanyInfoApi,
  member1DownloadUrl,
  parseAttachments,
  searchCompanyInfoApi,
  updateCompanyInfoApi,
  uploadMember1FileApi,
  viewCompanyInfoApi,
  type AttachmentItem,
  type CompanyInfoRow
} from '@/api/member1'
import { Download, Eye, FileText, Pencil, Plus, Search, Trash2, Upload, X } from 'lucide-vue-next'

const filter = reactive({ infoType: 'ALL', keyword: '', status: 'ALL' })
const records = ref<CompanyInfoRow[]>([])
const canPublish = ref(false)
const toast = ref<{ text: string; type: 'ok' | 'err' } | null>(null)

const reading = ref<CompanyInfoRow | null>(null)
const showModal = ref(false)
const editingId = ref<number | null>(null)
const attachments = ref<AttachmentItem[]>([])
const form = reactive({
  title: '',
  infoType: '公司政策',
  content: '',
  status: 'PUBLISHED'
})

function notify(text: string, type: 'ok' | 'err' = 'ok') {
  toast.value = { text, type }
  setTimeout(() => {
    if (toast.value?.text === text) toast.value = null
  }, 3600)
}

async function loadList() {
  const res = await searchCompanyInfoApi({
    infoType: filter.infoType,
    keyword: filter.keyword || undefined,
    status: filter.status
  })
  records.value = res.records
  canPublish.value = res.canPublish
}

async function openRead(item: CompanyInfoRow) {
  reading.value = await viewCompanyInfoApi(item.id)
  await loadList()
}

function openCreate() {
  editingId.value = null
  attachments.value = []
  Object.assign(form, { title: '', infoType: '公司政策', content: '', status: 'PUBLISHED' })
  showModal.value = true
}

function openEdit(item: CompanyInfoRow) {
  editingId.value = item.id
  attachments.value = parseAttachments(item.attachmentsJson)
  Object.assign(form, { title: item.title, infoType: item.infoType, content: item.content, status: item.status })
  showModal.value = true
}

async function onUpload(e: Event) {
  const f = (e.target as HTMLInputElement).files?.[0]
  if (!f) return
  try {
    const r = await uploadMember1FileApi(f)
    attachments.value.push({ originalName: r.originalName, storedName: r.storedName })
    notify(`资料附件 ${r.originalName} 已挂接`)
  } catch (err: unknown) {
    notify(err instanceof Error ? err.message : '上传失败', 'err')
  }
}

async function saveInfo() {
  try {
    const payload = { ...form, attachmentsJson: JSON.stringify(attachments.value) }
    if (editingId.value) await updateCompanyInfoApi(editingId.value, payload)
    else await createCompanyInfoApi(payload)
    showModal.value = false
    notify(form.status === 'PUBLISHED' ? '公司信息已发布上线' : '公司信息已保存草稿')
    await loadList()
  } catch (err: unknown) {
    notify(err instanceof Error ? err.message : '保存失败', 'err')
  }
}

async function removeInfo(item: CompanyInfoRow) {
  if (!confirm(`确认删除【${item.title}】吗？`)) return
  try {
    await deleteCompanyInfoApi(item.id)
    notify('公司信息已删除')
    await loadList()
  } catch (err: unknown) {
    notify(err instanceof Error ? err.message : '删除失败', 'err')
  }
}

onMounted(loadList)
</script>

<template>
  <div class="info-page">
    <div v-if="toast" class="toast-bar" :class="toast.type === 'ok' ? 'toast-ok' : 'toast-err'">{{ toast.text }}</div>

    <section class="panel box">
      <div class="toolbar">
        <div class="filters">
          <button class="btn btn-sm" :class="{ 'btn-primary': filter.infoType === 'ALL' }" @click="filter.infoType = 'ALL'; loadList()">全部资料</button>
          <button class="btn btn-sm" :class="{ 'btn-primary': filter.infoType === '公司政策' }" @click="filter.infoType = '公司政策'; loadList()">公司政策</button>
          <button class="btn btn-sm" :class="{ 'btn-primary': filter.infoType === '新产品资料' }" @click="filter.infoType = '新产品资料'; loadList()">新产品资料</button>
          <button class="btn btn-sm" :class="{ 'btn-primary': filter.infoType === '培训资料' }" @click="filter.infoType = '培训资料'; loadList()">培训资料</button>
          <div class="search-box">
            <Search :size="14" class="s-ic" />
            <input v-model="filter.keyword" class="input s-inp" placeholder="按标题 / 正文 / 发布人检索" @keyup.enter="loadList" />
          </div>
          <button class="btn btn-sm" @click="loadList">查询</button>
        </div>
        <button v-if="canPublish" class="btn btn-primary" @click="openCreate">
          <Plus :size="14" /> 发布公司信息
        </button>
      </div>

      <div class="card-grid">
        <article v-for="item in records" :key="item.id" class="info-card">
          <div class="ic-top">
            <div class="op-row">
              <span class="badge" :class="item.infoType === '公司政策' ? 'badge-warn' : item.infoType === '新产品资料' ? 'badge-ok' : 'badge-info'">
                {{ item.infoType }}
              </span>
              <span class="badge" :class="item.status === 'PUBLISHED' ? 'badge-neutral' : 'badge-danger'">
                {{ item.status === 'PUBLISHED' ? '已发布' : '草稿' }}
              </span>
            </div>
            <span class="mono sub">阅读 {{ item.viewCount }} 次</span>
          </div>

          <h3 class="ic-title" @click="openRead(item)">{{ item.title }}</h3>
          <p class="ic-snippet">{{ item.content }}</p>

          <div v-if="parseAttachments(item.attachmentsJson).length" class="att-row">
            <template v-for="(att, idx) in parseAttachments(item.attachmentsJson)" :key="idx">
              <a v-if="att.storedName" :href="member1DownloadUrl(att.storedName)" class="att-chip"><Download :size="11" /> {{ att.originalName }}</a>
              <span v-else class="att-chip"><FileText :size="11" /> {{ att.originalName }}</span>
            </template>
          </div>

          <div class="ic-foot">
            <span class="sub">发布人：<strong>{{ item.publisherName }}</strong> · {{ item.publishTime ? item.publishTime.replace('T', ' ').slice(0, 16) : '待发布' }}</span>
            <div class="op-row">
              <button class="btn btn-sm" @click="openRead(item)"><Eye :size="12" /> 查阅全文</button>
              <button v-if="canPublish" class="btn btn-sm" @click="openEdit(item)"><Pencil :size="12" /></button>
              <button v-if="canPublish" class="btn btn-sm" @click="removeInfo(item)"><Trash2 :size="12" /></button>
            </div>
          </div>
        </article>
      </div>
    </section>

    <!-- 全文阅读弹窗 -->
    <div v-if="reading" class="modal-backdrop" @click.self="reading = null">
      <div class="modal-box" style="max-width: 720px">
        <div class="modal-head">
          <div>
            <span class="badge badge-info">{{ reading.infoType }}</span>
            <h3 style="margin: 6px 0 0">{{ reading.title }}</h3>
          </div>
          <button class="btn btn-sm" @click="reading = null"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="sub" style="margin-bottom: 12px">发布人：{{ reading.publisherName }} · 发布时间：{{ reading.publishTime?.replace('T', ' ').slice(0, 16) || '草稿' }} · 累计阅读 {{ reading.viewCount }} 次</div>
          <div class="read-body">{{ reading.content }}</div>
          <div v-if="parseAttachments(reading.attachmentsJson).length" style="margin-top: 14px">
            <div class="sub" style="margin-bottom: 6px">随文资料附件（一键下载）：</div>
            <div class="att-row">
              <template v-for="(att, i) in parseAttachments(reading.attachmentsJson)" :key="i">
                <a v-if="att.storedName" :href="member1DownloadUrl(att.storedName)" class="btn btn-sm"><Download :size="12" /> {{ att.originalName }}</a>
                <span v-else class="badge badge-neutral"><FileText :size="11" /> {{ att.originalName }}</span>
              </template>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 发布/编辑弹窗 -->
    <div v-if="showModal" class="modal-backdrop" @click.self="showModal = false">
      <div class="modal-box" style="max-width: 660px">
        <div class="modal-head">
          <h3>{{ editingId ? '编辑公司信息' : '发布公司政策 / 新品 / 培训资料' }}</h3>
          <button class="btn btn-sm" @click="showModal = false"><X :size="15" /></button>
        </div>
        <div class="modal-body">
          <div class="f-item"><label>信息标题 *</label><input v-model="form.title" class="input" placeholder="如：2026年四季度销售政策或新品发布通告" /></div>
          <div class="grid-2" style="margin-top: 10px">
            <div class="f-item"><label>资料类型 *</label><select v-model="form.infoType" class="select"><option>公司政策</option><option>新产品资料</option><option>培训资料</option></select></div>
            <div class="f-item"><label>发布状态</label><select v-model="form.status" class="select"><option value="PUBLISHED">立即发布</option><option value="DRAFT">暂存草稿</option></select></div>
          </div>
          <div class="f-item" style="margin-top: 10px"><label>正文内容 *</label><textarea v-model="form.content" rows="6" class="textarea"></textarea></div>
          <div class="f-item" style="margin-top: 10px">
            <label>挂接多份资料附件</label>
            <div class="op-row">
              <label class="btn btn-sm"><Upload :size="12" /> 上传资料附件<input type="file" hidden @change="onUpload" /></label>
              <span v-for="(a, i) in attachments" :key="i" class="badge badge-info">{{ a.originalName }}</span>
            </div>
          </div>
        </div>
        <div class="modal-foot">
          <button class="btn" @click="showModal = false">取消</button>
          <button class="btn btn-primary" @click="saveInfo">保存并提交</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.info-page { display: flex; flex-direction: column; gap: 16px; }
.box { padding: 18px 20px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 10px; flex-wrap: wrap; margin-bottom: 16px; }
.filters { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.search-box { position: relative; }
.s-ic { position: absolute; left: 10px; top: 9px; color: var(--ink-muted); }
.s-inp { padding-left: 30px; width: 220px; }
.card-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px; }
.info-card { padding: 16px; border: 1px solid var(--border-hairline); border-radius: 8px; background: #fff; display: flex; flex-direction: column; gap: 10px; }
.ic-top { display: flex; justify-content: space-between; align-items: center; }
.ic-title { margin: 0; font-size: 15px; font-weight: 700; color: var(--ink-primary); cursor: pointer; }
.ic-title:hover { color: var(--accent-hydraulic); }
.ic-snippet { margin: 0; font-size: 13px; color: var(--ink-secondary); line-height: 1.6; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.att-row { display: flex; flex-wrap: wrap; gap: 6px; }
.att-chip { display: inline-flex; align-items: center; gap: 4px; font-size: 11px; padding: 3px 8px; border-radius: 4px; background: var(--surface-subtle); border: 1px solid var(--border-hairline); color: var(--accent-hydraulic); text-decoration: none; }
.ic-foot { margin-top: auto; padding-top: 10px; border-top: 1px solid var(--border-hairline); display: flex; justify-content: space-between; align-items: center; gap: 8px; flex-wrap: wrap; }
.read-body { white-space: pre-wrap; line-height: 1.75; font-size: 14px; padding: 14px; background: var(--surface-subtle); border-radius: 6px; border: 1px solid var(--border-hairline); }
.op-row { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.sub { font-size: 11px; color: var(--ink-muted); }
.grid-2 { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.f-item { display: flex; flex-direction: column; gap: 4px; }
.f-item label { font-size: 12px; font-weight: 600; color: var(--ink-secondary); }
@media (max-width: 1040px) { .card-grid { grid-template-columns: 1fr; } }
</style>
