<template>
  <div class="panel module-card">
    <span class="badge badge-info">售后与智能运维</span>
    <h2>售后服务与设备运维监控</h2>
    <p>打通售后服务工单闭环、返厂大修与零件降库、售后 4S 设备全生命周期台账及远程工业物联网状态监测。</p>
    <div class="cap-grid">
      <div class="cap-item">
        <strong>售后工单与三包维修</strong>
        <span>服务工单受理派工、无偿三包审核、返厂维修进度追踪、客户评价闭单与零件降库。</span>
      </div>
      <div class="cap-item">
        <strong>售后 4S 设备台账中心</strong>
        <span>出厂机组全档案与外供件追溯、主动预防性维保计划提醒及维修经验知识库。</span>
      </div>
      <div class="cap-item">
        <strong>远程状态监测与预警</strong>
        <span>机组空间与测点实时采集、阈值越限预警、多周期趋势分析曲线与运维专家诊断。</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.module-card { padding: 28px; }
h2 { margin: 12px 0 8px; font-size: 20px; letter-spacing: -0.02em; color: var(--ink-primary); }
p { color: var(--ink-secondary); font-size: 13.5px; line-height: 1.7; max-width: 700px; }
.cap-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; margin-top: 22px; }
.cap-item { padding: 16px; border-radius: var(--radius-md); background: var(--surface-subtle); border: 1px solid var(--border-subtle); display: flex; flex-direction: column; gap: 6px; }
.cap-item strong { font-size: 14px; color: var(--ink-primary); }
.cap-item span { font-size: 12.5px; color: var(--ink-secondary); line-height: 1.6; }
@media (max-width: 900px) { .cap-grid { grid-template-columns: 1fr; } }
</style>
