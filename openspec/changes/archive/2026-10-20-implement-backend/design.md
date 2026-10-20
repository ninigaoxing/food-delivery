# Design

## Context

仓库当前状态：

- `frontend/user` 已按 `docs/api-contract.md` 实现 10 个页面，所有数据由本地 Mock 提供；将 `VITE_USE_MOCK=false` 即可切换至真实后端，业务代码无须修改。
- `backend/` 为空目录；`docs/后端技术规范.md` 已敲定 Spring Boot 4.1.1 + JDK 21 + Maven + H2SQL 文件模式 + Spring Data JPA + Spring Security + JWT + Lombok + MapStruct + SpringDoc OpenAPI + JUnit 5；同文件第八节已实测八个 Spring Boot 4.1 行为差异，作为本工程模板的强制约束。
- `openspec/specs/` 现有 6 个用户端 spec 通过契约描述系统应有行为，其中 `api-contract` 的鉴权场景已要求 `Authorization: Bearer <token>` 与 `security.enabled` 开关，但未列出登录 / 登出 / 刷新 Token 三类接口——本变更新建 `auth-and-session` 能力补齐此契约缺口。

本变更实现整套契约，不变更现有 spec 描述的行为。

## Goals / Non-Goals

**Goals:**

- 交付可一键启动的 Spring Boot 4.1.1 服务：默认 H2 文件模式 + 种子数据，启动即能给前端返回契约完整数据。
- 实现 `docs/api-contract.md` 第 2 节所有用户端接口（含 `auth-and-session` 新增 §2.9 三接口），与前端 `src/types/*` 字段一致。
- 落地 `docs/后端技术规范.md` 全部强制项：分层架构、`Result<T>`、`/api` 前缀、错误码集中、JPA 软删除、BCrypt、JPA 审计、金额分、`yyyy-MM-dd HH:mm:ss` 时间格式、多环境 yml、SQL 初始化脚本、CORS 放行前端开发地址、H2 控制台手动注册、AUTO_SERVER=TRUE、单域 X-Frame-Options、URL 会话兜底、Jackson 3 注入。
- 与前端联调：启动后端 + `VITE_USE_MOCK=false` 后，能完整跑通首页 → 加购 → 下单 → 支付结果 → 订单详情 → 个人中心。

**Non-Goals:**

- 商家端 (`frontend/merchant`) 与管理端 (`frontend/manage`) 的实体、接口、权限。
- 真实三方支付（微信 / 支付宝），继续用契约约定的 `SUCCESS|FAILED|PROCESSING` 三态模拟，按状态机推进订单。
- 真实短信 / 邮件验证码。
- WebSocket 配送实时推送、配送路径与骑手轨迹。
- 商家入驻审核、平台配置、优惠券活动创建后台。
- 跨域多服务拆分 / 微服务化 / 数据库切换。
- Redis 引入（规范列为可选，本变更不启用以保持启动零依赖）。

## Decisions

### D1. Spring Boot 4.1.1 + JDK 21 over Node (Express/NestJS) + MySQL

理由：`docs/后端技术规范.md` 已明确上述选型并就 Spring Boot 4.1 行为变化给出八节实测约束，与续作 TS 类型 / Mock 数据同源校验成本最低；Node 栈与现有 README 描述一致但缺少 Spring Data JPA 与 Spring Security + JWT 的强约束。
备选：NestJS + TypeORM + MySQL + JWT。放弃原因：与 `后端技术规范.md` 显式选型不一致、契约码表同步层多一层。

### D2. H2SQL 文件模式 + AUTO_SERVER=TRUE over H2 内存模式 / MySQL

理由：零外部依赖即可持久化；契约 sql 脚本 `schema.sql/data.sql` 由 Spring Boot 加载；`AUTO_SERVER` 允许 H2 控制台与应用同时打开同一文件。
备选：H2 内存模式。放弃原因：每次启动数据清空、无法验证种子数据一致性。
备选：MySQL。放弃原因：要求启动前先有一个 MySQL 实例、当前开发机无 docker-compose 强约束。
强制约束：URL `jdbc:h2:file:./data/campus-eats;AUTO_SERVER=TRUE`，**不得与** `DB_CLOSE_ON_EXIT` 同用（H2 2.4 禁止）。

### D3. Spring Data JPA + 软删除 over MyBatis / 物理删除

理由：规范 §三.7 强制 JPA；`@SQLDelete + @SQLRestriction("deleted = 0")` 一并启用，业务查询无须再叠加 `deleted = 0` 条件；分页统一 `Pageable` 与 `Page<T>`。
风险：`@SQLRestriction` 在 Specification 动态查询中拼接 `WHERE deleted = 0` 须避免手写 `where` 段遗留的字段表别名错位；MapStruct 与 Lombok 的编译顺序在 pom 中固定以避免 IDE 编译漂移。

