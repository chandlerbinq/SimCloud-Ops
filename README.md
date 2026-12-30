# SimCloud-Ops

面向云桌面与 CAD/CAE 仿真场景的运维与作业编排平台：节点巡检、版本化部署、声明式 CAE 应用集成、作业调度、远程桌面会话、AI 辅助排障，以及高风险操作的审批审计。

**技术栈**：Java 21（虚拟线程）· Spring Boot 3.5 · MyBatis-Plus · H2 / PostgreSQL · Spring AI / MCP · Vue 3 · Vite · Element Plus

## 功能概览

| 工作区 | 路由 | 说明 |
|---|---|---|
| 总览 | `/overview` | 平台概览、待关注告警与待审批、快捷入口 |
| 集群节点 | `/nodes` | 虚拟线程并发巡检、磁盘预警、版本化部署剧本（预览 / 正式执行 + 审计） |
| 仿真作业 | `/jobs` | YAML 声明式表单、跨字段校验、Shell 注入防护、启动脚本预览、幂等提交、SSE 实时日志 |
| 远程桌面 | `/desktop` | HMAC 签名的短期连接票据、续期、回收（库内只存 SHA-256 摘要） |
| 智能排障 | `/ai` | 巡检指标 + 作业日志 + SOP 知识库联合诊断；AI 生成应用模板需通过 Dry-Run 校验 |
| 审批审计 | `/approvals` | 责任链策略（危险命令拦截 / 只读放行 / 写操作待审批），全量操作留痕 |
| 登录与权限 | 登录页 | 账号密码登录签发 HS256 JWT，ADMIN / ENGINEER 角色隔离，前端按角色隐藏操作入口 |

## 目录结构

```text
SimCloud-Ops/
├── pom.xml              # Maven 父工程（BOM 统一版本）
├── simcloud-common/     # ApiResponse、异常、枚举与作业状态机
├── simcloud-core/       # 领域模型、Mapper，以及 ops / cae / scheduler / policy / ai / desktop / auth 服务
├── simcloud-web/        # 启动入口、REST / SSE / MCP 控制器、认证拦截器、OpenAPI、DDL 与种子数据
├── simcloud-ui/         # Vue 3 管理控制台
├── deploy/              # 远程 Ubuntu 轻量部署（PostgreSQL + pgvector）
└── learning/            # 分阶段学习文档
```

## 快速启动（离线、零依赖 dev 模式）

默认使用 H2（PostgreSQL 兼容模式），并自带演示数据；节点为模拟节点，界面会标注「演示数据」。

环境：JDK 21、Maven 3.9+、Node 18+。

```powershell
# 如未配置 JAVA_HOME
$env:JAVA_HOME = "D:\JDK21"

# 1. 后端：测试 + 打包 + 启动（端口 8080）
mvn -o -gs .mvn\settings-offline.xml -s .mvn\settings-offline.xml test
mvn -o -gs .mvn\settings-offline.xml -s .mvn\settings-offline.xml package -DskipTests
java -jar simcloud-web\target\simcloud-web-1.0.0-SNAPSHOT.jar

# 2. 前端（端口 5173，已代理到 8080）
cd simcloud-ui
npm install
npm run dev
```

- 控制台：http://localhost:5173
- Swagger：http://localhost:8080/swagger-ui.html
- 内置账号：`admin` / `admin123`（管理员）、`engineer` / `eng123`（仿真工程师）
- 概览接口：http://localhost:8080/api/v1/system/overview（除 `/api/v1/auth/login` 外的 `/api/v1/**` 接口均需携带 `Authorization: Bearer <token>`，SSE 日志流可用 `?token=`）

> `.mvn/settings-offline.xml` 假设依赖已缓存在本机 `~/.m2`。首次在新机器上构建时，请改用默认的联网 Maven 设置。

## 切换到真实 PostgreSQL

