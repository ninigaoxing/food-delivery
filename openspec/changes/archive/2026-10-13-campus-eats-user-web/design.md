# Design

## Context

仓库目前只有骨架：`backend/`、`frontend/` 为空目录，`openspec/specs/` 没有任何能力，但已确定两份技术基线——`docs/前端技术规范.md`（Vue 3 + Vite + TS + Tailwind v4 + Element Plus + pnpm）与 `docs/后端技术规范.md`（Spring Boot 4.1 + JPA + H2 + Spring Security + JWT）。产品侧已有 Ardot 原型 `CampusEats 校园外卖`（文件 735307207023730），共 10 个用户端页面，画布宽 1440、内容区 1200，形态是 PC Web 站点（顶部导航 + 页脚 + 卡片流），不是移动端 H5。

本次要在这套基线上先把用户端页面做出来，后端留契约。动机见 `proposal.md`，行为要求见 `specs/` 下六个能力的增量规格（本文不复述）。

## Goals / Non-Goals

**Goals:**

- 交付可运行的 `frontend/user` 工程，覆盖原型全部 10 个页面与主要交互态（加载骨架屏、空状态、按钮禁用/加载）。
- 建立单一事实来源的接口契约 `docs/api-contract.md`，前端类型与 Mock 数据都从它派生。
- 让「接后端」成为一次配置切换：只改 `VITE_USE_MOCK` 与 `VITE_API_BASE_URL`，不动业务代码。
- 为后续 Spring Boot 实现留出可直接落地的接口清单、字段命名、错误码与金额/时间约定。

**Non-Goals:**

- 不实现后端代码（本次只产出契约文档，后端按后续变更实现）。
- 不做真实登录注册、真实支付、骑手配送、WebSocket 实时推送。
- 不做商家端、管理端页面。
- 不做视觉走查与像素级还原；原型中的图片位使用占位图/纯色块。

## Decisions

### 1. 用户端按 PC Web 站点实现，响应式按断点降级

原型为 1440 画布 / 1200 内容区，且含页脚、三栏点餐布局，判定为 PC Web 主场景。实现采用「1200 内容区居中 + Tailwind 断点降级」：`< lg` 断点下点餐页三栏折叠为「分类侧栏 + 菜品列表」两栏、购物车栏改为页面右下角悬浮入口；`< md` 断点下商家卡片网格降为单列。

- 备选一：移动端优先 + Vant。与原型形态不符，且规范指定 Element Plus，放弃。
- 备选二：固定 1200 宽不适配。演示场景可接受但不符合规范要求，放弃。

### 2. Mock 采用「请求层拦截 + 本地 Mock 模块」，不引入 MSW

在 `src/mock/` 下按领域组织 Mock 数据，通过 Axios 的自定义 adapter（Mock 模式）替换真实网络请求，由 `VITE_USE_MOCK` 在请求层统一分支。

- 备选一：MSW。拦截最真实，但需引入 service worker、构建产物要复制 worker 文件，演示与构建链路变复杂。
- 备选二：`vite-plugin-mock`。只在 dev server 生效，`npm run build` 后预览不可用。
- 备选三：在 store/view 里直接写假数据。会让业务代码与 Mock 缠绕，切换真实后端必须改业务代码，违反 `api-contract` 规格中「切换不改业务代码」的要求。

Mock 的响应 SHALL 严格包成 `Result<T>`（含 `code/message/data`），并模拟网络延迟，使加载骨架屏真实可见。

### 3. 接口契约以文档为中心，前端类型镜像

`docs/api-contract.md` 为唯一事实来源，包含：接口清单、请求/响应字段、错误码表、金额与时间约定。前端 `src/types/` 按同样字段定义 TS 类型，`src/mock/` 按同样结构造数据；三者任一变更必须同批更新（`api-contract` 规格已约束）。

接口清单（统一前缀 `/api`，统一 `Result<T>`，`pageNum` 从 1 开始，返回 `list` + `total`）：