### D4. Spring Security + JWT（Bearer） over Sa-Token / Session Cookie

理由：契约 §1 鉴权约定为 `Authorization: Bearer <token>`，且要求无状态，便于横向扩缩与 H2 控制台路径不冲突 Session 方案；BCrypt 实现见规范 §三.8。
备选：Sa-Token。放弃原因：与规范显式排除项冲突。
备选：Session Cookie + CSRF。放弃原因：与契约 Token 头约定不一致，前端跨域适配成本增加，且 H2 控制台与 Spring Security 默认头同时拦截，调试成本叠加。

### D5. security.enabled 总开关通过 SecurityConfig 与 OncePerRequestFilter 联动

实现：抽象一个 `SecurityToggle`（`@ConditionalOnProperty` 不采用开关切换匿名，改为在 `SecurityFilterChain` 装配阶段读取 `security.enabled`）：
- 启用：未匹配 `/api/auth/login`、`/api/auth/refresh` 的请求必须携带有效 JWT。
- 关闭：所有 `/api/**` 设 `permitAll`；匿名 `SecurityContext` 注入一个固定 `security.bootstrap-user`（`@Profile`/`@ConditionalOnProperty` 控制）。
前端切换说明在 `backend/README.md` 显式列出，避免在生产配置误关。

### D6. Domain 模块按契约域切分

包结构 `com.campus.eats.{auth, common, config, exception, security, user, shop, dish, promotion, coupon, cart, address, order}`，每个域含 `controller / service / service.impl / repository / entity / dto / vo / convert`。
理由：与契约 8 域（分类 / 商家与菜品 / 活动 / 购物车 / 优惠券 / 地址 / 订单 / 用户、+ 鉴权）一一对应，便于未来按域演进。

### D7. 错误码集中维护在 ErrorCode enum，与契约 §1.2 一致

`constant/ErrorCode.java` 同时定义 `code` 与 `message`，service 层抛 `BizException(ErrorCode.X)`，由 `GlobalExceptionHandler` 统一封装为 `Result<T>`。新增错误码必须同步文档、前端枚举、spec。

### D8. 金额一律 Long（分）、时间一律 String `yyyy-MM-dd HH:mm:ss`

字段名以 `Fen` 结尾；Entity 不暴露给前端，由 VO 包装。理由：契约 §1 与 §3 明确。Jackson 3 通过自定义 `JsonMapper` 模块实现 `createTime` 输出格式化为指定字符串。

### D9. Spring Boot 4.1 八节强制项的处理位

| 序号 | 坑位 | 处理位 |
| --- | --- | --- |
| 8.1 | H2 控制台自动配置移除 | `pom.xml` H2 不写 `<scope>runtime</scope>`；新增 `H2ConsoleConfig` 手动 `ServletRegistrationBean<JakartaWebServlet>` 映射 `/h2-console/*`；`@GetMapping("/h2-console")` 重定向到 `/h2-console/` |
| 8.2 | H2 文件独占锁 | URL 用 `;AUTO_SERVER=TRUE`，禁止 `DB_CLOSE_ON_EXIT` |
| 8.3 | URL 会话跟踪默认关 | `application-dev.yml` 写入 `server.servlet.session.tracking-modes: cookie,url` |
| 8.4 | X-Frame-Options=DENY 拦截 H2 控制台 | `SecurityConfig` 中 `headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))` |
| 8.5 | Jackson 3 默认 | 业务注入 `tools.jackson.databind.JsonMapper`；JWT 库单独保留 Jackson 2 依赖 |
| 8.6 | 控制台登录 | 默认账号 `sa`，JDBC URL 与 `application-dev.yml` 数据源 URL 保持一致 |

### D10. SpringDoc OpenAPI 启用

`/v3/api-docs` + `/swagger-ui.html` 仅在 `dev` 暴露，鉴权放行；其它环境不暴露。Knife4j 与 Spring Boot 4 兼容性待实测，规范暂未启用，避免被迫降版本。

### D11. 订单状态机用状态字段 + 守护方法而非状态模式

字段 `status` 表达状态，`OrderService#transitionTo(currentTarget, expectedSources)` 在事务内做状态合法性校验（同一时刻只有一个有效来源）。理由：状态仅 6 个、转换规则直白；引入状态模式会增加接口膨胀。

