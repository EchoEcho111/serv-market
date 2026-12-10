# 系统总体架构与四人协作契约

## 1. 分层与分域架构

```text
frontend (Vue 3 + TypeScript + Vite + ECharts)
   └── REST / JSON (JWT Bearer) ──▶ backend (Spring Boot 3.5.8 + Spring Data JPA)
                                       ├── common   (统一响应ApiResponse/分页/异常/JPA审计/JWT鉴权)
                                       ├── auth     (登录认证与角色体系)
                                       ├── system   (全链路工作台概览与健康探测)
                                       ├── member1  (4.1基本信息 / 4.7信息发布 / 4.8日常管理)
                                       ├── member2  (4.2销售管理 / 4.4价格本管理)
                                       ├── member3  (4.3合同管理 / 4.5应收账管理 / 决策分析BI)
                                       └── member4  (4.6售后服务 / 4S维保 / 远程设备状态监控)
                                            └── Spring Data JPA ──▶ H2(dev) / MySQL 8(mysql)
```

## 2. 统一API响应规范

所有后端Controller统一返回`ApiResponse<T>`：

```json
{
  "code": 200,
  "message": "ok",
  "data": {},
  "timestamp": "2026-12-10T15:00:00"
}
```

分页统一返回`PageResult<T>`（封装Spring Data JPA的`Page<T>`）。

## 3. 跨成员核心联调契约

| 序号 | 场景 | 提供方 | 调用方 | 接口路径 |
|---|---|---|---|---|
| 1 | 认证与主数据下拉 | 成员1 | 成员2/3/4 | `GET /api/auth/me`、`GET /api/member1/customers` |
| 2 | 客户360°关联视图 | 成员2/3/4 | 成员1 | 按`customerId`查询来访/机会/合同/售后列表 |
| 3 | 合同关联商机与降库品 | 成员2 | 成员3 | `GET /api/member2/opportunities/available`、`GET /api/member2/stagnant/locked` |
| 4 | 合同生效关闭商机 | 成员2 | 成员3 | `POST /api/member2/opportunities/{id}/close` |
| 5 | 回款核销同步客户欠款 | 成员1 | 成员3 | `PUT /api/member1/customers/{id}/debt` |
| 6 | 售后单关联主合同与设备 | 成员3 | 成员4 | `GET /api/member3/contracts/{contractNo}` |
| 7 | 售后质保外呆滞件推荐 | 成员2 | 成员4 | `GET /api/member2/stagnant/parts` |
| 8 | BI经营决策看板聚合 | 成员1/2/4 | 成员3 | `GET /api/member3/bi/overview` |
