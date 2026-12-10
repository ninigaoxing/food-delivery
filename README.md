# 校园外卖系统

参考「饿了么」业务形态实现的校园外卖平台，规划覆盖**用户下单、商家接单出餐、平台后台管理**三端闭环，适配校园内食堂 / 周边商户的点餐、配送场景。

## 当前进度

| 模块 | 状态 | 说明 |
| --- | --- | --- |
| 用户端 `frontend/user` | ✅ 已实现 | 12 个页面（10 个业务页面 + 登录页 + AI 助手），内置 Mock 可独立运行；62 个 Vitest + 7 个 Playwright E2E（6 Mock + 1 真实后端） |
| 接口契约 `docs/api-contract.md` | ✅ 已定义 | 前后端唯一事实来源，含 20+ 接口、错误码分段 |
| 后端 `backend/` | ✅ 已实现 | Spring Boot 4.1.1 + Java 21：9 个 Controller（7 业务 + 认证 + AI）、13 个 JPA 实体、36 个接口、76 个 JUnit 测试；H2 默认，JWT 登录/登出/刷新已接入，见 `openspec/changes/implement-backend/` |
| 商家端 `frontend/merchant` | ⏳ 未开始 | — |
| 管理端 `frontend/manage` | ⏳ 未开始 | — |

## 功能概览

### 用户端（frontend/user）— 已实现

- 首页：搜索、分类快捷入口、活动 Banner、限时优惠（倒计时）、推荐商家排序
- 分类页：分类 / 评分 / 配送费 / 优惠筛选，商家列表与结果统计
- 商家详情点餐页：三栏（菜品分类 + 菜品列表 + 本店购物车）、滚动联动、加购步进、跨商家冲突确认、起送价校验
- 购物车页：商品表格、数量增删、失效菜品提示、可用优惠券、刷新后保持
- 确认订单页：地址选择 / 新增、配送时间、备注（50 字）、优惠券、支付方式、金额明细、防重复提交
- 支付结果页：成功 / 失败 / 处理中三态
- 订单列表页：状态 Tab（全部 / 进行中 / 已完成 / 已取消）、按状态操作（支付、取消、确认收货、再来一单、删除）
- 订单详情页：状态卡片、配送时间轴、骑手卡片、商品与金额明细、售后入口
- 个人中心页：用户信息、数据概览、常用功能
- 收货地址管理页：列表、新增 / 编辑、设为默认、删除
- 登录页：账号密码登录、Token 持久化、401 自动跳转（`VITE_AUTH_ENABLED` 控制，默认关闭免登录联调）

> 原型中的图片位均为占位块，未使用外链图片。

### 商家端（frontend/merchant）— 规划中

- 店铺信息维护：营业时间、公告、营业状态（打烊 / 接单）
- 菜品管理：分类、上下架、库存、规格与价格
- 订单处理：接单 / 拒单、出餐、呼叫配送
- 经营数据：营业额、订单量、热销菜品统计

### 管理端（frontend/manage）— 规划中

- 用户、商家、骑手的账号与权限管理
- 商家入驻审核、资质审查、违规下架
- 全平台订单监控、投诉与退款处理
- 平台配置：配送费规则、优惠券活动、系统公告

### 后端服务（backend）— 已实现

- 统一 RESTful API（`Result<T>`，`code=0` 成功），36 个接口覆盖分类、商家、菜品、活动、购物车、优惠券、地址、订单、用户、认证与 AI 助手
- JWT 登录：`POST /api/auth/login` 账号密码 + BCrypt 校验，签发无状态 Token；登出用内存黑名单使旧 Token 立即失效，`/api/auth/refresh` 支持旧 Token 换新；`security.enabled` 总开关保留，关闭时用固定用户联调
- 订单状态机：下单（待支付）→ 支付（待接单）→ 接单/配送 → 完成，支付、取消、确认收货均校验当前状态，非法流转返回 `40002`
- 库存与超时：下单原子扣减库存、取消/超时回补；`PENDING_PAY` 超过 15 分钟自动取消（定时任务扫描，条件更新保证幂等）
- AI 点餐助手：`POST /api/ai/chat`（普通）与 `/api/ai/chat/stream`（SSE），支持 `sessionId` 多轮记忆、`/api/ai/metrics` 延迟/成功率/token 观测；Function Calling 调菜品/商家/订单/购物车，`searchKnowledge` 用 Ollama bge-m3 向量检索配送/退款/优惠券规则；未配置 `AI_API_KEY` 时自动降级规则助手
- AI 安全边界：输入 ≤ 500 字；提示词注入/密钥索取直接拒绝；每用户 60 秒最多 20 次
- AI 评测：105 条固定用例；真实 DeepSeek 105/105，平均 1.61s、P95 2.56s，详见 `docs/ai-evaluation.md`
- 统一响应格式、参数校验、全局异常处理；金额一律以「分」为单位的整数传输，时间统一 `yyyy-MM-dd HH:mm:ss`
- 数据层：H2 文件库 + Spring Data JPA，种子数据与前端 Mock 同源

## 技术栈