| 分组 | 方法与路径 | 用途 |
| --- | --- | --- |
| 分类 | `GET /categories` | 分类快捷入口与分类页筛选 |
| 商家 | `GET /shops` | 首页推荐、分类页列表（keyword/categoryId/sort/筛选 + 分页） |
| 商家 | `GET /shops/{id}` | 商家详情头部信息 |
| 商家 | `GET /shops/{id}/dishes` | 菜品分组列表（含售罄、月售、好评率） |
| 搜索 | `GET /search/hot` | 热门搜索词 |
| 活动 | `GET /promotions/banners` | 首页 Banner 与次活动位 |
| 活动 | `GET /promotions/flash-sales` | 限时优惠与倒计时 |
| 活动 | `POST /promotions/{id}/claim` | 领取活动优惠 |
| 购物车 | `GET /cart`、`POST /cart/items`、`PUT /cart/items/{dishId}`、`DELETE /cart/items/{dishId}`、`DELETE /cart` | 加购、改量、删除、清空 |
| 优惠券 | `GET /coupons/available`、`POST /coupons/{id}/claim` | 购物车/确认订单可用券与领券 |
| 地址 | `GET /addresses`、`POST /addresses`、`PUT /addresses/{id}`、`DELETE /addresses/{id}`、`PUT /addresses/{id}/default` | 收货地址增删改与设默认 |
| 订单 | `POST /orders/preview` | 确认订单页预结算（配送费、优惠、实付） |
| 订单 | `POST /orders` | 提交订单，返回订单号 |
| 订单 | `POST /orders/{orderNo}/pay` | 发起支付，返回成功/失败/处理中 |
| 订单 | `GET /orders`、`GET /orders/{orderNo}` | 订单列表（status 分栏）与详情 |
| 订单 | `GET /orders/{orderNo}/timeline` | 配送进度时间轴（可并入详情，契约中注明） |
| 订单 | `POST /orders/{orderNo}/cancel`、`POST /orders/{orderNo}/confirm` | 取消订单、确认收货 |
| 用户 | `GET /users/me`、`GET /users/me/overview` | 个人中心用户信息与数据概览 |

错误码分段（与后端 `ErrorCode` 一一对应，前端维护同名枚举）：

| 区间 | 含义 | 前端处理 |
| --- | --- | --- |
| `0` | 成功 | 取 `data` 渲染 |
| `1xxxx` | 参数/校验失败 | 表单内联提示 |
| `2xxxx` | 认证授权（未登录、令牌失效） | 清令牌 + 登录引导 |
| `3xxxx` | 商品/店铺/库存业务失败 | 提示条 + 刷新当前区块 |
| `4xxxx` | 订单/支付业务失败 | 提示条 + 跳支付结果页 |
| `5xxxx` | 系统异常 | 通用兜底文案 + 上报日志 |

### 4. 目录结构与分层

```
frontend/user/
├─ src/
│  ├─ api/          # 按领域封装接口，只暴露「已解包 Result」的 Promise
│  ├─ mock/         # Mock 数据与 adapter（VITE_USE_MOCK 生效）
│  ├─ stores/       # Pinia：cart / address / user / order（购物车与地址持久化）
│  ├─ views/        # 10 个页面级组件
│  ├─ components/   # SiteHeader、SiteFooter、ShopCard、DishStepper、EmptyState、SkeletonBlock、AddressDialog...
│  ├─ composables/  # useShopList、useCart、useOrderPolling...
│  ├─ layouts/      # 默认布局（导航 + 内容 + 页脚）
│  ├─ router/       # 路由表 + 可开关鉴权守卫
│  ├─ types/        # 与契约一致的 TS 类型与错误码枚举
│  ├─ styles/       # tailwind.css（@theme 令牌）、element.scss
│  └─ utils/        # money（分/元互转）、format、request（Axios 封装）
└─ .env.development / .env.production / .env.example
```

路由映射：`/`（首页）、`/category`（分类页）、`/shop/:id`（商家详情点餐）、`/cart`、`/checkout`、`/pay/result/:orderNo`、`/orders`、`/orders/:orderNo`、`/profile`、`/profile/address`。全部页面级路由懒加载，404 兜底。

### 5. Axios 封装：拦截器解包，业务层只见数据

响应拦截器统一判定 `code`：为 0 时向上返回 `data`，非 0 时抛错并由拦截器统一 `ElMessage` 提示（按错误码区间决定是否展示原始 `message`）。请求拦截器注入 `Authorization: Bearer <token>` 并支持取消重复请求。这样 Mock 与真实后端对业务层完全同形。

### 6. 金额：全程整数分，渲染层才转元

