<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { fetchSystemOverview, type DomainCard } from '@/api/servMarket'
import { AlertTriangle, ArrowRight, Layers } from 'lucide-vue-next'

const router = useRouter()
const systemName = ref('重庆水泵厂营销及服务一体化管理系统')
const overdueArCount = ref(0)
const domains = ref<DomainCard[]>([])
const loading = ref(true)

onMounted(async () => {
  try {
    const res = await fetchSystemOverview()
    systemName.value = res.systemName
    overdueArCount.value = res.overdueArCount
    domains.value = res.domains
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="workbench">
    <section class="banner panel">
      <div>
        <div class="banner-eyebrow mono">END-TO-END LIFECYCLE BUS · 4-MEMBER COLLABORATION TRUNK</div>
        <h2 class="banner-title">{{ systemName }}</h2>
        <p class="banner-sub">
          全组共用的Spring Boot 3.5+Spring Data JPA与Vue 3工程主干已就绪。各成员在独立包路径下并行开发，统一通过契约接口联调。
        </p>
      </div>
      <div v-if="overdueArCount > 0" class="alert-strip" @click="router.push('/member3/receivables')">
        <AlertTriangle :size="16" />
        <span>当前存在 <strong class="mono">{{ overdueArCount }}</strong> 笔逾期应收账款待催收</span>
        <ArrowRight :size="14" />
      </div>
    </section>

    <section class="pipeline">
      <div
        v-for="(item, idx) in domains"
        :key="item.member"
        class="domain-card panel"
        :class="{ highlight: item.member === '成员3' }"
        @click="router.push(item.route)"
      >
        <div class="card-top">
          <span class="mono step-tag">STAGE 0{{ idx + 1 }} · {{ item.member }}</span>
          <span class="badge" :class="item.member === '成员3' ? 'badge-ok' : 'badge-info'">{{ item.status }}</span>
        </div>
        <div class="domain-code mono">{{ item.code }}</div>
        <h3 class="domain-title">{{ item.title }}</h3>
        <div class="metric-row">
          <span class="metric-label">{{ item.metricLabel }}</span>
          <span class="metric-val mono">{{ item.metricValue }}</span>
        </div>
        <div class="card-action">
          <span>进入模块视图</span>
          <ArrowRight :size="14" />
        </div>
      </div>
    </section>

    <section class="panel guide-panel">
      <div class="guide-head">
        <Layers :size="16" />
        <h3>主干架构与并行接入说明</h3>
      </div>
      <div class="guide-grid">
        <div class="guide-item">
          <div class="g-title">后端分域（Spring Boot + JPA）</div>
          <div class="g-body mono">com.cqpb.servmarket.member{1..4}</div>
          <p class="g-note">统一继承BaseAuditableEntity，使用Spring Data JPA Repository，默认H2 MySQL兼容模式零配置启动。</p>
        </div>
        <div class="guide-item">
          <div class="g-title">前端分域（Vue 3 + TypeScript）</div>
          <div class="g-body mono">frontend/src/views/member{1..4}</div>
          <p class="g-note">严格禁用JSP，复用全局工业设计Tokens与Axios JWT拦截器，各成员仅在各自视图目录与路由组内扩展。</p>
        </div>
        <div class="guide-item">
          <div class="g-title">成员3核心主干已打通</div>
          <div class="g-body mono">/api/member3/{contracts,ar,bi}</div>
          <p class="g-note">已建好7张JPA核心表、预置重泵业务数据与实时BI统计，下一步将重点把4.3/4.5/BI打磨至极致水准。</p>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.workbench {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.banner {
  padding: 22px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.banner-eyebrow {
  font-size: 11px;
  font-weight: 700;
  color: var(--accent-hydraulic);
  letter-spacing: 0.08em;
  margin-bottom: 6px;
}

.banner-title {
  margin: 0 0 6px;
  font-size: 20px;
  font-weight: 800;
}

.banner-sub {
  margin: 0;
  font-size: 13px;
  color: var(--ink-secondary);
}

.alert-strip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  border-radius: 6px;
  background: var(--signal-crimson-soft);
  border: 1px solid #f4c6c6;
  color: var(--signal-crimson);
  font-size: 13px;
  cursor: pointer;
}

.pipeline {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.domain-card {
  padding: 18px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  transition: transform 0.15s ease, border-color 0.15s ease;
}

.domain-card:hover {
  transform: translateY(-2px);
  border-color: var(--accent-hydraulic);
}

.domain-card.highlight {
  border-top: 3px solid var(--accent-hydraulic);
}

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 12px;
}

.step-tag {
  font-size: 11px;
  color: var(--ink-muted);
  font-weight: 600;
}

.domain-code {
  font-size: 12px;
  color: var(--accent-hydraulic);
  font-weight: 700;
  margin-bottom: 4px;
}

.domain-title {
  margin: 0 0 14px;
  font-size: 15px;
  font-weight: 700;
}

.metric-row {
  margin-top: auto;
  padding: 10px 12px;
  background: var(--surface-subtle);
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.metric-label {
  font-size: 12px;
  color: var(--ink-secondary);
}

.metric-val {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-primary);
}

.card-action {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  font-weight: 600;
  color: var(--accent-hydraulic);
}

.guide-panel {
  padding: 18px 22px;
}

.guide-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
  color: var(--ink-primary);
}

.guide-head h3 {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
}

.guide-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.guide-item {
  padding: 14px;
  border: 1px solid var(--border-hairline);
  border-radius: 6px;
  background: var(--surface-subtle);
}

.g-title {
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 4px;
}

.g-body {
  font-size: 12px;
  color: var(--accent-hydraulic);
  margin-bottom: 6px;
}

.g-note {
  margin: 0;
  font-size: 12px;
  color: var(--ink-secondary);
}

@media (max-width: 1120px) {
  .pipeline {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .guide-grid {
    grid-template-columns: 1fr;
  }
}
</style>
