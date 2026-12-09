# 校园外卖 · 用户端接口契约

> 本文件是前后端接口的**唯一事实来源**。前端 `src/types`、Mock 数据、后端实现必须与之保持一致；任一变更需同批更新三者。
>
> 后端技术基线见 `docs/后端技术规范.md`（Spring Boot 4.1 + Spring Data JPA + H2SQL + Spring Security + JWT），本次变更**不实现后端代码**，仅定义契约。

## 1. 通用约定

| 项 | 约定 |
| --- | --- |
| 接口前缀 | `/api` |
| 响应体 | `Result<T>`：`{ code, message, data }` |
| 成功码 | `code = 0`，前端直接取 `data` |
| 鉴权 | `Authorization: Bearer <token>`；`POST /api/auth/login` 公开。未携带 / 非法 Token 返回 HTTP 401 + `20001`，Token 过期返回 HTTP 401 + `20002`。后端提供 `security.enabled` 开关，关闭时允许匿名访问 `/api` |
| 分页入参 | `pageNum`（从 1 开始）、`pageSize` |
| 分页返回 | `data.list`（当前页数组）、`data.total`（符合条件的总条数） |
| 金额 | 一律以「分」为单位的整数，字段名以 `Fen` 结尾；前端内部整数分计算，仅在渲染时格式化为元 |
| 时间 | `yyyy-MM-dd HH:mm:ss` 字符串 |
| 前端开发地址 | `http://localhost:5173`（后端 CORS 需放开），后端端口 `8080` |

### 1.1 `Result<T>`

```json
{ "code": 0, "message": "ok", "data": {} }
```

分页响应示例：

```json
{ "code": 0, "message": "ok", "data": { "list": [], "total": 26, "pageNum": 1, "pageSize": 10 } }
```

### 1.2 错误码表

| 区间 | 含义 | 前端处理 | 示例 |
| --- | --- | --- | --- |
| `0` | 成功 | 取 `data` 渲染 | — |
| `1xxxx` | 参数 / 校验失败 | 表单内联提示 | `10001` 参数不合法、`10002` 手机号格式不正确 |
| `2xxxx` | 认证授权 | 清除令牌 + 登录引导，不展示原始 message | `20001` 未登录、`20002` 令牌失效 |
| `3xxxx` | 商品 / 店铺 / 购物车业务失败 | 提示条 + 刷新当前区块 | `30001` 菜品已售罄、`30002` 商家已打烊、`30003` 购物车跨商家、`30004` 超出配送范围、`30005` 未达起送价、`30006` 库存不足 |
| `4xxxx` | 订单 / 支付业务失败 | 提示条 + 跳支付结果页 | `40001` 订单不存在、`40002` 订单状态不允许该操作、`40003` 支付失败、`40004` 支付处理中 |
| `5xxxx` | 系统异常 | 通用兜底文案 + 记录日志 | `50000` 系统繁忙，请稍后重试 |

前端在 `src/types/error-code.ts` 维护同名 `ErrorCode` 枚举；未登记的码统一按未知错误处理。

## 2. 接口清单

### 2.0 认证

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 账号密码登录，入参 `{ username, password }` |
| POST | `/api/auth/logout` | 登出，需 `Authorization: Bearer <token>`；成功后该 Token 立即失效 |
| POST | `/api/auth/refresh` | 用当前 Access Token 换新 Token，需 `Authorization: Bearer <token>` |

`LoginResponse`：`{ accessToken, tokenType: 'Bearer', expiresIn, user: UserProfile }`（`expiresIn` 单位为秒）

`TokenResponse`：`{ accessToken, tokenType: 'Bearer', expiresIn }`
`LogoutResponse`：`{ success: true }`

- 登录成功返回 `code = 0`，前端把 `accessToken` 存入本地并以 `Authorization: Bearer <token>` 携带；
- 账号不存在与密码错误统一返回 `20001`「账号或密码错误」，不区分失败原因；
- 缺少 `username` / `password` 返回 `10001`；
- 密码以 BCrypt 摘要存储，任何响应不得返回密码或摘要；
- 演示账号（H2 种子数据）：`13800138000` / `123456`；
- 登出后旧 Token 立即失效（服务端内存黑名单，直到其自然过期），再次使用返回 HTTP 401 + `20001`；
- 刷新不要求密码，旧 Token 在原有效期内仍可访问（新旧可共存）；已登出 / 非法 Token 刷新返回 HTTP 401 + `20001`，已过期返回 HTTP 401 + `20002`；
- `security.enabled=false` 时登出允许匿名调用并直接返回 `{ success: true }`。

