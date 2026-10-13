# api-contract Specification

## Purpose

定义用户端前端与后端之间的接口契约与 Mock 适配规则，使前端可在后端实现之前独立开发，并保证后续接入真实后端时只切换数据源、不改业务代码。

## Requirements

### Requirement: 统一响应体与业务码

所有接口 SHALL 以 `/api` 为前缀并返回统一响应体 `Result<T>`（含 `code`、`message`、`data`），`code = 0` 表示成功，非 0 为业务失败并携带可读 `message`。

#### Scenario: 成功响应

- **WHEN** 接口处理成功
- **THEN** 响应体为 `{"code":0,"message":"ok","data":{...}}`，前端直接取 `data` 渲染

#### Scenario: 业务失败响应

- **WHEN** 接口因业务规则拒绝（如库存不足、超出配送范围）
- **THEN** 响应体 `code` 为约定错误码且 `message` 可直接展示给用户，前端统一以提示条展示，不自行编造文案

#### Scenario: 系统异常响应

- **WHEN** 接口发生未处理异常
- **THEN** 响应 `code` 落在系统错误区间，前端展示通用兜底文案并记录错误，不得把异常堆栈展示给用户

### Requirement: 错误码表与前端枚举同步

后端 SHALL 维护统一错误码枚举，前端 SHALL 维护同名枚举，二者与 `docs/api-contract.md` 中的码表保持一致。

#### Scenario: 前端按错误码分支处理

- **WHEN** 接口返回「未登录 / 登录态失效」错误码
- **THEN** 前端清除本地登录态并引导登录，不展示原始 message

#### Scenario: 码表不一致

- **WHEN** 前端枚举与文档中码表缺少某错误码
- **THEN** 该码 SHALL 按未知错误走通用兜底处理，且文档与枚举在同一次变更内补齐

### Requirement: 分页约定

列表类接口 SHALL 使用 `pageNum`（从 1 开始）与 `pageSize` 作为入参，返回 `list` 与 `total`。

#### Scenario: 分页请求与渲染

- **WHEN** 前端以 `pageNum=1&pageSize=10` 请求订单列表
- **THEN** 响应 `data.list` 为当前页数据、`data.total` 为符合条件的总条数，前端据此渲染分页控件

#### Scenario: 空页处理

- **WHEN** 请求的页码超出数据范围
- **THEN** 响应 `list` 为空数组且 `total` 为真实总数，前端展示空状态而非报错

### Requirement: 金额单位与字段命名

所有金额 SHALL 以「分」为单位的整数传输，字段名以 `Fen` 结尾，前端内部按整数分计算与比较，仅在渲染时格式化为元。

#### Scenario: 传输与渲染

- **WHEN** 接口返回 `payAmountFen = 3500`
- **THEN** 前端渲染为 `¥35`，并在提交订单时原样回传整数分，不做浮点换算

#### Scenario: 金额比较

- **WHEN** 前端校验是否满足起送价或满减门槛
- **THEN** 比较使用整数分大小比较，不使用浮点加减后的结果

### Requirement: 时间格式约定

接口中的时间字段 SHALL 使用 `yyyy-MM-dd HH:mm:ss` 字符串格式。

#### Scenario: 渲染时间

- **WHEN** 接口返回 `createTime = "2026-10-13 11:05:00"`
- **THEN** 前端按该字符串直接展示，或格式化为相对时间展示，但不得因时区解析产生日期偏移

### Requirement: 鉴权约定与可关闭开关

接口 SHALL 使用 JWT 鉴权，前端在请求头携带 `Authorization: Bearer <token>`；后端 SHALL 提供 `security.enabled` 开关，关闭时允许匿名访问 `/api`。

#### Scenario: 携带令牌请求

- **WHEN** 已登录用户请求订单列表
- **THEN** 请求头包含 `Authorization: Bearer <token>`，后端据此识别用户身份

#### Scenario: 鉴权开关关闭

- **WHEN** 后端 `security.enabled=false`
- **THEN** 用户端全部页面在未登录状态下可正常访问与请求，不被 401 拦截

#### Scenario: 登录态失效

- **WHEN** 令牌过期或无效
- **THEN** 接口返回约定错误码，前端清除本地令牌并引导登录，且不因鉴权失败导致页面白屏

### Requirement: 用户端接口清单覆盖

契约 SHALL 至少覆盖下列接口，且字段名、单位、分页与错误码保持一致：商家/分类（分类列表、商家列表、商家详情、菜品列表、搜索）、购物车（查询、增删改数量、清空）、优惠券（可用列表、领取）、地址（列表、新增、编辑、删除、设默认）、订单（创建、预结算、支付、查询列表、查询详情、取消、确认收货）、用户（信息、概览）、活动（Banner、限时优惠）。

#### Scenario: 页面所需接口齐全

- **WHEN** 前端实现原型中的任一页面
- **THEN** 该页面所需数据均能在契约清单中找到对应接口，不存在需要前端自行编造数据来源的页面

#### Scenario: 契约变更

- **WHEN** 某接口的字段或路径发生变更
- **THEN** `docs/api-contract.md`、前端类型定义与 Mock 数据在同一次变更中同步更新，保持三者一致

### Requirement: Mock 开关与真实后端切换

前端 SHALL 通过环境变量 `VITE_USE_MOCK` 控制数据源：开启时请求本地 Mock，关闭时请求 `VITE_API_BASE_URL` 指向的真实后端。

#### Scenario: Mock 模式运行

- **WHEN** `VITE_USE_MOCK=true` 且后端未启动
- **THEN** 用户端全部页面可正常浏览与交互，Mock 返回的数据结构与契约完全一致

#### Scenario: 切换真实后端

- **WHEN** 将 `VITE_USE_MOCK` 置为 `false` 并设置正确的后端地址
- **THEN** 业务页面代码无需修改即可请求真实后端，仅数据源配置发生变化

#### Scenario: Mock 与契约不一致

- **WHEN** Mock 数据的字段名、单位或分页结构与契约不一致
- **THEN** 该 Mock SHALL 被视为缺陷并修正，禁止在业务代码中为兼容 Mock 增加特判分支