| 层级 | 选型 |
| --- | --- |
| 前端（已实现） | Vue 3 + Vite + TypeScript（严格模式）+ Vue Router + Pinia |
| 前端 UI | Element Plus（表单 / 弹窗 / 表格 / 提示，sass 主题变量覆盖）+ Tailwind CSS v4（CSS-first 设计令牌） |
| 前端状态持久化 | pinia-plugin-persistedstate |
| 前端请求 | Axios（统一拦截 + `Result` 解包 + 内置 Mock 适配器） |
| 前端测试 | Vitest（62 个用例）+ Playwright E2E（7 个场景，含真实 MySQL 后端）+ ESLint / Prettier / Stylelint / vue-tsc |
| 后端（已实现） | Spring Boot 4.1.1 + Java 21 + Maven Wrapper；Spring Web / Validation / Data JPA / Security / Actuator；JJWT 0.12.6；H2 2.4（文件模式） |
| 后端测试 | JUnit 5（76 个用例，含鉴权、登出/刷新、订单状态机、库存与超时、AI 工具/流式/多轮/指标/混合向量知识库/安全边界）+ spring-boot-starter-test |
| AI 助手 | OpenAI 兼容 Chat Completions + Function Calling（默认 DeepSeek）；SSE 流式输出；Key 只在后端环境变量，无 Key 时规则兜底 |
| 数据库 | H2 默认（零配置）；MySQL 可选，已内置 `mysql-connector-j`、`mysql` profile 与 MySQL 建表/种子脚本 |
| 包管理 | pnpm（前端 `frontend/user`）；Maven Wrapper（后端 `backend/mvnw.cmd`） |

## 目录结构

```
waimai/
├── frontend/
│   └── user/               # ✅ 用户端（Vue 3 + Vite）
│       ├── src/
│       │   ├── api/        # 接口层（按领域封装，返回解包后的 data）
│       │   ├── components/ # 公共组件（导航、商家卡片、步进器、空状态、骨架屏…）
│       │   ├── layouts/    # 默认布局
│       │   ├── mock/       # Mock 数据与适配器（VITE_USE_MOCK=true 生效）
│       │   ├── router/     # 路由表与可开关鉴权守卫
│       │   ├── stores/     # Pinia：cart / user / address
│       │   ├── styles/     # tailwind.css（设计令牌）、element.scss（主题变量）
│       │   ├── types/      # 与接口契约一致的 TS 类型与错误码枚举
│       │   ├── utils/      # request / auth / money / format / order
│       │   └── views/      # 12 个页面 + 404
│       ├── .env.example
│       └── package.json
├── backend/                # ✅ 后端服务（Spring Boot 4.1.1 + Java 21）
│   ├── src/main/java/com/campus/eats/   # api / auth / security / service / repository / domain
│   └── src/main/resources/              # application*.yml、schema.sql、data.sql
├── docs/
│   ├── api-contract.md     # ✅ 接口契约（前后端唯一事实来源）
│   ├── 前端技术规范.md
│   └── 后端技术规范.md
├── openspec/               # 变更提案与规格（campus-eats-user-web）
└── .gitignore
```

## 快速开始

### 环境要求

- Node.js >= 24（用户端 `frontend/user/.nvmrc` 已锁定；低于该版本 pnpm 会告警但不阻断）
- 包管理器：pnpm
- 后端：JDK 21+；Maven 无需单独安装，使用仓库自带的 Maven Wrapper（`backend/mvnw.cmd`）

### 用户端（可立即运行，无需后端）

```bash
cd frontend/user
pnpm install
pnpm dev          # 默认 http://localhost:5173，使用内置 Mock
```

其他命令：

```bash
pnpm build        # 生产构建
pnpm typecheck    # vue-tsc 类型检查
pnpm lint         # ESLint
pnpm stylelint    # 样式检查
pnpm test         # Vitest 单测
pnpm test:e2e     # Playwright E2E（Mock + 登录开关，使用本机 Edge）
# 真实后端 E2E（需本机 MySQL 3307 与 DB_* 环境变量）：
# powershell -File scripts/e2e-real.ps1
```

### 切到真实后端

```bash
# frontend/user/.env.development
VITE_USE_MOCK=false
VITE_API_BASE_URL=/api
# 需要登录时再打开；同时把后端 security.enabled 改为 true
VITE_AUTH_ENABLED=true
```

浏览器请求由 Vite 代理转发到 `http://localhost:8080`（后端端口可在 `vite.config.ts` 调整），**业务代码无需改动**。
前端 `VITE_AUTH_ENABLED` 与后端 `security.enabled` 需配套：都为 `false` 时免登录联调；都为 `true` 时访问任意页面先跳 `/login`，登录后请求自动携带 `Authorization: Bearer <token>`，收到 401 会清 Token 并回到登录页。

### 后端（默认 H2，开箱即用）

```bash
cd backend
.\mvnw.cmd spring-boot:run        # Windows
# ./mvnw spring-boot:run          # macOS / Linux
```

