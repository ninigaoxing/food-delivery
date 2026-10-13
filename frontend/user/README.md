# 校园外卖 · 用户端（frontend/user）

参考「饿了么」业务形态的校园外卖用户端 Web，覆盖首页浏览 → 商家点餐 → 购物车 → 确认订单 → 支付 → 订单跟踪 → 个人中心 / 收货地址 的完整链路。当前阶段以 **前端为主 + Mock 数据**运行，后端接口契约见 [`docs/api-contract.md`](../../docs/api-contract.md)。

## 技术栈

- Vue 3 + Vite + TypeScript（严格模式）
- Vue Router（懒加载 + 可开关鉴权守卫）
- Pinia + pinia-plugin-persistedstate
- Axios（统一拦截、Result 解包、Mock 适配器）
- Element Plus（表单 / 弹窗 / 表格 / 提示）+ Tailwind CSS v4（布局与原子样式）
- Vitest + Vue Test Utils

## 环境要求

- Node.js ≥ 24（`.nvmrc` 与 `package.json` 的 `engines` 已锁定；低于该版本 pnpm 会给出 `Unsupported engine` 警告）
- 包管理器：pnpm

## 常用命令

```bash
pnpm install     # 安装依赖
pnpm dev         # 开发模式（默认 http://localhost:5173）
pnpm build       # 生产构建
pnpm preview     # 预览构建产物
pnpm typecheck   # vue-tsc 类型检查
pnpm lint        # ESLint 检查
pnpm stylelint   # 样式检查
pnpm test        # 单元测试（Vitest）
```

## 目录说明

```
src/
├─ api/          # 接口层：按领域封装，返回已解包 Result 的 data
├─ components/   # 公共组件（导航、页脚、商家卡片、步进器、空状态、骨架屏、地址弹窗…）
├─ composables/  # 组合式函数
├─ layouts/      # 默认布局（导航 + 内容 + 页脚）
├─ mock/         # Mock 数据与适配器（VITE_USE_MOCK=true 时生效）
├─ router/       # 路由表与鉴权守卫
├─ stores/       # Pinia：cart / user / address
├─ styles/       # tailwind.css（@theme 令牌）、element.scss（Element Plus 主题变量）
├─ types/        # 与接口契约一致的 TS 类型与错误码枚举
├─ utils/        # request（Axios）、money（金额）、format、order（状态映射）
└─ views/        # 页面级组件（10 个页面 + 404）
```

## 环境变量

复制 `.env.example` 为 `.env.development` / `.env.production` 后按需修改：

| 变量 | 说明 |
| --- | --- |
| `VITE_API_BASE_URL` | 接口基础地址，统一 `/api`，开发环境由 Vite 代理到 `http://localhost:8080` |
| `VITE_USE_MOCK` | `true` 使用本地 Mock（后端可不启动），`false` 请求真实后端 |
| `VITE_AUTH_ENABLED` | 路由鉴权守卫开关，登录功能接入前保持 `false` |

切到真实后端只需设置 `VITE_USE_MOCK=false` 并保证 `VITE_API_BASE_URL` 指向后端，**业务代码无需改动**。

## Tailwind 与 Element Plus 约定

- Tailwind v4 采用 CSS-first 配置：设计令牌写在 `src/styles/tailwind.css` 的 `@theme {}` 中（品牌色 `bg-brand` / `text-brand`、促销色 `text-accent`、业务断点等），不再维护 `tailwind.config.ts`。
- Element Plus 负责表单、弹窗、表格、按钮、提示等业务组件；Tailwind 负责布局、间距、响应式与容器外壳。
- 禁止用 Tailwind 覆盖 Element Plus 组件内部结构样式；主题统一通过 `src/styles/element.scss` 中的变量覆盖（由 `vite.config.ts` 的 `additionalData` 注入）。
- `ElMessage` / `ElMessageBox` 为命令式调用，样式在 `main.ts` 中单独 import，否则提示与弹窗无样式。

## 金额与时间约定

- 所有金额以「分」为单位的整数传输与计算（字段名以 `Fen` 结尾），仅在渲染时用 `src/utils/money.ts` 的 `formatYuan` 格式化为元。
- 起送价、满减门槛一律用整数比较（`meetsThreshold` / `gapToThreshold`），禁止浮点累加。
- 时间字段统一 `yyyy-MM-dd HH:mm:ss`。

## Mock 说明

- Mock 数据与路由在 `src/mock/`，通过 Axios 自定义 adapter 生效，响应统一包成 `Result<T>` 并模拟网络延迟（骨架屏可见）。
- 购物车在 Mock 模式下持久化到 `localStorage`（键 `campus-eats-mock-cart`），刷新后仍在。
- 支付结果页支持三态演示：访问 `/pay/result/:orderNo?mock=failed` 或 `?mock=processing` 可查看失败 / 处理中状态，不带参数则走正常支付流程。

## 接口契约

前后端唯一事实来源是 [`docs/api-contract.md`](../../docs/api-contract.md)，本目录的 `src/types`、`src/mock` 与之保持一致；契约变更后三者需同批更新。

## 页面清单

| 路由 | 页面 |
| --- | --- |
| `/` | 首页（搜索、分类入口、Banner、限时优惠、推荐商家） |
| `/category` | 分类页（筛选 + 商家列表 + 结果统计） |
| `/shop/:id` | 商家详情点餐页（三栏：分类 / 菜品 / 本店购物车） |
| `/cart` | 购物车页 |
| `/checkout` | 确认订单页 |
| `/pay/result/:orderNo` | 支付结果页 |
| `/orders` | 订单列表页 |
| `/orders/:orderNo` | 订单详情页 |
| `/profile` | 个人中心页 |
| `/profile/address` | 收货地址管理页 |
