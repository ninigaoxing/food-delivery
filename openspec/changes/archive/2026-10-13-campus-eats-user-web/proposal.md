# Proposal

## Why

校园外卖项目目前只有仓库骨架（`backend/`、`frontend/` 均为空目录），没有任何可运行的界面。产品原型已在 Ardot 定稿（`CampusEats 校园外卖`，共 10 个用户端页面），但尚未落地为前端代码，后端也还没有可联调的接口。

本次先交付**用户端 Web 全量页面**，用 Mock 数据驱动，同时把前后端接口契约一次性定义清楚并落到 `docs/api-contract.md`。这样前端可以立即开发演示，后端后续按同一份契约实现，双方不需要再互相等待或反复对齐字段。

## What Changes

- 新建用户端前端工程 `frontend/user`：Vue 3 + Vite + TypeScript + Tailwind CSS v4 + Element Plus，pnpm 管理，遵循 `docs/前端技术规范.md`。
- 按原型实现 10 个页面：首页、分类页、商家详情点餐页、购物车页、确认订单页、支付结果页、订单列表页、订单详情页、个人中心页、收货地址管理页。
- 沉淀公共能力：全局导航（Logo / 校区定位 / 搜索 / 订单入口 / 登录）、页脚、卡片与空状态、骨架屏、金额格式化（分 → 元）。
- 引入 Mock 层：统一 API 契约的所有接口先由前端 Mock 提供数据，可通过环境变量 `VITE_USE_MOCK` 一键切换真实后端；切换真实后端时仅改 baseURL，不改业务代码。
- 定义后端接口契约（本次**不实现后端代码**）：统一 `Result<T>` 响应体、`code = 0` 成功、分页参数 `pageNum`/`pageSize`、金额以「分」为单位的 `Long` 且字段名以 `Fen` 结尾、`Authorization: Bearer <token>` 鉴权、错误码表，写入 `docs/api-contract.md` 供后续 Spring Boot 实现。
- 明确边界：登录鉴权、真实支付、骑手配送、WebSocket 实时推送**不在本次范围**，路由守卫与鉴权按规范做成可开关钩子，未接入登录前不拦截页面访问。

## Capabilities

### New Capabilities

- `shop-discovery`: 首页与分类页的商家发现能力——搜索（含热门搜索词）、分类快捷入口、活动 Banner、限时优惠、推荐商家列表与排序、分类筛选后的商家列表。
- `shop-menu-and-cart`: 商家详情点餐与购物车能力——商家头部信息、菜品分类侧栏、菜品列表、本店购物车栏（加购 / 步进 / 清空）、购物车页（店铺分组、数量修改、删除、结算汇总、可用优惠券、空状态）。
- `order-checkout`: 下单结算能力——确认订单页（收货地址选择、配送时间、订单商品、优惠、备注、支付方式、订单摘要）、提交订单、支付结果页（成功 / 失败态及后续引导）。
- `order-tracking`: 订单跟踪能力——订单列表页（全部 / 进行中 / 已完成 / 已取消 状态 Tab、订单卡片操作、空状态）、订单详情页（状态卡片、配送进度时间轴、骑手信息、商品与金额明细、底部操作）。
- `user-account`: 用户账户能力——个人中心（用户信息、数据概览、常用功能、侧边菜单）与收货地址管理（列表、新增 / 编辑模态框、设为默认、删除）。
- `api-contract`: 前后端接口契能力与 Mock 适配——统一响应体、错误码、分页、金额单位、鉴权头、接口清单及前端 Mock 开关策略。

### Modified Capabilities

（无，当前 `openspec/specs/` 为空，本次全部为新增能力。）

## Impact

- **新增代码**：`frontend/user/`（完整前端工程）、`docs/api-contract.md`（接口契约文档，前后端共同依据）。
- **规范约束**：前端遵循 `docs/前端技术规范.md`（Tailwind v4 CSS-first 配置、Element Plus 自动导入、严格 TS、金额以分计算）；契约遵循 `docs/后端技术规范.md`（`/api` 前缀、`Result<T>`、JPA 分页参数、Spring Security + JWT 但提供 `security.enabled` 开关）。
- **依赖**：新增 pnpm 工程依赖（vue、vue-router、pinia、axios、element-plus、tailwindcss v4、unplugin 系列、vitest 等）；后端本次不新增依赖，仅产出契约文档。
- **不受影响**：`backend/`（本次不动）、`frontend/merchant/`、`frontend/manage/`（后续变更处理）。
