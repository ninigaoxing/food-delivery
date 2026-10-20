# auth-and-session Specification

## Purpose

为校园外卖用户端提供身份认证与会话管理能力，使前后端约定的 JWT 鉴权从「后端能识别 token」补齐为「后端能签发、回收、刷新 token」，并提供可在登录接入前关闭的鉴权总开关。

## Requirements

### Requirement: 用户可通过账号密码登录获取 JWT

系统 SHALL 提供 `POST /api/auth/login`，接受 `{ username, password }`，在校验通过后签发 JWT（含用户 id、role、过期时间），并以 `Result<{ accessToken, expiresIn }>` 返回。密码必须以 BCrypt 存储与校验，不得明文或可逆编码。

#### Scenario: 登录成功

- **WHEN** 提交已注册用户的正确账号密码
- **THEN** 响应 `code=0`、`data.accessToken` 为非空 JWT、`data.expiresIn` 为秒数，且 Token 可被后续 `Authorization: Bearer <token>` 头部携带后被服务器识别为同一用户

#### Scenario: 账号不存在或密码错误

- **WHEN** 提交不存在的账号，或密码与存储 BCrypt 不匹配
- **THEN** 响应 `code` 落在认证错误区间（与契约一致），`message` 为「账号或密码错误」类通用文案，不得区分两种失败原因

#### Scenario: 入参缺失或格式错误

- **WHEN** 入参缺少 `username` 或 `password`，或字段类型非字符串
- **THEN** 响应 `code` 落在参数校验错误区间（与契约 1xxxx 一致），前端可定位到具体字段

### Requirement: 用户可登出并使 Token 失效

系统 SHALL 提供 `POST /api/auth/logout`，要求请求头携带有效 JWT，处理后使该 Token 在后续请求中被拒绝，并返回 `Result<{ success: true }>`。登出接口在 `security.enabled=false` 时允许匿名调用并直接返回成功。

#### Scenario: 已登录用户登出

- **WHEN** 用户在 Token 有效期内调用登出接口
- **THEN** 响应成功，且同一 Token 在随后任何 `/api` 请求中被拒绝并返回认证错误码

#### Scenario: 重复登出

- **WHEN** 已登出的 Token 再次访问受保护接口
- **THEN** 响应认证错误码，前端据此清除本地登录态并引导重新登录，不允许「Token 缓存复用绕过登出」

### Requirement: 可使用 Refresh Token 换取新的访问 Token

系统 SHALL 提供 `POST /api/auth/refresh`，接受当前 Access Token，返回新的 Access Token 与过期时间。Refresh 行为不得要求重新提供密码。

#### Scenario: 临近过期的 Access Token 续期

- **WHEN** 已登录的 Access Token 在过期前任意时刻调用刷新接口
- **THEN** 响应新的 Access Token，且使用旧 Token 仍可在原有效期内访问受保护接口，二者可共存最短一次响应窗口

#### Scenario: 失效 Token 刷新失败

- **WHEN** 提交已登出或已过期的 Token 调用刷新接口
- **THEN** 响应认证错误码，前端依据此清除本地登录态并跳转登录页，不静默重试

### Requirement: 受保护接口基于 JWT 识别用户身份

除 `/api/auth/login`、`/api/auth/refresh` 外，`/api/**` 的所有接口 SHALL 要求请求头 `Authorization: Bearer <token>`，后端据此识别调用用户并写入安全上下文供业务层使用。

#### Scenario: 携带 Token 的业务请求

- **WHEN** 已登录用户访问 `/api/users/me` 等需要当前用户身份的接口
- **THEN** 服务从 JWT 中解析出 userId 并正确返回该用户数据，不依赖任何前端显式传参

#### Scenario: 缺失或非法 Token

- **WHEN** 受保护接口收到缺失 `Authorization` 头部、格式错误或签名无效的 Token
- **THEN** 响应落在认证错误区间（与契约一致），前端据此清除本地登录态并引导登录，不允许 200 + 空数据伪成功

### Requirement: security.enabled 总开关允许匿名访问

系统 SHALL 通过配置 `security.enabled`（默认 `true`）控制鉴权总开关；取值为 `false` 时，`/api/**` 全部允许匿名访问，业务侧以一个固定的「当前用户」身份运行，便于前端在未接入登录前联调。

#### Scenario: 开关关闭时匿名访问全开

- **WHEN** 配置 `security.enabled=false` 且不带任何 Token 调用任意 `/api` 接口
- **THEN** 接口正常返回业务数据，不返回 401 / 任何认证错误码

#### Scenario: 开关开启时强制鉴权

- **WHEN** 配置 `security.enabled=true` 且无 Token 调用非 `/api/auth/login`、`/api/auth/refresh` 的 `/api` 接口
- **THEN** 接口返回认证错误码，前端依据此进入登录引导流程

### Requirement: 错误码与契约一致，前端可按码分支处理

登录 / 登出 / 刷新接口 SHALL 复用契约 §1.2 错误码表（同 2xxxx 区间），与前端 `error-code.ts` 枚举保持一致；任意新增错误码须在该枚举与本 spec 同批更新。

#### Scenario: 前端枚举内包含后端返回的所有错误码

- **WHEN** 后端返回登录类接口的非 0 业务码
- **THEN** 该码在 `frontend/user/src/types/error-code.ts` 中存在且已分支处理；缺失码按契约兜底为未知错误并日志埋点

#### Scenario: 错误码同步发布

- **WHEN** 新增或调整鉴权类错误码
- **THEN** 本 spec、`docs/api-contract.md` 错误码表、`backend/src/main/java/.../constant/ErrorCode.java`、前端 `error-code.ts` 在同一次变更中更新，四者一致
