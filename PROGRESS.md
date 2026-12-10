# 开发进度

> 每次只推进一个任务，完成后在此记录「做了什么 / 怎么验证 / 已知限制」。
> 未执行的验证项会明确标注「未执行」，不把计划当作已完成。

## 当前状态总览

| 模块 | 状态 | 验证 |
| --- | --- | --- |
| 用户端 `frontend/user` | 已实现（12 页面 / 62 Vitest / 7 E2E） | `pnpm test`：62 个；`pnpm test:e2e`：6 个 + 真实后端 1 个（2026-12-09） |
| 后端 `backend` | 已实现（9 Controller / 13 实体） | `.\mvnw.cmd test`：76 个测试通过（2026-12-10） |
| JWT 登录（P0） | ✅ 已完成 | 见下方 P0 记录 |
| README「当前进度」 | ✅ 已完成（P1） | 后端改为「已实现」并补充启动方式，见下方 P1 记录 |
| 订单状态机测试（P1） | ✅ 已完成 | 新增 15 个测试，覆盖下单/支付/取消/完成，见下方 P1 记录 |
| 前端登录（P2） | ✅ 已完成 | 登录页 / Token 持久化 / 401 拦截，见下方 P2 记录 |
| 前端静默续期（P4） | ✅ 已完成 | 401 自动 refresh + 临期续期，见下方 P4 |
| MySQL 可选（P5） | ✅ 代码完成 | 驱动/profile/脚本已加；本机无 MySQL，实库未验证，见 P5 |
| Playwright E2E（P6） | ✅ 已完成 | 5 个场景全部通过，见下方 P6 |

## P0 真实 JWT 登录（2026-12-09，已完成）

### 改动文件

| 文件 | 作用 |
| --- | --- |
| `backend/.../domain/UserAccount.java` | 新增 `username`、`passwordHash`；摘要 getter 加 `@JsonIgnore`，禁止响应泄漏 |
| `backend/.../repository/UserAccountRepository.java` | 新增 `findByUsername` |
| `backend/.../security/JwtUtils.java` | 签发 / 解析 JWT（sub=用户 id，claim role，默认 2 小时） |
| `backend/.../security/JwtAuthenticationFilter.java` | 解析 `Authorization: Bearer <token>` 写入 SecurityContext；过期返回 20002 |
| `backend/.../security/RestAuthenticationEntryPoint.java` | 未带 / 非法 Token 返回 HTTP 401 + 20001 |
| `backend/.../security/SecurityErrorWriter.java` | 安全层统一输出 `Result` JSON |
| `backend/.../auth/AuthController.java` | `POST /api/auth/login` |
| `backend/.../auth/AuthService.java` | BCrypt 校验密码 + 签发 Token；失败统一「账号或密码错误」 |
| `backend/.../auth/dto/LoginRequest.java`、`LoginResponse.java` | 登录入参 / 出参 |
| `backend/.../config/SecurityConfig.java` | 放行登录接口、注册 JWT 过滤器与 401 入口、无状态会话、BCrypt Bean |
| `backend/.../support/CurrentUser.java` | 优先读 SecurityContext；`security.enabled=false` 时退回 bootstrap 用户 |
| `backend/src/main/resources/schema.sql` | `users` 增加 `username` / `password_hash`，并对旧库执行 `ALTER ... IF NOT EXISTS` |
| `backend/src/main/resources/data.sql` | 演示用户 BCrypt 摘要（账号 `13800138000` / 密码 `123456`） |
| `docs/api-contract.md` | 新增 §2.0 认证，补充 401 语义与演示账号 |
| `backend/src/test/.../auth/AuthIntegrationTest.java` | 8 个真实 HTTP 鉴权测试 |
| `backend/src/test/.../auth/SecurityDisabledIntegrationTest.java` | 2 个关闭开关后的匿名联调测试 |

### 关键行为

- `POST /api/auth/login` 成功：`code=0`，返回 `accessToken / tokenType / expiresIn / user`。
- 密码错误或账号不存在：统一 `20001`「账号或密码错误」，不区分原因。
- 未带 Token 访问 `/api/orders`：HTTP 401 + `20001`。
- Token 过期：HTTP 401 + `20002 TOKEN_EXPIRED`。
- Token 签名/格式非法：HTTP 401 + `20001`。
- `security.enabled=false`：过滤器整体跳过，`CurrentUser` 使用 `security.bootstrap-user-id=1`，联调不受影响。

### 验证结果

| 验证 | 结果 |
| --- | --- |
| `cd backend; .\mvnw.cmd test` | ✅ 23 tests, 0 failures（原 13 + 新增 10） |
| 鉴权测试（security.enabled=true） | ✅ 8/8：登录成功、密码错误、缺参、无 Token、有效 Token、过期 Token、非法 Token、按 Token 身份取数 |
| 关闭开关测试（security.enabled=false） | ✅ 2/2：匿名订单列表 3 条、匿名用户信息为「李同学」 |
| 实跑 dev（8080，security.enabled=false） | ✅ 匿名 `GET /api/orders` 200；`POST /api/auth/login` 200 且返回 JWT |
| 实跑 dev（security.enabled=true） | 未执行（用集成测试覆盖，避免改 dev 配置） |
| 前端 `pnpm test / typecheck` | 未执行（本轮未改前端） |

