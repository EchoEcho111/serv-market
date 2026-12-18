<template>
  <div class="panel module-card">
    <span class="badge badge-info">售前营销中心</span>
    <h2>售前营销与价格报价管理</h2>
    <p>覆盖客户来访接待、商机全周期跟踪、多部门价格本管控、智能报价、呆滞库存降库消化与招投标评审全流程。</p>
    <div class="cap-grid">
      <div class="cap-item">
        <strong>客户来访与商机流转</strong>
        <span>来访登记、商机建档、跨片区协同传递、负责人分配与阶段转化跟踪。</span>
      </div>
      <div class="cap-item">
        <strong>价格本与方案报价</strong>
        <span>销售处、成套处与外贸处独立价格本维护，单泵/成套/备件快速组价与报价单输出。</span>
      </div>
      <div class="cap-item">
        <strong>呆滞降库与投标管理</strong>
        <span>7 参数水力工况呆滞品匹配锁定、招投标立项审批及开标结果复盘总结。</span>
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
