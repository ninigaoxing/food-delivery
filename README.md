# 校园外卖系统

参考「饿了么」业务形态实现的校园外卖平台，规划覆盖**用户下单、商家接单出餐、平台后台管理**三端闭环，适配校园内食堂 / 周边商户的点餐、配送场景。

## 当前进度

| 模块 | 状态 | 说明 |
| --- | --- | --- |
| 用户端 `frontend/user` | ✅ 已实现 | 10 个页面（原型：Ardot 735307207023730），内置 Mock 数据可独立运行 |
| 接口契约 `docs/api-contract.md` | ✅ 已定义 | 前后端唯一事实来源，含 20+ 接口、错误码分段 |
| 后端 `backend/` | 🟡 规划中 | 通过 OpenSpec 变更 `implement-backend` 落地：46 个任务已规划（JDK 21 + Spring Boot 4.1.1 + H2SQL + JPA + JWT + Spring Security），见 `openspec/changes/archive/2026-10-20-implement-backend/` |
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

### 后端服务（backend）— 规划中

- 统一 RESTful API（`Result<T>`，`code=0` 成功），JWT 鉴权 + 角色权限（user / merchant / admin / rider）
- 店铺、菜品、购物车、订单、支付、评价、地址等核心领域模块
- 订单状态机、库存扣减、超时未支付自动取消
- 统一响应格式、参数校验、全局异常处理与日志
- **金额一律以「分」为单位的整数传输**（字段 `xxxFen`），时间统一 `yyyy-MM-dd HH:mm:ss`

## 技术栈

| 层级 | 选型 |
| --- | --- |
| 前端（已实现） | Vue 3 + Vite + TypeScript（严格模式）+ Vue Router + Pinia |
| 前端 UI | Element Plus（表单 / 弹窗 / 表格 / 提示，sass 主题变量覆盖）+ Tailwind CSS v4（CSS-first 设计令牌） |
| 前端状态持久化 | pinia-plugin-persistedstate |
| 前端请求 | Axios（统一拦截 + `Result` 解包 + 内置 Mock 适配器） |
| 测试 | Vitest（49 个用例）+ ESLint / Prettier / Stylelint / vue-tsc |
| 后端 | Node.js（Express 或 NestJS）+ MySQL + Redis，ORM 待定 |
| 包管理 | pnpm（前端 `frontend/user`） |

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
│       │   ├── utils/      # request / money / format / order
│       │   └── views/      # 10 个页面 + 404
│       ├── .env.example
│       └── package.json
├── backend/                # ⏳ 后端服务（待实现）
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
```

### 切到真实后端

```bash
# frontend/user/.env.development
VITE_USE_MOCK=false
VITE_API_BASE_URL=/api
```

浏览器请求由 Vite 代理转发到 `http://localhost:8080`（后端端口可在 `vite.config.ts` 调整），**业务代码无需改动**。

### 后端

```bash
cd backend
# 待实现：按 docs/api-contract.md 提供接口
```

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

当前无活跃变更。

已归档变更：

| 变更 | 状态 | 用途 |
| --- | --- | --- |
| `openspec/changes/archive/2026-10-13-campus-eats-user-web/` | 已交付 | 用户端 10 个页面、接口契约与 Mock 数据 |
| `openspec/changes/archive/2026-10-20-implement-backend/` | 规划完成，实现待启动 | 后端工程：JDK 21 + Spring Boot 4.1.1 + H2SQL + JPA + JWT + Spring Security；46 个实现任务，详见 `tasks.md` |

## 文档

- `docs/api-contract.md`：接口契约（统一响应体、分页、错误码、接口清单）
- `docs/前端技术规范.md`、`docs/后端技术规范.md`：两端技术选型与编码规范
- `frontend/user/README.md`：用户端工程说明（命令、目录、环境变量、支付三态演示）
- `openspec/changes/campus-eats-user-web/`：用户端本次变更的提案、规格与任务清单
