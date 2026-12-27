# 营销及服务一体化管理系统（serv-market）

面向重庆水泵厂有限责任公司的**营销及服务一体化管理系统**，为《Java应用开发框架》课程四人小组协同开发项目主干仓库。

## 一、技术栈与硬性要求

- **后端**：Java 21 + Spring Boot 3.5.8 + **Spring Data JPA** + Spring Security（JWT无状态鉴权）+ Bean Validation + Springdoc OpenAPI（Swagger UI）
- **数据库**：默认内置H2（MySQL兼容模式，开箱即用零配置）+ `mysql` Profile一键切换MySQL 8.x
- **前端**：Vue 3 + TypeScript + Vite + Pinia + Vue Router + Axios + ECharts（**严格禁止JSP**）

## 二、四人小组分工与代码分域

| 成员 | 负责子系统 | 对应附件章节 | 后端包路径 | 前端目录 | 数据库前缀 |
|---|---|---|---|---|---|
| 成员1 | 基础信息与企业协同管理 | 4.1、4.7、4.8及RBAC | `com.cqpb.servmarket.member1` | `frontend/src/views/member1` | `sys_` / `base_` / `oa_` |
| 成员2 | 售前营销与价格报价管理 | 4.2、4.4 | `com.cqpb.servmarket.member2` | `frontend/src/views/member2` | `sales_` / `inv_` |
| **成员3** | **合同履约、应收账款与决策分析** | **4.3、4.5及BI看板** | **`com.cqpb.servmarket.member3`** | **`frontend/src/views/member3`** | **`con_` / `ar_`** |
| 成员4 | 售后服务与设备运维监控 | 4.6（4.6.1～4.6.8） | `com.cqpb.servmarket.member4` | `frontend/src/views/member4` | `as_` / `iot_` |

> 详细架构边界与8条跨成员接口契约见 [docs/architecture.md](docs/architecture.md)。

## 三、快速启动

### 1. 启动后端（默认H2零配置模式）

```powershell
cd backend
mvn spring-boot:run
```

- 后端接口地址：`http://localhost:18080`（可通过 `SERVER_PORT` 或 `PORT` 环境变量覆盖，避免与本机 `8080` 项目冲突）
- Swagger接口文档：`http://localhost:18080/swagger-ui.html`
- H2控制台：`http://localhost:18080/h2-console`（JDBC URL：`jdbc:h2:mem:servmarket`，用户名`sa`，密码空）
- 如需切换MySQL 8：先执行`docs/sql/`下对应建表脚本，再运行`mvn spring-boot:run -Dspring-boot.run.profiles=mysql`

### 2. 启动前端

```powershell
cd frontend
pnpm install
pnpm dev
```

- 前端访问地址：`http://localhost:15173`（已配置`/api`反向代理至`http://127.0.0.1:18080`，可通过 `VITE_PORT` / `VITE_BACKEND_PORT` 覆盖）
- 双击根目录 `一键启动.bat` / `一键停止.bat` 时，脚本默认使用 `18080` / `15173`，若端口仍被占用会自动顺延寻找空闲端口，且停服仅按进程身份停止本项目，绝不误杀其他项目。

### 3. 内置演示账号

| 角色 | 用户名 | 密码 | 权限说明 |
|---|---|---|---|
| 系统管理员 | `admin` | `123456` | 全系统管理与审批演示 |
| 片区负责人 | `area_mgr` | `123456` | 片区机会分配、合同第1级审批 |
| 部门负责人 | `dept_mgr` | `123456` | 合同第2级审批、BI看板 |
| 公司领导 | `exec_lead` | `123456` | 合同第3级审批、投标审批、BI决策 |
| 财务总监 | `cfo` | `123456` | 合同第4级终审、应收账管控 |
| 销售内勤 | `sales_clerk` | `123456` | 合同录入、应收账计划与到款核销 |

## 四、Git分支协作规范

- `master`：稳定主干，仅接受评审通过的合并请求
- `dev`：小组日常集成联调分支
- 个人开发分支：
  - `feat/member1-base`
  - `feat/member2-sales`
  - `feat/member3-contract-ar-bi`
  - `feat/member4-aftersales-iot`
- 约定：**每张数据库表仅由归属成员修改DDL与实体类**，跨模块访问统一通过约定Service/REST接口，避免合并冲突。

## 五、免费公网云托管（Render Free，0元免预付）

仓库已内置多阶段单容器 [Dockerfile](Dockerfile) 与新加坡节点蓝图 [render.yaml](render.yaml)，已针对 Render 512MB 免费实例完成 JVM 低内存调优，并将 Vue 3 前端静态打包进 Spring Boot 单进程托管：

1. 将本仓库推送到你的 GitHub 仓库（公开或私有均可）。
2. 登录 Render 控制台，选择 **New -> Blueprint**，授权并选中该 GitHub 仓库。
3. Render 会自动识别 `render.yaml`（`plan: free`、`region: singapore`、`healthCheckPath: /api/system/health`），点击 **Apply** 即可生成公网 HTTPS 地址（如 `https://serv-market-xxxx.onrender.com`），其他电脑与手机均可直接打开访问。
4. 如需连接外部 MySQL 8，只需在 Render 环境变量中将 `SPRING_PROFILES_ACTIVE` 设为 `cloud,mysql` 并配置 `MYSQL_URL`、`MYSQL_USER`、`MYSQL_PASSWORD`。
