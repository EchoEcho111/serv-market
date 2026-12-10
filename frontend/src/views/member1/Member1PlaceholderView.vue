<template>
  <div class="panel stub-card">
    <span class="badge badge-info mono">MEMBER 1 · 4.1 / 4.7 / 4.8</span>
    <h2>基础信息与企业协同管理模块（成员1开发区域）</h2>
    <p>本页面为成员1主干接入占位，已连通后端契约接口 <span class="mono">GET /api/member1/customers</span> 与登录RBAC底座。</p>
    <ul>
      <li><strong>4.1 基本信息管理：</strong>客户档案与唯一性校验、关键人物、销售片区与人员批量调动、单体/备件/成套产品管理</li>
      <li><strong>4.7 公司信息发布管理：</strong>新产品资料、培训资料、公司政策发布与查询下载</li>
      <li><strong>4.8 日常管理：</strong>营销去向看板与员工周报填报审阅</li>
    </ul>
    <div class="hint mono">开发分支建议：feat/member1-base · 前端目录：src/views/member1 · 后端包：com.cqpb.servmarket.member1</div>
  </div>
</template>

<style scoped>
.stub-card { padding: 24px; }
h2 { margin: 12px 0 8px; font-size: 18px; }
p, li { color: var(--ink-secondary); font-size: 13px; line-height: 1.7; }
.hint { margin-top: 16px; padding: 10px 12px; background: var(--surface-subtle); border-radius: 6px; font-size: 12px; color: var(--accent-hydraulic); }
</style>