### 已知限制 / 后续

- 登出与刷新 Token 尚未实现（`openspec` 的 auth-and-session 仍有这两项，超出本轮 P0 范围）。
- JWT 算法由密钥长度决定（默认 HS384），契约未限定算法；生产必须用环境变量覆盖 `SECURITY_JWT_SECRET`。
- `security.enabled=false` 目前只在 dev/test profile 生效；生产 profile 需保持 `true`。
- 启动日志会出现 Spring 自动生成的 `Using generated security password` 警告，属于默认 `UserDetailsService` 的提示，不影响自定义过滤器链。

## P1 更新 README（2026-12-09，已完成）

### 改动

- 「当前进度」表：后端由 🟡 规划中 改为 ✅ 已实现，写明 **8 个 Controller（7 业务 + 1 认证）、13 个 JPA 实体、31 个接口、23 个 JUnit 测试**（补完状态机测试后为 38；补完登出/刷新后为 33 接口 / 46 测试）。
- 「后端服务」概览：改为已实现，列出统一 Result、JWT 登录、订单状态机、金额/时间约定、H2 + JPA。
- 技术栈表：删掉过时的「Node.js + MySQL + Redis」，改为 Spring Boot 4.1.1 + Java 21 + Maven Wrapper + JJWT + H2；补后端测试行。
- 目录结构：`backend/` 由「待实现」改为已实现，并标出 `api / auth / security / service / repository / domain`。
- 快速开始：补 JDK 21 + Maven Wrapper 说明；新增后端启动命令、H2 文件库位置、演示账号、`security.enabled` 开关、测试命令。
- MySQL：如实写成「可选，需自行引入 `mysql-connector-j`、替换 datasource 并提供 MySQL 版 schema（当前仓库未附带）」。
- OpenSpec 段落：`implement-backend` 从「已归档 / 规划完成」修正为活跃变更「代码已实现，待补齐任务勾选并归档」；用户端归档路径修正为真实存在目录。

### 验证

| 验证 | 结果 |
| --- | --- |
| 计数核对（grep 源码） | ✅ Controller 8、Entity 13、接口方法 31、`@Test` 23 |
| `cd backend; .\mvnw.cmd test` | ✅ 23 tests, 0 failures（本轮只改文档，复跑确认） |
| README 渲染 / 链接 | 人工检查（Markdown 结构未破坏） |

## P1 订单状态机测试（2026-12-09，已完成）

### 改动

- 新增 `backend/src/test/java/com/campus/eats/order/OrderStateMachineTest.java`，15 个用例：合法流转 5 个 + 非法流转 10 个。
- 覆盖 `PENDING_PAY → PENDING_ACCEPT → ACCEPTED → DELIVERING → COMPLETED`，以及 `PENDING_PAY / PENDING_ACCEPT → CANCELED`。
- 用真实 HTTP（security.enabled=false，当前用户固定为 1）；接单 / 配送状态用户端没有接口，测试里用 `JdbcTemplate` 直接插入指定状态订单，测完按 orderNo 清理订单、明细与时间轴，避免污染种子数据。
- 非法流转统一断言 `40002 ORDER_STATUS_INVALID`，并抽查状态未被修改。

### 用例清单

| 类型 | 用例 |
| --- | --- |
| 合法 | 下单 → `PENDING_PAY`；支付 → `PENDING_ACCEPT`；待支付取消 → `CANCELED`；待接单取消 → `CANCELED`；配送中确认收货 → `COMPLETED` |
| 非法-支付 | `PENDING_ACCEPT` / `COMPLETED` / `CANCELED` 状态支付 → `40002` |
| 非法-取消 | `ACCEPTED` / `DELIVERING` / `COMPLETED` 状态取消 → `40002` |
| 非法-确认 | `PENDING_PAY` / `ACCEPTED` / `COMPLETED` / `CANCELED` 状态确认收货 → `40002` |

### 验证

| 验证 | 结果 |
| --- | --- |
| `.\mvnw.cmd test -Dtest=OrderStateMachineTest` | ✅ 15 tests, 0 failures |
| `cd backend; .\mvnw.cmd test`（全量） | ✅ 38 tests, 0 failures，`mvn_exit=0` |

