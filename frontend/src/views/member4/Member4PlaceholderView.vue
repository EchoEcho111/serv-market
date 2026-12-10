<template>
  <div class="panel stub-card">
    <span class="badge badge-info mono">MEMBER 4 · 4.6</span>
    <h2>售后服务与设备运维监控模块（成员4开发区域）</h2>
    <p>本页面为成员4主干接入占位，后端契约前缀 <span class="mono">/api/member4/**</span> 已在主干注册。</p>
    <ul>
      <li><strong>4.6.1～4.6.6 售后工单与维修：</strong>4类售后录入分配、无偿三包审核、返厂/维修进度/维修泵查询、售后执行评价闭单、售后零件降库</li>
      <li><strong>4.6.7 售后4S店管理：</strong>出厂设备台账与外供件追溯、大类/单机主动维护计划提醒、维修经验知识库</li>
      <li><strong>4.6.8 远程设备状态采集：</strong>空间/设备/表计/点位/虚拟公式建模、实时监视报警、多粒度趋势曲线与日报月报</li>
    </ul>
    <div class="hint mono">开发分支建议：feat/member4-aftersales-iot · 前端目录：src/views/member4 · 后端包：com.cqpb.servmarket.member4</div>
  </div>
</template>

<style scoped>
.stub-card { padding: 24px; }
h2 { margin: 12px 0 8px; font-size: 18px; }
p, li { color: var(--ink-secondary); font-size: 13px; line-height: 1.7; }
.hint { margin-top: 16px; padding: 10px 12px; background: var(--surface-subtle); border-radius: 6px; font-size: 12px; color: var(--accent-hydraulic); }
</style>
