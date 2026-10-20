# Tasks

## 1. 工程脚手架

- [x] 1.1 在 `backend/` 下生成 Maven 工程骨架（`pom.xml`、`mvnw`、`mvnw.cmd`、`.mvn/`），验证 `mvn -v` 输出 Java 21 + Maven ≥ 3.8
- [x] 1.2 配置 `pom.xml` 依赖（Spring Boot 4.1.1 parent、Spring Web/Validation/Security/Data JPA、H2、MySQL Driver scope=runtime 仅备兼容、SpringDoc OpenAPI、Lombok、MapStruct、HikariCP、JUnit 5），验证 `mvn dependency:tree | grep spring-boot` 单一版本且无冲突
- [x] 1.3 写入 `Application.java`（`@SpringBootApplication`、`@EnableJpaAuditing`、包 `com.campus.eats`），验证 `mvn spring-boot:run` 出现 Spring 横幅且无 profile 报错即停
- [ ] 1.4 创建多环境 yml（`application.yml` 公共 + dev/test/prod），验证 `mvn spring-boot:run -Dspring-boot.run.profiles=dev` 启动并通过 `/actuator/health`（若启用）返回 UP；否则通过日志确认 profile 切到 `dev`

## 2. 基础设施层（common / config / exception / constant）

- [ ] 2.1 实现 `common/Result.java`（`code / message / data`，含 `ok()`/`fail()`/`of(T)`、分页构造），验证单元测试 `ResultTest` 覆盖成功 / 失败 / 分页 3 路径
- [ ] 2.2 实现 `constant/ErrorCode.java`（契约 §1.2 全部分段），验证 IDE / 单测 `ErrorCodeTest` 列出全部码且与契约文档一一对应
- [ ] 2.3 实现 `exception/BizException.java` 与 `GlobalExceptionHandler`（处理 `BizException` / `MethodArgumentNotValidException` / `NoResourceFoundException` / `Exception` 四层），验证单元测试断言 `code`/`message` 字段与错误码枚举一一对应
- [ ] 2.4 实现 `entity/BaseEntity`（`id`/`createTime`/`updateTime`/`deleted` + `@SQLDelete + @SQLRestriction("deleted = 0")`）与 JPA 审计 `@EnableJpaAuditing` 已在主类开启，验证 `MetaDataIntegrityTest` 单测建 / 改一个实体断言 4 字段自动维护
- [ ] 2.5 实现 `common/PageResult<T>` 与 `repository/BaseRepository<T>`（统一封装 `Pageable → pageNum/pageSize`、软删除隐式条件），验证 `BaseRepositoryTest` 单测断言分页参数转换与 `deleted=0` 过滤
- [ ] 2.6 配置 Jackson 3：注入 `tools.jackson.databind.JsonMapper`、自定义 `SimpleModule` 注册 `Long(分) → 字符串数字`、`Date → yyyy-MM-dd HH:mm:ss` 序列化，验证 `JsonMapperTest` 单测断言金额与时间字段格式与契约 §1 / §3 一致

## 3. 数据层与种子数据

- [ ] 3.1 编写 `schema.sql` 建表：CATEGORY / SHOP / DISH / PROMOTION / FLASH_SALE / COUPON / USER / ADDRESS / CART / CART_ITEM / ORDERS / ORDER_ITEM / ORDER_TIMELINE；金额一律 `BIGINT`，时间 `VARCHAR(19)`，软删除 `deleted TINYINT`，验证 `mvn spring-boot:run` 启动后 H2 控制台 `/h2-console/` 看到全部表
- [ ] 3.2 编写 `data.sql` 种子（与 `frontend/user/src/mock/data.ts` 同源）：分类 6、商家 ≥ 6、菜品 ≥ 30、优惠活动与限时优惠、用户（含 `testuser` 密码 BCrypt 密文）、地址 ≥ 3、空购物车、空订单，验证 `mvn test -Dtest=SeedDataTest` 通过固定 id 断言
- [ ] 3.3 配置 `spring.sql.init.mode=always` + `spring.jpa.hibernate.ddl-auto=none`（数据模型用 SQL 脚本集中维护），验证 `mvn spring-boot:run` 启动后第二次启动不重建表 / 不重复 INSERT（`INSERTs` 自带主键幂等）