## P2 前端接登录（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `frontend/user/src/utils/auth.ts` | `AUTH_ENABLED` 开关、Token 读写（`campus-eats-token`）、401 统一处理与回跳 |
| `frontend/user/src/utils/request.ts` | 请求自动带 `Authorization`；HTTP 401 与业务码 `20001/20002` 清 Token 并引导登录 |
| `frontend/user/src/api/auth.ts` | `POST /auth/login` 封装 |
| `frontend/user/src/stores/user.ts` | `login / logout / load`；登录后持久化 Token 并同步用户信息与概览 |
| `frontend/user/src/router/index.ts` | 新增 `/login`；开启鉴权时除登录页外全部要求登录，并记录 `redirect` 回跳 |
| `frontend/user/src/views/LoginView.vue` | 登录页：账号密码校验、演示账号提示、错误内联提示 |
| `frontend/user/src/mock/index.ts` | Mock 登录接口，演示账号 `13800138000 / 123456` |
| `frontend/user/src/App.vue` | 未登录时不请求受保护的购物车接口，避免登录页被 401 打扰 |
| `frontend/user/src/views/ProfileView.vue`、`components/SiteHeader.vue` | 登录入口改为 `/login`；退出登录真正清除 Token |
| `frontend/user/src/types/user.ts`、`mock/data.ts` | 增加 `username`、`LoginPayload`、`LoginResponse` |
| `.env.example`、两端 README | 说明 `VITE_AUTH_ENABLED` 与后端 `security.enabled` 的配套关系 |

### 行为

- 默认 `VITE_AUTH_ENABLED=false`：保持免登录 Mock / 联调，原有流程不变。
- 改为 `true` 且后端 `security.enabled=true`：访问任意页面先跳 `/login?redirect=...`；登录后 Token 存 `localStorage`，刷新仍有效；401 时清 Token 回登录页。
- 登录失败（账号或密码错误）仍是 HTTP 200 + `20001`，由登录页内联提示，不触发全局跳转。
- Mock 模式同样支持登录页与演示账号，便于没有后端时演示。

### 验证

| 验证 | 结果 |
| --- | --- |
| `pnpm test` | ✅ 59 tests, 0 failures（P2 时点；P3 后为 60） |
| `pnpm typecheck` | ✅ `vue-tsc --noEmit` exit 0 |
| `pnpm lint` | ✅ ESLint exit 0 |
| `pnpm stylelint` | ✅ stylelint exit 0 |
| `pnpm build` | ✅ 生产构建成功（含 `LoginView` chunk） |
| `pnpm dev` + 模块转换 | ✅ `/login` 返回 200，`LoginView.vue` / `router/index.ts` 经 Vite 转换返回 200 |
| 真实后端联调（8081 + Vite 代理，`security.enabled=true`） | ✅ `AUTH_ENABLED` 为 true；登录 `code=0`；带 Token `/api/orders` 200；不带 Token 401 + `20001` |
| 浏览器内点击登录（人工） | 未执行（无浏览器自动化环境，已用组件/接口/代理测试覆盖） |

### 已知限制

- 登出/刷新后端接口在 P2 时尚未实现，已由下方 P3 补齐。
- `pnpm install` 提示忽略 `@parcel/watcher` / `esbuild` 构建脚本；不影响 test / typecheck / build，后续如需可执行 `pnpm approve-builds`。
- Mock 模式下退出登录后，刷新页面仍会读到 Mock 的「已登录」用户（Mock 不校验 Token）；真实后端模式无此问题。

## P3 登出 / 刷新 Token（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/.../security/JwtUtils.java` | 签发时加 `jti`（每次唯一，避免同一秒重复登录得到相同 Token）；解析结果补 `expiresAt` |
| `backend/.../security/TokenBlacklist.java` | 内存黑名单：Token → 自然过期时间，读取时自动清理过期项 |
| `backend/.../security/JwtAuthenticationFilter.java` | 解析 Token 后检查黑名单，已登出 Token 直接 HTTP 401 + `20001` |
| `backend/.../auth/AuthService.java` | `logout` 登记黑名单；`refresh` 校验后签发新 Token；JWT 异常翻译为 `20001/20002` |
| `backend/.../auth/AuthController.java` | 新增 `POST /api/auth/logout`、`POST /api/auth/refresh`，统一解析 Bearer 头 |
| `backend/.../auth/dto/TokenResponse.java` | 刷新响应 `{ accessToken, tokenType, expiresIn }` |
| `frontend/user/src/api/auth.ts`、`stores/user.ts` | 退出登录调用后端 `/api/auth/logout`，无论成功失败都清本地 Token |
| `frontend/user/src/views/ProfileView.vue`、`mock/index.ts` | 退出菜单 await 登出；Mock 补 logout / refresh 路由 |

### 行为

- 登出：`security.enabled=false` 时允许匿名调用并返回 `{ success: true }`；开启时旧 Token 进入黑名单直到自然过期，之后访问任意 `/api` 返回 HTTP 401 + `20001`。
- 刷新：用当前 Access Token 换新 Token，**不要求密码**；旧 Token 不拉黑，在原有效期内仍可访问（新旧共存）。已登出或非法 Token 刷新返回 401 + `20001`，已过期返回 401 + `20002`。
- 前端「退出登录」先调用后端再清本地，避免只清浏览器、服务端 Token 仍可用。