```powershell
java -jar simcloud-web\target\simcloud-web-1.0.0-SNAPSHOT.jar `
  --spring.profiles.active=pg `
  --PG_HOST=<数据库主机> --PG_PASSWORD=<密码>
```

`deploy/docker-compose.yml` 与 `deploy/init-pgvector.sql` 针对 2C8G / 10G 磁盘的小规格虚拟机做了精简。

## 可选配置

| 环境变量 | 作用 | 未配置时 |
|---|---|---|
| `DEEPSEEK_API_KEY` | 启用在线大模型诊断 | 自动降级为本地规则 + SOP 知识库检索 |
| `SIMCLOUD_AUTH_ENABLED` | 是否启用 JWT 登录与角色校验 | `true`（启用） |
| `SIMCLOUD_JWT_SECRET` | JWT HS256 签名密钥 | 使用开发态默认密钥，生产必须覆盖 |
| `SIMCLOUD_JWT_EXPIRE_SECONDS` | 登录令牌有效期（秒） | `43200`（12 小时） |

## 设计要点

- **并发巡检**：`Executors.newVirtualThreadPerTaskExecutor()` + `CompletableFuture`，I/O 密集的 SSH 采集不占用平台线程。
- **作业状态机**：`JobStatus.canTransitionTo` 约束合法流转；`jobKey` 保证重复提交幂等。
- **声明式应用集成**：新增 CAE 软件只需写 YAML 表单 + 脚本模板；跨字段规则（如 `MEMARC in [SMP, DMP] => NCPU >= 2`）与注入防护在 Java 层前置校验；按单一版本渲染脚本，避免多版本环境变量污染。
- **安全**：SSH 密码只在单次请求中透传、不落库；桌面票据 HMAC-SHA256 签名且短期有效；`rm -rf /` 一类命令被硬拦截。
- **认证与 RBAC**：纯 JDK 实现的 HS256 JWT（无额外依赖），`AuthInterceptor` 统一校验 `/api/v1/**` 并要求 `@RequireRole` 方法级角色；作业提交人、桌面会话归属从令牌解析而非请求体，SSE 日志流支持 `?token=` 传参；前端按 `ADMIN / ENGINEER` 隐藏操作按钮。
- **AI 工具链**：MCP JSON-RPC 2.0（`initialize` / `tools/list` / `tools/call`）暴露 5 个工具，写操作统一经过审批网关。
- **审批语义**：手动部署剧本为「管理员直接执行并写审计」；AI 触发的写操作进入待审批队列。

## 当前限制

- 仅内置 `admin` / `engineer` 两个演示账号，默认密码与开发态 JWT 密钥写在代码/配置中，生产环境必须通过 `SIMCLOUD_JWT_SECRET` 等环境变量覆盖；暂无注册、改密、用户启停接口及用户管理页面（`/api/v1/auth/users` 仅管理员可查）。
- Guacamole 网关未部署，目前只签发带签名的连接地址。
- Slurm / LSF 适配器按接口实现，仅用 Mock 验证，未连接真实集群。
- 前端暂无自动化测试，构建产物有一个约 1.2 MB 的大 chunk，尚未做路由级拆分。

## 学习文档

- [01 项目骨架与数据库设计](learning/01-项目骨架与数据库设计.md)
- [02 虚拟线程并发巡检与 SSH 部署](learning/02-虚拟线程并发巡检与SSH部署.md)
- [03 声明式 CAE 应用集成与作业调度](learning/03-声明式CAE应用集成与作业调度.md)
- [04 Spring AI 与 MCP 智能排障审批网关](learning/04-SpringAI与MCP智能排障审批网关.md)
- [05 远程桌面鉴权与前后端联调](learning/05-远程桌面鉴权与前后端联调.md)
- [06 简历描述与面试讲解稿](learning/06-简历描述与面试讲解稿.md)
- [07 认证与 RBAC 角色权限控制](learning/07-认证与RBAC角色权限控制.md)