## 4. 鉴权与会话（auth-and-session）

- [ ] 4.1 实现 `constant/SecurityConstants.java`（白名单 `auth/login`、`auth/refresh`、`/h2-console/**`、`/v3/api-docs/**`、`/swagger-ui/**`、`/swagger-ui.html`、`/actuator/health`），验证 `SecurityConstantsTest` 单测覆盖列表
- [ ] 4.2 实现 `security/JwtUtils.java`（签发、解析、过期判断、refresh 行为），验证 `JwtUtilsTest` 覆盖签发 / 过期 / 篡改 / 注销后 4 路径
- [ ] 4.3 实现 `security/JwtAuthenticationFilter` 与 `security/SecurityConfig`（无状态、CORS、`X-Frame-Options SAMEORIGIN`、`/api/auth/login` 公开、`security.enabled=false` 全 `permitAll`），验证 `SecurityConfigTest` 用 `MockMvc` 断言开关切换行为
- [ ] 4.4 实现 `security/UserDetailsServiceImpl`、`security/SecurityToggle`（读 `security.enabled`）、`security/BootstrapUser`（开关关时的固定身份），验证 `SecurityBootstrapTest` 断言 `false` 时不读 DB 也能访问受保护接口
- [ ] 4.5 实现 `auth/AuthController` 三接口：`POST /api/auth/login`、`POST /api/auth/logout`、`POST /api/auth/refresh`，验证 `AuthControllerTest` 用 `MockMvc` 覆盖成功 / 密码错误 / 缺失参数 / Token 续期 / 注销复用 5 路径
- [ ] 4.6 实现 `auth/AuthService` 中登出 token 黑名单（`LogoutService` + token-set 或保留 TokenClaims 短期黑名单存储；本变更用内存 `ConcurrentHashMap`+TTL 简化），验证 `LogoutTokenBlacklistTest` 断言已登出 token 在 TTL 内被拒绝、TTL 后可重新发放登录

## 5. 用户与收货地址

- [ ] 5.1 实现 `user/User`、`user/UserProfile`、`user/UserOverview`，验证 `UserRepositoryTest` 单测断言登录态读取与概览聚合
- [ ] 5.2 实现 `user/UserController`：`GET /api/users/me`、`GET /api/users/me/overview`（已登录用户强制注入 userId；`security.enabled=false` 时用 BootstrapUser），验证 `UserControllerTest` 用 `MockMvc` 覆盖登录 / 匿名 / 注销后复用 3 路径
- [ ] 5.3 实现 `address/Address` 与 `address/AddressController`：5 接口 + 「设默认」原子化（repository 一次性清默认再置新默认），验证 `AddressControllerTest` 覆盖列表 / 新增 / 编辑 / 删除 / 设默认 5 路径

## 6. 商家与菜品

- [ ] 6.1 实现 `shop/Category`、`shop/Shop`、`shop/Dish`、`shop/ShopRepository`、`shop/DishRepository`，验证 `ShopQuerySpecTest` 用 Specification 覆盖 `keyword/categoryId/sort/minRating/maxDeliveryFeeFen/hasPromotion` 6 条件组合与分页
- [ ] 6.2 实现 `shop/ShopService`（状态判定 / 营业时间过滤）与 `shop/ShopController`：`GET /api/categories`、`GET /api/shops`、`GET /api/shops/{id}`、`GET /api/shops/{id}/dishes`、`GET /api/search/hot`，验证 `ShopControllerTest` 用 `MockMvc` 覆盖 5 接口 + 关闭 / 营业过滤 2 路径
- [ ] 6.3 实现 `promotion/Promotion`、`promotion/FlashSale`，`PromotionService` 的 `claim` 接口处理 `id + userId` 防重复领取（用户已有 → `40003` 或新增鉴权码，按契约复用），验证 `PromotionControllerTest` 覆盖 banner / flashSale / claim 3 路径