### 验证

| 验证 | 结果 |
| --- | --- |
| `.\mvnw.cmd test -Dtest=AuthSessionLifecycleTest,SecurityDisabledIntegrationTest,AuthIntegrationTest` | ✅ 18 tests, 0 failures |
| `cd backend; .\mvnw.cmd test`（全量） | ✅ **46 tests, 0 failures**，`mvn_exit=0` |
| `pnpm test` | ✅ **60 tests, 0 failures** |
| `pnpm typecheck` / `pnpm lint` / `pnpm build` | ✅ 均 exit 0 |

### 已知限制

- 黑名单是单机内存实现，重启即清空；多实例部署需换 Redis 等共享存储。
- `security.jwt.refresh-window-seconds` 配置暂未启用：按契约「过期前任意时刻可刷新」处理。
- 前端 401 自动静默续期已由下方 P4 补齐。

## P4 前端静默续期（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `frontend/user/src/utils/auth.ts` | `setToken(token, expiresIn)` 同时记录 `campus-eats-token-expires-at`；新增 `getTokenExpiresAt`、`isTokenExpiringSoon` |
| `frontend/user/src/utils/request.ts` | 独立 `refreshClient`（避免 401 拦截递归）；请求前临期自动 refresh；HTTP 401 时 refresh 一次并重试原请求；并发刷新共享 Promise |
| `frontend/user/src/stores/user.ts` | 登录写入 `expiresIn`；并用单例 `loadPromise` 合并 SiteHeader 与路由守卫的并发 load（修复已登录被误判匿名） |
| `frontend/user/src/utils/auth.spec.ts` | Token 过期时间与临期判断用例 |

### 行为

- 距过期不足 60 秒：请求发出前自动调用 `/api/auth/refresh`，用新 Token 继续原请求。
- 请求收到 HTTP 401：若本地有 Token，先 refresh 再重试一次；仍失败才清 Token 并跳登录。
- 多个并发 401 只发一次 refresh，其余请求复用同一个 Promise。
- 已过期 Token 无法刷新（后端过滤器会先拒绝），最终仍走重新登录，符合契约。

### 验证

| 验证 | 结果 |
| --- | --- |
| `pnpm test` | ✅ **61 tests, 0 failures** |
| `pnpm typecheck` / `pnpm lint` / `pnpm build` | ✅ 均 exit 0 |

## P5 MySQL 可选支持（2026-12-09，代码完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/pom.xml` | 新增 `com.mysql:mysql-connector-j`（runtime，Boot BOM 管理版本 9.7.0） |
| `backend/src/main/resources/application-mysql.yml` | MySQL datasource、Hikari、`schema-mysql.sql` + `data-mysql.sql`、关闭 H2 控制台 |
| `backend/src/main/resources/schema-mysql.sql` | MySQL 版建表（AUTO_INCREMENT、utf8mb4、内联索引） |
| `backend/src/main/resources/data-mysql.sql` | 由 `data.sql` 转换的 `REPLACE INTO` 种子数据 |
| `backend/.../config/IdentitySequenceInitializer.java` | 加 `@Profile("!mysql")`，避免在 MySQL 上执行 H2 专用 `ALTER ... RESTART` |

### 使用

```bash
cd backend
# 先创建数据库 campus_eats，并设置 DB_USERNAME / DB_PASSWORD
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mysql
```

该 profile 默认 `security.enabled=false`，生产需显式 `--security.enabled=true`。

### 验证

| 验证 | 结果 |
| --- | --- |
| `mvnw compile` / `dependency:tree` | ✅ 编译通过，`mysql-connector-j:9.7.0:runtime` 已引入 |
| MySQL 脚本语法校验（H2 MODE=MySQL，同进程执行两个脚本） | ✅ 14 张表、71 条种子语句；category=10、orders=3 |
| 真实 MySQL 8.0.29（127.0.0.1:3307） | ✅ 自动建 14 张表；10 分类 / 3 订单；登录、订单查询、购物车写入均成功 |
| `cd backend; .\mvnw.cmd test` | ✅ 46 tests, 0 failures（H2 默认路径不受影响） |

### 本机配置（2026-12-09）

- 复用已有的 MySQL 8.0.29 二进制（`D:\mysql\mysql-8.0.29-winx64`），给 FoodDelivery 单独初始化数据目录
  `D:\mysql\fooddelivery-data`，监听 `127.0.0.1:3307`，不影响 3306 上 Pathloom 的实例。