### D12. 跨商家加购 / 起送价 / 库存 三类业务码在 service 层前置校验

`CartService#addItem` 检查当前 `cart.shopId == newItem.shopId` → 抛 `30003`；`OrderService#preview/submit` 检查 `goodsAmountFen >= minOrderAmountFen` → `30005`；`OrderService#submit` 检查 `cartItem.quantity <= dish.stock` → `30006`。理由：与契约 §2.4 / §2.7 / §1.2 三处错误码一一对应，前端按码分支。

### D13. 支付接口三态以 session-per-process 随机概率生成

`POST /api/orders/{orderNo}/pay` 内置 70/15/15 概率返回 SUCCESS / FAILED / PROCESSING；订单进入 PROCESSING 时由后台（或 controller 内 `ScheduledTask`）在 5–30s 内推进至 SUCCESS 或 FAILED。前端可见状态切换；与契约按"支付结果"页签匹配。

### D14. 种子数据来源 = `frontend/user/src/mock/data.ts`

`data.sql` 与前端 Mock 复用相同字段与枚举；商家、菜品、地址、用户（默认 `testuser / 123456`，BCrypt 一次性生成密文后导入）。理由：联调所见即前端所见，切真实后端不会出现字段缺位。

## Risks / Trade-offs

- **R1** Spring Boot 4.1 行为变化多、文档不全 → 严格执行 `后端技术规范.md` 第八节（见 D9）；`H2ConsoleConfig` 单测覆盖映射路径带斜杠与不带斜杠两种请求。
- **R2** H2 升级破坏 `AUTO_SERVER` 兼容性 → 锁定 `H2 2.4.x`；运行期升级必须跑此约束清单。
- **R3** Jackson 3 与 JWT 库 Jackson 2 双 classpath 冲突 → `@Primary` 不允许，避免污染；JWT 内部用专用 `ObjectMapper`。缓解：业务/响应只用 Jackson 3。
- **R4** 软删除 + Specification 动态查询条件错位 → 用 `BaseRepository<T>` 包装 `findAll(Specification, Pageable)`，统一挂 deleted 条件；禁止手写 JPQL。
- **R5** Lombok + MapStruct + IDE 编译顺序漂移 → pom 中 `maven-compiler-plugin` 配置 `annotationProcessorPaths` 顺序：`lombok -> mapstruct-processor`，并附 `<compilerArgs><arg>-Amapstruct.defaultComponentModel=spring</arg></compilerArgs>`。
- **R6** 订单状态机推进被异常打断 → `transitionTo` 在事务内重读最新 status 二次校验，且 PROCESSING → SUCCESS/FAILED 由定时任务带 `completed flag` 避免重复推进。
- **R7** `security.enabled=false` 误开 → `application-prod.yml` 强制 `true`，启动校验；开发文档与 README 显眼标红。
- **R8** 种子数据与前端 Mock 漂移 → CI 加契约对齐检查（同一字段集合）；前期手动维护。
- **R9** 4 大业务错误码（30001/30002/30003/30004/30005/30006）与前端枚举同步风险 → CI 跑 `ErrorCodeTableTest`，枚举值与文档双向往返一次。
- **R10** H2 控制台引导 servlet 接管 DispatcherServlet 路径 → 注册时 `setLoadOnStartup(1)` 且显式 mapping `/h2-console/*`，避免被 DispatcherServlet 当静态资源 404 兜成 500。

## Migration Plan

- 前置：`docs/api-contract.md` §2.9 三接口（本次同批补齐）；JDK 21、Maven 3.8+ 已安装。
- 启动顺序：本变更落地后直接 `mvn spring-boot:run -Dspring-boot.run.profiles=dev`，浏览器访问 `http://localhost:8080/h2-console/` 校验库表与种子数据；浏览器访问 `http://localhost:8080/swagger-ui.html` 校验接口清单。
- 前端切真实后端：复制 `frontend/user/.env.example` 至 `.env.development`，写 `VITE_USE_MOCK=false`、`VITE_API_BASE_URL=/api`，重启 `pnpm dev`，按 10 页顺序跑通：首页 → 分类 → 商家详情（加购）→ 购物车 → 确认订单 → 支付结果 → 订单列表 → 订单详情 → 个人中心 → 收货地址。
- 回退：保留 `VITE_USE_MOCK=true` 即可还原完整前端自洽运行；若后端启动失败，删除 `backend/data/campus-eats.mv.db*` 即下次启动重建种子。
- 收尾：本变更落地且联调通过，schema 与 skills 不变；后续按 `frontend/merchant` / `frontend/manage` 需求新建独立 OpenSpec 变更。