## 7. 优惠券

- [ ] 7.1 实现 `coupon/Coupon` 与 `coupon/CouponRepository`（按 `shopId + amountFen` 计算 `available + gapFen`），验证 `CouponRepositoryTest` 覆盖三态过滤（可用 / 不可用 / 过期）
- [ ] 7.2 实现 `coupon/CouponService` 与 `coupon/CouponController`：`GET /api/coupons/available`（入参 `shopId`/`amountFen` 返回带 `gapFen`）、`POST /api/coupons/{id}/claim`，验证 `CouponControllerTest` 覆盖两种入参组合

## 8. 购物车

- [ ] 8.1 实现 `cart/Cart` 与 `cart/CartItem`（按 `userId` 唯一，关联 `shopId`），验证 `CartRepositoryTest` 断言按用户唯一定位
- [ ] 8.2 实现 `cart/CartService` 加购 / 改量 / 移除 / 清空，跨商家加购抛 `30003`，菜品下架 / 调价返回 `CartItem.available=false`，验证 `CartServiceTest` 覆盖跨商家 / 同店 / 改量为 0 / 下架 4 路径
- [ ] 8.3 实现 `cart/CartController` 5 接口，验证 `CartControllerTest` 用 `MockMvc` 覆盖加购 / 改量 / 删除 / 清空 4 路径，跨商家预期 `code=30003`

## 9. 订单

- [ ] 9.1 实现 `order/Order`、`order/OrderItem`、`order/OrderTimelineNode`，状态字段 `OrderStatus` 6 枚举，验证 `OrderStatusTest` 覆盖状态机所有合法转换与非法转换拒绝
- [ ] 9.2 实现 `order/OrderService` 预结算与提交：`preview`/`submit` 计算 `goodsAmountFen / deliveryFeeFen / discountFen / payAmountFen`、`goodsAmountFen >= minOrderAmountFen` → 抛 `30005`、`cartItem.quantity <= dish.stock` → 抛 `30006`、事务内重读状态防并发，验证 `OrderServiceTest` 覆盖门槛 / 库存 / 跨商家 / 优惠券生效 4 路径
- [ ] 9.3 实现 `order/OrderController` 8 接口（preview / submit / pay / list / get / cancel / confirm / delete），验证 `OrderControllerTest` 用 `MockMvc` 覆盖全接口
- [ ] 9.4 实现 `order/PayService` 三态：70/15/15 → SUCCESS / FAILED / PROCESSING；PROCESSING 由 `@Scheduled`（或简单 `ExecutorService`）在 5–30s 内推进至终态，验证 `PayServiceTest` 用时钟插桩固定 PROCESSING 时长与推进幂等
- [ ] 9.5 实现订单列表 status 入参 → JPA `Specification` 映射（ALL / ONGOING / COMPLETED / CANCELED），验证 `OrderListSpecTest` 覆盖 4 状态切片 + 空页

## 10. 横切与可调试性