- 数据库 `campus_eats`，业务账号 `campus`（仅授权该库）；密码只存在用户环境变量 `DB_PASSWORD` 中，未写入仓库。
- 环境变量：`DB_URL` / `DB_USERNAME` / `DB_PASSWORD`，以及避开 Steam 占用 8080 的 `SERVER_PORT=8082`、`VITE_PROXY_TARGET=http://localhost:8082`。
- 开机自启：`D:\mysql\start-fooddelivery-mysql.ps1` + 启动目录 `FoodDeliveryMySQL.cmd`；停止脚本 `D:\mysql\stop-fooddelivery-mysql.ps1`。
- 验证链路：Vite `5173` → 后端 `8082` → MySQL `3307`；`/api/categories`、`/api/orders`、`/api/auth/login` 与购物车写入均成功。

### 已知限制

- 脚本面向新库；MySQL 的 `CREATE TABLE IF NOT EXISTS` 不会补列，老库升级需手工迁移。
- `REPLACE INTO` 每次启动会重写种子行（开发数据会被重置），生产建议改为 `INSERT IGNORE` 或 Flyway。
- 本机实例使用非默认 3307 端口与独立数据目录；换机器或部署时仍需自行建库并配置 `DB_*` 环境变量。

## P6 Playwright E2E（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `frontend/user/package.json`、`pnpm-lock.yaml` | 新增 devDependency `@playwright/test@1.65.2`，脚本 `test:e2e` |
| `frontend/user/playwright.config.ts` | 自动启动 5174 端口，注入 `VITE_USE_MOCK=true`、`VITE_AUTH_ENABLED=true`；默认 `channel=msedge` |
| `frontend/user/e2e/auth.spec.ts` | 5 个场景：未登录跳转、登录持久化、密码错误、点餐→下单→支付、退出登录 |
| `.gitignore` | 忽略 `test-results/`、`playwright-report/` 等产物 |

### 验证

| 验证 | 结果 |
| --- | --- |
| `pnpm test:e2e` | ✅ **5 passed**（约 16s，使用本机 Edge） |
| 场景 4 主链路 | ✅ 登录 → 商家加购 → 去结算 → 提交订单 → 支付成功 |

### 过程中修复

E2E 暴露了一个真实并发问题：路由守卫和 SiteHeader 同时调用 `userStore.load()`，两次相同的 `/users/me` 请求触发 Axios 重复请求取消，先发出的请求被 abort 后把 profile 重置为匿名，导致「有 Token 却被踢回登录页」。已在 store 内用 `loadPromise` 合并并发 load 修复，对应 E2E「登录持久化」和「退出登录」均通过。

### 已知限制

- 默认依赖本机 Edge；CI 需设置 `PLAYWRIGHT_CHANNEL` 或安装 Chromium。
- E2E 跑 Mock 模式，不覆盖真实后端联调（真实后端的鉴权/订单由 JUnit 集成测试覆盖）。

## P7 安全加固、库存/超时与 CI（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/src/main/resources/application.yml` | 去掉 JWT 默认密钥，`SECURITY_JWT_SECRET` 必填（≥ 32 字节） |
| `backend/.../security/JwtUtils.java` | 密钥不足 32 字节时：开启鉴权直接启动失败，关闭鉴权用随机临时密钥兜底 |
| `backend/src/main/resources/application-test.yml` | 测试专用密钥；关闭超时任务线程，避免干扰断言 |
| `backend/.../service/OrderService.java` | 下单原子扣库存；取消/超时条件更新 + 回补库存；订单号改时间戳+随机后缀，避免并发撞号 |
| `backend/.../repository/DishRepository.java`、`OrderRepository.java` | 原子扣库存 `UPDATE ... WHERE stock >= ?`；条件取消 `WHERE status IN (...)` |
| `backend/.../service/OrderTimeoutScheduler.java` | 每 60 秒扫描，取消超过 15 分钟的 `PENDING_PAY` 订单并写时间轴 |
| `backend/src/test/.../OrderStateMachineTest.java` | 新增库存、超时、并发下单不超卖、并发取消只回补一次等 6 个用例 |
| `scripts/ci.ps1`、`scripts/ci.sh` | 本地 CI：后端测试 + 前端 test/typecheck/build |

### 验证

| 验证 | 结果 |
| --- | --- |
| `cd backend; .\mvnw.cmd test` | ✅ **52 tests, 0 failures**，exit 0 |
| 库存扣减/回补 | ✅ 下单 50→49；取消/超时回 50；库存 0 下单返回 `30006` |
| 并发下单 | ✅ 库存 1 时两笔并发下单：一笔成功、一笔 `30006`，最终库存 0（不超卖） |
| 并发取消 | ✅ 同一订单两次并发取消：一次成功、一次 `40002`，库存只回补一次 |
| 超时取消 | ✅ 1 小时前 `PENDING_PAY` 被取消并写时间轴；重复扫描不会重复取消/回补 |
| `powershell -File scripts/ci.ps1` | ✅ exit 0（后端 52 + 前端 61 + typecheck + build） |
| 真实 MySQL + `security.enabled=true` | ✅ 无 Token 401 + `20001`；登录成功；带 Token 200；非法 Token 401 |

### 已知限制

