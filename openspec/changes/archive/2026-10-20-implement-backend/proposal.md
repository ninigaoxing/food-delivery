# Proposal

## Why

`backend/` 当前是空目录，缺少任何可运行的服务实例。前端 `frontend/user` 已按 `docs/api-contract.md` 实现 10 个页面并以 Mock 数据自洽运行；后续要切真实后端，必须先把这套契约落实为可启动、可联调的 RESTful 服务。

同时现契约有一个缺口：要求所有 `/api` 使用 `Authorization: Bearer <token>` 的 JWT 鉴权，并提示后端提供 `security.enabled` 开关，但未列出登录 / 登出 / 刷新 Token 三类接口。本变更在实现后端时一并补齐鉴权能力，使契约自洽、与 `docs/后端技术规范.md` 第八节强制项对齐。

## What Changes

- 新建 `backend/` Spring Boot 工程：JDK 21、Spring Boot 4.1.1、Maven 3.8+、H2SQL（默认文件模式 + AUTO_SERVER）、Spring Data JPA、HikariCP、Spring Security + JWT、Lombok、MapStruct、SpringDoc OpenAPI、Logback、JUnit 5 + Mockito。遵守 `docs/后端技术规范.md` 全部分层、规范、JPA 软删除、BCrypt、JPA 审计、错误码集中维护、金额以「分」为单位等强制项。
- 新增 `auth-and-session` 能力：登录、登出、刷新 Token 三个 `/api/auth/*` 接口；JWT 签发与解析；BCrypt 密码；`security.enabled` 总开关（关闭时所有 `/api` 允许匿名访问）。
- 实现 `docs/api-contract.md` 第 2 节列出的全部用户端 `/api` 接口，包括分类、商家与菜品、活动、购物车、优惠券、地址、订单（含状态机、库存扣减、起送价校验、跨商家冲突 30003、起送价门槛 30005、库存不足 30006）、用户信息与概览。统一返回 `Result<T>`、错误码表与前端枚举对齐。
- 初始化数据：基于 H2 文件模式（`./data/campus-eats;AUTO_SERVER=TRUE`），通过 `schema.sql` + `data.sql` 导入与前端 Mock 同源的种子数据（分类、商家、菜品、优惠活动、示例用户、示例地址），保证切真实后端后首页 / 分类 / 商家详情可见。
- 跨切面：手动注册 H2 控制台 Servlet（带结尾斜杠）、`X-Frame-Options: SAMEORIGIN`、`session.tracking-modes=cookie,url`、CORS 放行 `http(s)://localhost:5173` 与 `127.0.0.1:5173`、Jackson 3 注入 `tools.jackson.databind.JsonMapper`、Spring Security 跨域与匿名开关联动。
- 多环境：`application.yml` + `application-dev.yml` + `application-test.yml` + `application-prod.yml`；H2 控制台仅 dev 启用。
- 文档：`backend/README.md`（启动 / 构建 / 测试 / 命令 / 接口文档 / 目录说明 / 8 节坑位排错要点）。
- 契约文档：`docs/api-contract.md` 新增 §2.9 鉴权（登录 / 登出 / 刷新）三个接口条目，与 `auth-and-session` 能力对齐。
- 不实现：商家端 (`frontend/merchant`)、管理端 (`frontend/manage`)、真实支付三方对接、真实短信验证码、WebSocket 配送实时推送、骑手 App。支付接口按契约返回 `SUCCESS|FAILED|PROCESSING` 三态并维持状态机推进。

## Capabilities

### New Capabilities

- `auth-and-session`: 用户身份认证与会话管理——登录、登出、刷新 Token、JWT 签发与解析、密码 BCrypt 加密、`security.enabled` 总开关。该能力使契约 §1 鉴权约定从「能识别 token」扩展为「能签发和回收 token」。

### Modified Capabilities

（无）

说明：现有 6 个能力（`shop-discovery` / `shop-menu-and-cart` / `order-checkout` / `order-tracking` / `user-account` / `api-contract`）描述用户端通过契约应得到的行为，本变更在 `backend/` 内提供满足这些行为的实现，不改变契约行为，故无需修改这些 spec 的 Requirement。本次仅新增 `auth-and-session` 与之并立。

## Impact

- **新增代码**：`backend/`（完整工程，包含 `pom.xml`、`src/main/java/com/campus/eats/...`、`src/main/resources/{application*.yml, schema.sql, data.sql}`、`Dockerfile`、`docker-compose.yml`、`backend/README.md`）。
- **契约文档**：`docs/api-contract.md` 新增 §2.9 鉴权三接口与统一请求 / 响应字段；与前端 `src/types/error-code.ts`、`src/api/*` 同步（如有 JPA 实体字段命名差异，源码内注释「联调期可能命名调整」以可控方式迭代）。
- **环境依赖**：JDK 21、Maven 3.8+；H2 文件数据库落地到 `backend/data/campus-eats.mv.db`（`AUTO_SERVER=TRUE`）；无需外部 Redis / MySQL。可选 Docker 部署。
- **运行切换**：前端 `frontend/user/.env.development` 设置 `VITE_USE_MOCK=false` 后，业务代码不变即可联调。
- **不受影响**：`frontend/merchant/`、`frontend/manage/`、商家入驻与后台管理 RBAC 落地、第三方支付与配送。
- **开发约定**：遵守 `docs/后端技术规范.md` 八节全部强制项，包括 H2 控制台手动注册、文件模式 URL、不与 `DB_CLOSE_ON_EXIT` 同用、X-Frame-Options 同源、URL 会话兜底、Jackson 3 自动注入。