- [ ] 10.1 配置 `H2ConsoleConfig` 手动注册 `JakartaWebServlet` 映射 `/h2-console/*`、`@GetMapping("/h2-console")` 重定向到带斜杠版本；`pom.xml` H2 依赖不写 `runtime` scope，验证 `H2ConsoleTest` 集成测断言 `/h2-console/` 能拿到 HTML、`/h2-console` 302 到 `/h2-console/`
- [ ] 10.2 `application-dev.yml` 写入 `server.servlet.session.tracking-modes: cookie,url` + H2 控制台数据源 URL 与启动应用共享 `;AUTO_SERVER=TRUE`，验证 `H2ConsoleAutoSessionTest` 用浏览器逐步路径或 `MockMvc` 模拟重定向后续不带 cookie 也能拿到会话
- [ ] 10.3 `application.yml` 启用 SpringDoc，dev profile 暴露 `/v3/api-docs`、`/swagger-ui.html`、`/swagger-ui/**`，验证 `SwaggerUiAvailableTest` 断言 dev 开启 / prod 404
- [ ] 10.4 CORS `CorsConfig` 显式放行 `http(s)://localhost:5173` 与 `http(s)://127.0.0.1:5173`、允许 `Authorization`、`Content-Type` 头与 `GET/POST/PUT/DELETE`，验证 `CorsConfigTest` preflight 期望通过
- [ ] 10.5 Spring Security `SecurityConfig` 显式设置 `X-Frame-Options: SAMEORIGIN`，验证 `SecurityConfigFrameHeaderTest` 断言响应头存在且为 SAMEORIGIN

## 11. 联调与可交付文档

- [ ] 11.1 补全 `docs/api-contract.md` §2.9 鉴权三接口（`/api/auth/login`、`/api/auth/logout`、`/api/auth/refresh`），并在 §1 鉴权段更新「security.enabled=false 行为」与「登录态失效」描述，验证 PR diff 仅触及契约文档
- [ ] 11.2 前端 `frontend/user/src/types/error-code.ts` 与 `ErrorCode.java` 双向核对测试 `ErrorCodeParityTest`（后端）通过 `mvn test`，验证枚举项一对一
- [ ] 11.3 写 `backend/README.md` 章节：环境（JDK 21、Maven 3.8+、H2 文件库位置）、启动命令（`mvn spring-boot:run -Dspring-boot.run.profiles=dev`）、构建（`mvn package`）、测试（`mvn test`）、接口文档（Swagger URL）、目录结构、环境变量表（`security.enabled`、`SPRING_PROFILES_ACTIVE`）、八节坑位排错要点（H2 控制台、AUTO_SERVER、Jackson 3、X-Frame-Options、URL 会话、登录账号 sa / JDBC URL），验证 `README.md` 链接到 `/h2-console/` 与 `/swagger-ui.html`
- [ ] 11.4 `Dockerfile` 与 `docker-compose.yml`（可选）：基于 `eclipse-temurin:21-jre` 暴露 8080，验证 `docker compose up --build` 启动后 `curl http://localhost:8080/v3/api-docs` 拿到 JSON
- [ ] 11.5 e2e 跑通：手动或脚本启后端 + `pnpm dev` + `VITE_USE_MOCK=false`，依次跑：首页 → 分类 → 商家详情 → 加购 → 购物车 → 确认订单 → 支付结果（成功 / 失败 / 处理中三态各一次）→ 订单列表 → 订单详情 → 个人中心 → 收货地址（增 / 改 / 删 / 设默认），验证 `e2e/manual-checklist.md`（`backend/docs/`）每条用例均通过并附截图
- [ ] 11.6 在 backend 端为契约 sql 与 H2 文件库位置新增 `.gitignore`（`backend/data/`、`backend/target/`、`backend/.idea/`、`backend/*.iml`），验证 `git status backend/` 不再出现 `*.mv.db` 与 `target/`

## Workflow follow-up

- 完成上述任务并通过本变更 review 后，按项目工作流执行 `openspec archive implement-backend`（或对应归档指令），归档结果应保留在 `openspec/changes/archive/2026-10-20-implement-backend/`，并自动把 `specs/auth-and-session/spec.md` 同步到主 `openspec/specs/auth-and-session/spec.md`。
- 后续为商家端 / 管理端独立建立 OpenSpec 变更，复用本变更的 `common/Result`、`constant/ErrorCode`、`security/JwtUtils`、`security/SecurityConfig` 等基础设施层。