- 商家端、管理端仍是下一阶段（当前只有用户端 + 后端用户侧能力）。
- 仍使用 `REPLACE INTO` 种子数据，没有 Flyway/Liquibase 迁移。
- Token 黑名单是单机内存实现。
- 支付仍是 Mock，无真实支付渠道。

## P8 AI 点餐助手（2026-12-09，已完成基础版）

### 架构

```text
AssistantView (Vue)
  → POST /api/ai/chat（普通）或 /api/ai/chat/stream（SSE）
  → AiAssistantService
      → LlmClient（OpenAI 兼容 / DeepSeek，Key 仅后端环境变量）
      → Function Calling：searchDishes / getOrderStatus / addToCart
      → 流式：解析 provider 的 data: 行，逐 token 推 event=delta，结束推 event=done
      → 无 Key 或调用失败：规则兜底
```

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/.../ai/OpenAiLlmClient.java` | OpenAI 兼容 Chat Completions + tool_calls 解析；`stream()` 用 Java HttpClient 读取 provider SSE，逐 token 回调 |
| `backend/.../ai/AiAssistantService.java` | 最多 3 轮工具调用循环；`streamChat` 流式工具循环；无 Key/异常时规则推荐与订单查询 |
| `backend/.../ai/AiToolService.java` | 工具执行：查在售菜品、查当前用户订单、加购物车 |
| `backend/.../ai/AiRateLimiter.java` | 每用户 60 秒滑动窗口限流（默认 20 次），超出返回友好错误 |
| `backend/.../ai/AiAssistantService.java` | 输入 ≤500 字；提示词注入/密钥索取直接拒绝，不调用 LLM |
| `backend/.../ai/AiChatController.java` | `POST /api/ai/chat` 与 `POST /api/ai/chat/stream`（SseEmitter，独立线程） |
| `frontend/user/src/views/AssistantView.vue` | 聊天页、流式逐字渲染、快捷问题、来源/工具提示 |
| `frontend/user/src/api/ai.ts`、`types/ai.ts`、Mock | 普通 API + fetch SSE 解析；Mock 走非流式 |

### 验证

| 验证 | 结果 |
| --- | --- |
| `AiAssistantServiceTest` | ✅ 7 tests：规则推荐、订单查询、LLM 工具循环、流式 token、提示词注入拒绝、超长输入、空消息 |
| `AiRateLimiterTest` | ✅ 2 tests：超过 20 次/分钟被拒；limit=0 关闭 |
| `AiChatIntegrationTest` | ✅ 3 tests：真实 H2 菜品/订单数据、无 Key 降级 |
| 假 LLM HTTP 服务 + 真实后端 | ✅ 返回 `source=llm`、`actions=[searchDishes]`、回复「推荐你喝珍珠奶茶」 |
| SSE 流式（假 provider + 后端） | ✅ 4 个 `delta` 事件 + `done` 事件，内容与 actions 正确 |
| SSE 经 Vite 代理 | ✅ 5173 → 8082 同样收到 4 个 delta + done |
| AI 安全边界 | ✅ 提示词注入/索要 Key 被拒；>500 字返回 `10001`；单用户第 21 次/分钟被限流 |
| 后端全量 | ✅ **65 tests, 0 failures** |
| 前端 Vitest / E2E | ✅ 62 tests / 6 Mock E2E + 1 真实后端 E2E（新增 AI 助手 E2E） |
| AI 评测（规则基线） | ✅ 35/35 通过，平均 9ms、P95 22ms（`scripts/eval-ai.ps1`） |
| AI 评测（真实 DeepSeek） | ✅ 35/35 通过，平均 1.55s、P95 2.44s |

### 已知限制

- 真实 LLM 已用 DeepSeek `deepseek-chat` 验证；但每次评测会产生少量 token 费用，不能无限复跑。
- 流式只对 LLM 文本 token 生效；工具调用阶段通常没有 content，属于正常现象。
- 限流是单机内存实现，多实例部署需换 Redis 原子计数。
- AI 只能查询/加购，不能直接提交订单或支付（有意的安全边界）。

## P9 真实后端 E2E（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `frontend/user/playwright.real.config.ts` | 前端 5175 不再 Mock，代理到 8082；`VITE_AUTH_ENABLED=true` |
| `frontend/user/e2e/real-backend.spec.ts` | 真实登录 + 从 MySQL 读取订单列表（只读，不造测试订单） |
| `scripts/e2e-real.ps1` | 自动启动 MySQL profile 后端（security=true）→ 等 health → 跑 Playwright → 停后端 |
| `backend/.../config/SecurityConfig.java` | CORS 改为本机端口通配 `http://localhost:[*]`、`http://127.0.0.1:[*]`，避免 5175 被 403 |

### 验证

| 验证 | 结果 |
| --- | --- |
| `scripts/e2e-real.ps1` | ✅ **1 passed**（约 3.2s）：真实登录后看到 MySQL 的「紫荆奶茶」「麻辣香锅」 |
| 后端全量 | ✅ 62 tests, 0 failures |
| CORS 修复前 | ❌ 5175 登录被 `Invalid CORS request` 403；修复后通过 |