`utils/money.ts` 提供 `fenToYuan(fen)`、`formatYuan(fen)`。所有 store 中的金额计算（商品小计、配送费、优惠、实付、起送价校验、满减门槛）使用整数分比较，禁止浮点累加。字段名一律 `xxxFen`。

### 7. 购物车状态：单一商家约束 + 本地持久化

`stores/cart.ts` 以「商家维度」组织：`{ shopId, items: [{ dishId, quantity }] }`。跨商家加购时走确认弹窗（`shop-menu-and-cart` 规格要求），清空后才切换。购物车、最近搜索、地址草稿、令牌使用 `pinia-plugin-persistedstate` 落本地，保证刷新不丢。

### 8. 鉴权守卫做成可开关钩子

`router` 守卫读取 `VITE_AUTH_ENABLED`：关闭时不拦截任何路由，个人中心展示未登录态；开启时才对 `/profile`、`/orders`、`/checkout` 做登录校验。避免登录未接入时全站不可用（前端规范第 4 条与后端 `security.enabled` 是配套设计）。

### 9. 后端后续实现路径（本次不写代码）

按 `docs/api-contract.md` 在 `backend/` 建 Spring Boot 4.1 工程：`Result<T>`、`ErrorCode`、`GlobalExceptionHandler`、JPA 实体（软删除 + 审计字段）、`security.enabled` 开关、H2 文件模式（`AUTO_SERVER=TRUE`，注意后端规范第八节坑位）、SpringDoc 生成文档并与契约比对。前端联调只需改环境变量。

## Risks / Trade-offs

- **原型细节需在实现期再核对**（部分节点文案在原型中较深） → 实现时按页面逐个对照 Ardot 节点树；差异记录到 `docs/api-contract.md` 之外的页面备注，不擅自改规格。
- **Mock 与真实后端漂移** → Mock 与类型同源于契约，且 `api-contract` 规格明确「禁止为兼容 Mock 写特判分支」；联调前用契约做一次字段比对。
- **Tailwind v4 与 Element Plus 样式冲突** → 不覆盖组件内部结构；主题走 `--el-color-primary` 等 CSS 变量，按前端规范第 3 条注入 `element.scss`（含 `ElMessage`/`ElMessageBox` 命令式样式单独 import，否则弹窗无样式）。
- **Node 版本门槛 ≥ 24** → 本机当前为 v22.12，首次安装前需确认或升级；`engines` + `.nvmrc` 锁定，README 标注。
- **支付与实时配送为模拟态** → 支付结果页支持成功/失败/处理中三态，由 Mock 模拟；后续接真实支付只需替换 `POST /orders/{orderNo}/pay`。
- **图片资源缺失** → 原型中商家 Logo、菜品图、插画均为占位块，统一使用占位图组件 + 纯色底，避免外链图片不可用。

## Migration Plan

1. 建 `frontend/user` 脚手架（Vite + Vue3 + TS + Tailwind v4 + Element Plus 自动导入 + ESLint/Prettier + Vitest）。
2. 写 `docs/api-contract.md` 与 `src/types`，再写 `src/mock` 与 Axios 封装（Mock 先通）。
3. 做布局与公共组件（导航、页脚、空状态、骨架屏、金额工具），首页与分类页。
4. 做点餐链路：商家详情 → 购物车 → 确认订单 → 支付结果。
5. 做订单链路：订单列表 → 订单详情。
6. 做个人中心与地址管理。
7. 自查：全页面在 Mock 模式下跑通、金额与分页正确、构建通过、Vitest 用例通过。

回滚：本次只新增 `frontend/user/` 与 `docs/api-contract.md`，不影响 `backend/`、`frontend/merchant/`、`frontend/manage/`；需要回退时删除该目录与文档即可，无需数据迁移。

## Open Questions

- 校区与楼栋数据（原型中为「XX大学·紫荆公寓」占位）是写死常量、还是走接口？实现期默认按「接口返回 + Mock 内置一套校园数据」处理。
- 是否需要把用户端同时适配手机浏览器（移动端优先布局）？原型为 PC 形态，本次按 PC 主场景 + 断点降级；若需要移动端独立布局应另开变更。
- 优惠券与限时秒杀的领取是否需要在本次做真实库存/名额校验？本次仅做展示与领取提示，名额校验留待后端实现。