### 2.1 分类

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/categories` | 分类列表（首页快捷入口与分类页筛选共用） |

返回 `Category[]`：`{ id, name, icon }`

### 2.2 商家与菜品

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/shops` | 商家列表 / 搜索，入参 `keyword`、`categoryId`、`sort`（`recommend`/`sales`/`rating`/`distance`）、`minRating`、`maxDeliveryFeeFen`、`hasPromotion`、`pageNum`、`pageSize` |
| GET | `/api/shops/{id}` | 商家详情 |
| GET | `/api/shops/{id}/dishes` | 菜品分组列表 |
| GET | `/api/search/hot` | 热门搜索词 |

`Shop`：`{ id, name, logoUrl, categoryId, categoryName, rating, monthlySales, minOrderAmountFen, deliveryFeeFen, deliveryMinutes, distanceMeter, announcement, tags: string[], services: string[], status: 'OPEN' | 'CLOSED', promotions: string[] }`

`Dish`：`{ id, shopId, groupName, name, description, imageUrl, priceFen, originalPriceFen, monthlySales, praiseRate, soldOut, stock }`

### 2.3 活动

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/promotions/banners` | 首页 Banner（主轮播 + 次活动位） |
| GET | `/api/promotions/flash-sales` | 限时优惠列表与活动结束时间 |
| POST | `/api/promotions/{id}/claim` | 领取活动优惠 |

`Promotion`：`{ id, title, subtitle, tagText, buttonText, claimed, endTime }`

### 2.4 购物车

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/cart` | 当前购物车（商家维度） |
| POST | `/api/cart/items` | 加购，入参 `{ dishId, quantity }` |
| PUT | `/api/cart/items/{dishId}` | 改数量，入参 `{ quantity }`，为 0 表示移除 |
| DELETE | `/api/cart/items/{dishId}` | 删除某项 |
| DELETE | `/api/cart` | 清空购物车 |

`Cart`：`{ shopId, shopName, minOrderAmountFen, deliveryFeeFen, items: CartItem[], goodsAmountFen, totalQuantity }`
`CartItem`：`{ dishId, dishName, imageUrl, priceFen, quantity, specText, available }`（`available = false` 表示菜品已下架或调价，需提示后移除）

跨商家加购时后端返回 `30003`，由前端弹窗确认后再清空切换。

### 2.5 优惠券

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/coupons/available` | 可用优惠券，入参 `shopId`、`amountFen` |
| POST | `/api/coupons/{id}/claim` | 领取优惠券 |

`Coupon`：`{ id, name, thresholdFen, discountFen, expireTime, available, gapFen }`（`gapFen` 为距门槛差额）

### 2.6 收货地址

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/addresses` | 地址列表 |
| POST | `/api/addresses` | 新增地址 |
| PUT | `/api/addresses/{id}` | 修改地址 |
| DELETE | `/api/addresses/{id}` | 删除地址 |
| PUT | `/api/addresses/{id}/default` | 设为默认 |

`Address`：`{ id, receiver, phone, campus, building, detail, tag, isDefault }`

### 2.7 订单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/orders/preview` | 预结算，入参 `{ shopId, addressId, couponId, items }`，返回运费、优惠与实付 |
| POST | `/api/orders` | 提交订单，入参 `{ shopId, addressId, couponId, payMethod, remark, expectDeliveryTime, items }`，返回 `{ orderNo, payAmountFen }` |
| POST | `/api/orders/{orderNo}/pay` | 发起支付，返回 `{ status: 'SUCCESS' | 'FAILED' | 'PROCESSING', message }` |
| GET | `/api/orders` | 订单列表，入参 `status`（`ALL`/`ONGOING`/`COMPLETED`/`CANCELED`）、`pageNum`、`pageSize` |
| GET | `/api/orders/{orderNo}` | 订单详情（含时间轴与骑手信息） |
| POST | `/api/orders/{orderNo}/cancel` | 取消订单 |
| POST | `/api/orders/{orderNo}/confirm` | 确认收货 |
| DELETE | `/api/orders/{orderNo}` | 删除订单（仅已完成 / 已取消订单可删） |