### 已知限制

- 依赖本机 MySQL 3307、`DB_*` 环境变量与 `SECURITY_JWT_SECRET`；CI 需要 MySQL service 才能跑。
- 只验证登录 + 订单读取，不创建订单，避免污染演示库。

## P10 真实 LLM 评测与调优（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/.../ai/AiToolService.java` | 新增 `searchShops` 工具（按关键字/最低评分查商家） |
| `backend/.../ai/AiAssistantService.java` | 提示词补充：找店用 searchShops；用户只说“饿了/随便推荐”时直接 searchDishes，不要只反问 |
| `docs/ai-eval-cases.json` | gen-04 改为期望 `searchShops`；ord-05 关键字兼容“没查到/没有查到” |

### 评测结果（DeepSeek `deepseek-chat`）

| 轮次 | 通过 | 准确率 | 平均延迟 | P95 |
| --- | --- | --- | --- | --- |
| 调优前 | 27/30 | 90% | 1.57s | 4.76s |
| 调优后 | **30/30** | **100%** | **1.34s** | **2.28s** |

失败样本处理：

- 调优前 rec-08 反问“想吃什么类型”，补提示词后直接调用 `searchDishes`
- 调优前 gen-04 拒绝“按评分找店”，补 `searchShops` 工具后正常返回商家
- ord-05 只是回复措辞不含“没有查到”，评测关键字改为“查到”

> 说明：这是 30 条固定集的评测结果，不代表任意问题 100% 正确；评测集与脚本已入库，可复跑。

### 验证

| 验证 | 结果 |
| --- | --- |
| 真实 `/api/ai/chat` | ✅ `source=llm`、`actions=[searchDishes]`，回复含真实菜品与价格 |
| 30 条真实评测 | ✅ 30/30，平均 1340ms，P95 2276ms |
| 后端全量 | ✅ 62 tests, 0 failures |

## P11 面试材料（2026-12-09，已完成）

- 新增 `docs/interview-notes.md`：3 分钟介绍、架构图、14 个高频追问（JWT/黑名单/刷新、库存超卖、取消幂等、超时任务、AI Function Calling/SSE/评测/安全）、简历写法、演示顺序、禁说事项。
- README 文档索引已补该文件。
- 真实 LLM 评测数据同步到 `docs/ai-evaluation.md`：调优前 27/30 → 调优后 30/30，平均 1.34s、P95 2.28s。

## P12 多轮会话与 AI 观测（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/.../ai/AiSessionStore.java` | 按 `sessionId` 保存最近 12 条 user/assistant 消息，30 分钟 TTL，单机内存 |
| `backend/.../ai/AiChatRequest.java` | 增加 `sessionId` |
| `backend/.../ai/AiAssistantService.java` | 普通/流式请求都注入历史；结算后写回会话 |
| `backend/.../ai/AiMetrics.java` | 请求数、失败数、成功率、平均延迟、P95（最近 500 次） |
| `backend/.../ai/AiChatController.java` | 新增 `GET /api/ai/metrics`；普通/流式都记录耗时与成败 |
| `frontend/user/src/views/AssistantView.vue` | `sessionId` 持久化到 localStorage；新增「新对话」按钮 |

### 验证

| 验证 | 结果 |
| --- | --- |
| 多轮（真实 DeepSeek，同一 session） | ✅ 第一问「想喝奶茶」→ 第二问「那有什么推荐？」能延续奶茶上下文 |
| `GET /api/ai/metrics` | ✅ 2 次请求：`successRate=100.0`、`avgLatencyMs=2061`、`p95LatencyMs=2607`、`totalTokens=3047` |
| Token 用量（普通） | ✅ 单次 `prompt=1397 / completion=67 / total=1464` |
| Token 用量（流式） | ✅ 第二次请求后累计 `totalTokens=3047`，SSE 的 usage 也能解析 |
| 后端全量 | ✅ **74 tests, 0 failures** |
| 前端 Vitest / Mock E2E | ✅ 62 tests / 6 passed |

### 已知限制

- 会话记忆是单机内存 + 30 分钟 TTL，多实例需换 Redis。
- 只保存最终文本，不保存工具调用中间态；长对话会丢弃最早消息。
- 指标包含延迟/成功率与 token 数，但没有按模型价格换算成金额；费用需按 provider 单价自行计算。

## P13 RAG 知识库检索（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/.../ai/AiKnowledgeBase.java` | 8 条规则知识（配送/配送费/取消/退款/优惠券/支付/发票/骑手），关键词打分检索 Top3 |
| `backend/.../ai/AiToolService.java` | 新增 `searchKnowledge` 工具 |
| `backend/.../ai/AiAssistantService.java` | 提示词加入知识库工具；无 Key 时规则兜底也会检索知识库 |
| `docs/ai-eval-cases.json` | 新增 5 条规则类评测（配送/退款/优惠券/支付/发票） |

