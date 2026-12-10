<template>
  <div class="panel stub-card">
    <span class="badge badge-info mono">MEMBER 2 · 4.2 / 4.4</span>
    <h2>售前营销与价格报价管理模块（成员2开发区域）</h2>
    <p>本页面为成员2主干接入占位，已预置商机联调接口 <span class="mono">GET /api/member2/opportunities/available</span> 供成员3合同关联。</p>
    <ul>
      <li><strong>4.4 价格本管理：</strong>单泵、成套设备、备品备件按销售/成套/外贸部门独立定价</li>
      <li><strong>4.2 销售管理：</strong>客户来访、销售机会登记/跨区传递/分配/跟踪、库存查询、报价单PDF、7参数呆滞降库锁定、投标审批总结</li>
    </ul>
    <div class="hint mono">开发分支建议：feat/member2-sales · 前端目录：src/views/member2 · 后端包：com.cqpb.servmarket.member2</div>
  </div>
</template>

<style scoped>
.stub-card { padding: 24px; }
h2 { margin: 12px 0 8px; font-size: 18px; }
p, li { color: var(--ink-secondary); font-size: 13px; line-height: 1.7; }
.hint { margin-top: 16px; padding: 10px 12px; background: var(--surface-subtle); border-radius: 6px; font-size: 12px; color: var(--accent-hydraulic); }
</style>