`Order`：`{ orderNo, shopId, shopName, logoUrl, status, statusText, items: OrderItem[], goodsAmountFen, deliveryFeeFen, discountFen, payAmountFen, payMethod, createTime, expectDeliveryTime, address: Address, rider: Rider | null, remark, actions: string[], timeline: TimelineNode[] }`

`OrderStatus`：`PENDING_PAY`（待支付）/`PENDING_ACCEPT`（待接单）/`ACCEPTED`（商家已接单）/`DELIVERING`（配送中）/`COMPLETED`（已完成）/`CANCELED`（已取消）

`TimelineNode`：`{ status, title, time: string | null, current: boolean }`，顺序为 下单成功 → 商家接单 → 骑手接单 → 骑手取餐 → 送达。

### 2.8 用户

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/users/me` | 用户信息 |
| GET | `/api/users/me/overview` | 数据概览 |

`UserProfile`：`{ id, username, nickname, avatarUrl, phone, loggedIn }`
`UserOverview`：`{ orderCount, totalAmountFen, couponCount }`

### 2.9 AI 点餐助手

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/ai/chat` | 普通对话，入参 `{ message, sessionId? }`，返回助手回复与本次调用的工具 |
| POST | `/api/ai/chat/stream` | SSE 流式对话，`text/event-stream`；事件见下 |
| GET | `/api/ai/metrics` | AI 请求观测：`{ requests, failures, successRate, avgLatencyMs, p95LatencyMs, promptTokens, completionTokens, totalTokens }` |

- `sessionId` 可选，最长 64 字符；后端按它保存最近 6 轮（12 条）消息，30 分钟过期。为空则按单轮处理。
- 多轮记忆和指标均为单机内存实现，重启后清空；生产应换 Redis + Micrometer。

`AiChatResponse`：`{ reply, source, actions: string[], usage: { promptTokens, completionTokens, totalTokens } }`

- `usage` 来自 provider 的 `usage` 字段；规则兜底为 0。

SSE 事件：

- `event: delta`，`data: <token 文本>`：逐 token 输出；
- `event: done`，`data: <AiChatResponse JSON>`：完整回复、来源与工具名；
- `event: error`，`data: <错误提示>`：生成失败。

- `source`：`llm`（真实大模型）/ `rule`（未配置 `AI_API_KEY` 或调用失败的规则兜底）/ `mock`（前端 Mock）；
- `actions`：本次执行的工具名，如 `searchDishes`、`searchShops`、`searchKnowledge`、`getOrderStatus`、`addToCart`；
- 后端只在服务端读取 `AI_API_KEY`，前端任何请求/响应都不包含 Key；
- 工具调用走真实业务接口：查菜品、查当前用户订单、加购物车，因此返回内容与数据库一致。
- 安全边界：`message` 最长 500 字；提示词注入/索要密钥类请求直接拒绝；每用户 60 秒最多 20 次，超限返回 `50000`「AI 请求过于频繁」。

## 3. 金额与时间示例

- 接口返回 `payAmountFen = 3500` → 前端渲染 `¥35`，提交时回传整数 `3500`。
- 起送价校验使用整数分比较：`goodsAmountFen >= minOrderAmountFen`。
- 时间字段示例：`"2026-10-13 11:05:00"`。

## 4. 后续后端实现对照

后端按本契约实现时需注意（`docs/后端技术规范.md` 第八节）：

- H2 控制台需手动注册 servlet，且访问地址必须带结尾斜杠；文件模式 URL 需 `AUTO_SERVER=TRUE`。
- Spring Boot 4.1 默认 JSON 栈为 Jackson 3，业务代码注入 `tools.jackson.databind.JsonMapper`。
- `security.enabled=false` 时允许匿名访问 `/api`，便于前端在登录接入前联调。