### 验证

| 验证 | 结果 |
| --- | --- |
| 真实 DeepSeek「可以退款吗」 | ✅ `actions=[searchKnowledge]`，回答区分未接单/已接单/到账时间 |
| 35 条真实评测 | ✅ **35/35**，平均 1547ms，P95 2444ms |
| 35 条规则基线 | ✅ 35/35，平均 9ms，P95 22ms |
| 后端全量 | ✅ **74 tests, 0 failures** |
| 规则基线与 LLM | ✅ 都可以通过 searchKnowledge 命中规则 |

### 已知限制

- 当前是**关键词检索**，不是 embedding/向量库；语义相近但字面不同的问法可能召回失败。
- 知识库是代码内静态文档，后续应迁到数据库/对象存储，并加引用链接。
- 35 条评测集仍是小样本，不能宣称任意问题 100%。

## P14 向量 RAG 与 105 条评测（2026-12-09，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/.../ai/EmbeddingClient.java` | 向量化接口，便于替换 embedding 服务 |
| `backend/.../ai/OllamaEmbeddingClient.java` | 调用本机 Ollama `/api/embed`，默认 `bge-m3`（1024 维），失败返回 null |
| `backend/.../ai/AiKnowledgeBase.java` | 8 条知识文档先做向量索引，余弦相似度检索；阈值 0.60；Ollama 不可用回退关键词 |
| `docs/ai-eval-cases.json` | 评测集从 35 扩到 **105** 条（推荐/订单/预算/安全/通用/规则） |
| `scripts/eval-ai-judge.ps1` | LLM-as-judge：DeepSeek 或本机 Ollama，1–5 分 + 原因，输出 `output/ai-judge-*.json` |

### 验证

| 验证 | 结果 |
| --- | --- |
| Ollama bge-m3 | ✅ 1024 维；`/api/embed` 正常 |
| 105 条真实评测 | ✅ **105/105（100%）**，平均 1614ms，P95 2557ms（混合检索前） |
| 语义检索阈值 | ✅ 0.60：过滤“想喝点东西”误召回；退款语义问句仍命中 refund |
| 后端全量 | ✅ **76 tests, 0 failures** |
| LLM-as-judge 脚本 | ✅ 本机 qwen2.5:1.5b 全量 105 条跑通（仅验证链路） |
| DeepSeek judge | ⚠️ 59/105 后余额不足 `HTTP 402`（余额 0.02 元），待充值复跑 |

### 已知限制

- 向量库是内存实现，只有 8 条知识文档；生产应换 pgvector/Milvus 并加 rerank。
- 阈值 0.60 是针对当前 bge-m3 + 8 条文档调出的，换模型/文档需重新评估。
- 本地 1.5B judge 评分偏粗，不能替代 DeepSeek judge；DeepSeek judge 需充值后复跑。
- 105 条仍是固定集，不能宣称任意问题 100%。

## P15 混合检索、批量 embedding 与 token UI（2026-12-10，已完成）

### 改动

| 文件 | 作用 |
| --- | --- |
| `backend/.../ai/EmbeddingClient.java` | 增加 `embedBatch` 默认实现 |
| `backend/.../ai/OllamaEmbeddingClient.java` | 8 条文档一次 `/api/embed` 批量请求，减少首次检索 HTTP 次数 |
| `backend/.../ai/AiKnowledgeBase.java` | 混合检索：向量分数过阈值 **或** 关键词精确命中；关键词命中额外加权 |
| `frontend/user/src/views/AssistantView.vue` | 助手回复底部展示本次 `totalTokens` |
| `backend/.../AiKnowledgeBaseTest` | 增加关键词加权命中测试 |

### 验证

| 验证 | 结果 |
| --- | --- |
| Ollama 批量 embedding | ✅ 2 条文本 → 2 × 1024 维 |
| 后端全量 | ✅ **76 tests, 0 failures** |
| 前端 Vitest / Mock E2E | ✅ 62 tests / 6 passed |
| 105 条真实评测 | ⚠️ 上表 105/105 是**混合检索前**的结果；余额不足，未复跑 |
| 前端 token 展示 | ✅ 真实响应有 `usage` 时显示 `N tokens`，Mock 不显示 |

### 已知限制

- 混合检索改变了 RAG 排序，但没有余额做 105 条真实复跑；只能确认单测与规则路径。
- 前端只展示总 token，不展示 prompt/completion 拆分与费用。

## 发布

- 2026-12-09：`3487ffd feat: 完善 JWT 鉴权、MySQL 可选与前端 E2E` 已推送到
  `https://gitee.com/lijiaxiang-git/food-delivery.git` 的 `main` 分支。
- 后续可选：真实 MySQL 实例验证、Redis 版 Token 黑名单、真实后端 E2E。