- 默认端口 `8080`，dev profile 使用 H2 文件库 `backend/data/campus-eats`（已被 `.gitignore` 忽略，重启数据保留）。
- 演示账号：`13800138000` / `123456`（仅种子数据，生产务必替换）。
- dev profile 默认 `security.enabled=false`（固定用户 `bootstrap-user-id=1`）；把 `application-dev.yml` 里改为 `true` 即可验证 JWT 鉴权：未登录访问 `/api/orders` 返回 401 + `20001`，Token 过期返回 401 + `20002`。
- 开启鉴权（`security.enabled=true`）时必须提供 `SECURITY_JWT_SECRET`（至少 32 字节），否则启动失败；本地 dev 关闭鉴权，会自动生成临时随机密钥（重启后登录态失效）。PowerShell 示例：`$env:SECURITY_JWT_SECRET = '<32位以上随机字符串>'`。
- AI 助手：设置 `AI_API_KEY`（OpenAI 兼容接口，默认 DeepSeek）后启用真实 LLM；可用 `AI_BASE_URL` / `AI_MODEL` 覆盖。不配置时自动降级为规则推荐/订单查询，前端不接触 Key。
- 测试：`.\mvnw.cmd test`，当前 **76 个 JUnit 用例**全部通过（含鉴权、登出/刷新、订单状态机、库存与超时、AI 工具/流式/多轮/指标/混合向量知识库/安全边界）。
- CI：仓库根目录执行 `powershell -ExecutionPolicy Bypass -File scripts/ci.ps1`，会跑后端测试 + 前端 test/typecheck/build。
- MySQL 可选（已内置）：先创建数据库 `campus_eats`，设置环境变量 `DB_USERNAME` / `DB_PASSWORD`，然后 `.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mysql`。`application-mysql.yml` 会自动执行 `schema-mysql.sql` + `data-mysql.sql`；该 profile 默认关闭鉴权，生产请加 `--security.enabled=true`。
- 已在本地 MySQL 8.0.29 实例完成建库、种子数据、登录与订单读写验证（本机使用独立的 3307 端口，连接信息通过 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` 环境变量注入）。
- 端口被占用时：后端可用 `SERVER_PORT=8082` 覆盖，前端对应设置 `VITE_PROXY_TARGET=http://localhost:8082` 后再 `pnpm dev`。

## 开发约定

- **接口契约先行**：`docs/api-contract.md` 是唯一事实来源；前端 `src/types`、`src/mock` 与之同源派生，契约变更后三者同批更新。
- **分支**：`main` 保持稳定可运行；`develop` 为集成分支；功能分支使用 `feat/xxx`、`fix/xxx`、`docs/xxx`。
- **提交信息**：`<type>: <描述>`，如 `feat: 新增购物车结算接口`、`fix: 修复订单状态回退`。
- **环境变量**：只提交 `.env.example`，真实 `.env` 已被 `.gitignore` 忽略，禁止提交密钥与数据库口令。
- **金额与时间**：金额用整数「分」计算与传输，仅在渲染时格式化；时间统一 `yyyy-MM-dd HH:mm:ss`。
- **UI 分工**：Element Plus 负责交互组件，Tailwind 负责布局与原子样式，禁止用 Tailwind 覆盖组件内部样式。
- **变更管理**：较大改动先走 `openspec` 提案（`proposal → specs → design → tasks`），实现完成后归档到 `openspec/changes/archive/`，详见下文「OpenSpec 工作流」一节。

## OpenSpec 工作流

较大改动按 `proposal → specs → design → tasks` 落地到 `openspec/changes/<name>/`，由实现阶段通过 `opsx:apply` 推进，完成后归档到 `openspec/changes/archive/`。

```bash
# 查看活跃变更
openspec list

# 规划一个新变更（生成 proposal / specs / design / tasks 骨架）
openspec new change "<name>"

# 查看实现进度
openspec status --change "<name>"

# 推进任务实现（完成一个后，对应任务框从 `- [ ]` 变为 `- [x]`，由 `/opsx:apply` 引导并更新）
# 实现完成后归档
openspec archive "<name>"
```

当前活跃变更：

| 变更 | 状态 | 用途 |
| --- | --- | --- |
| `openspec/changes/implement-backend/` | 代码已实现，待补齐任务勾选并归档 | 后端工程：JDK 21 + Spring Boot 4.1.1 + H2 + JPA + JWT + Spring Security；46 个实现任务，详见 `tasks.md` |

已归档变更：

| 变更 | 状态 | 用途 |
| --- | --- | --- |
| `openspec/changes/archive/2026-10-13-campus-eats-user-web/` | 已交付 | 用户端 10 个页面、接口契约与 Mock 数据 |

## 文档

- `docs/api-contract.md`：接口契约（统一响应体、分页、错误码、接口清单）
- `docs/ai-evaluation.md`：AI 助手评测方法、真实 DeepSeek 结果与限制
- `docs/interview-notes.md`：项目介绍、面试问答、简历写法与演示顺序
- `docs/前端技术规范.md`、`docs/后端技术规范.md`：两端技术选型与编码规范
- `frontend/user/README.md`：用户端工程说明（命令、目录、环境变量、支付三态演示）
- `openspec/changes/archive/2026-10-13-campus-eats-user-web/`：用户端本次变更的提案、规格与任务清单
