<template>
  <div class="panel module-card">
    <span class="badge badge-info">基础与协同中心</span>
    <h2>基础信息与企业协同管理</h2>
    <p>集中维护客户主数据、组织片区权限、标准产品库以及日常办公协同文档，为全厂营销及履约业务提供统一底座。</p>
    <div class="cap-grid">
      <div class="cap-item">
        <strong>客户档案与片区管理</strong>
        <span>客户唯一性校验、关键联系人档案、销售片区划分及人员批量交接调动。</span>
      </div>
      <div class="cap-item">
        <strong>产品目录与资料发布</strong>
        <span>单体泵、成套机组与备品备件主数据，以及新产品样本、培训课件与公司制度发布。</span>
      </div>
      <div class="cap-item">
        <strong>日常营销办公协同</strong>
        <span>营销人员出差去向动态看板、员工工作周报填报与管理层在线审阅。</span>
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
