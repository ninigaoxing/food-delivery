# 校园外卖项目 · 面试说明与问答稿

> 用途：简历描述、3 分钟项目介绍、面试追问准备。
> 数据截至 2026-12-09，均来自仓库内测试/评测脚本。

## 1. 一句话介绍

一个前后端分离的校园外卖用户端系统：Vue 3 + TypeScript 前端，Spring Boot 4 + Java 21 后端，支持 JWT 鉴权、订单状态机、库存并发控制、MySQL/H2 双数据库，并接入 DeepSeek Function Calling + SSE 的 AI 点餐助手。

## 2. 关键数字

| 指标 | 数值 |
| --- | --- |
| 后端接口 | 36 个（9 个 Controller、13 个实体） |
| 后端测试 | 75 个 JUnit，0 失败 |
| 前端页面 | 12 个页面 + 404 |
| 前端单测 | 62 个 Vitest |
| E2E | 7 个（6 Mock + 1 真实 MySQL 后端） |
| AI 评测 | 105 条用例，真实 DeepSeek 105/105，平均 1.61s，P95 2.56s |
| 数据库 | H2 默认；MySQL 8.0.29 实跑 |

## 3. 架构

```text
浏览器
  ├─ Vue 3 + TS + Pinia + Element Plus
  ├─ Axios：Result 解包 / JWT / 401 静默刷新
  └─ /assistant：fetch SSE 流式渲染
        │
        ▼
Spring Boot 4.1 / Java 21
  ├─ Security：JWT Filter + 黑名单 + BCrypt
  ├─ Controller：用户端 7 个 + Auth + AI
  ├─ Service：订单状态机 / 库存 / 超时 / AI 工具
  ├─ JPA + H2 / MySQL
  └─ OpenAI 兼容 LLM（DeepSeek），Key 仅服务端环境变量
```

## 4. 核心技术点与面试回答

### Q1：为什么用 JWT，不用 Session？

JWT 无状态，适合前后端分离和横向扩展，服务端不需要保存会话；前端把 Token 放 `localStorage`，请求带 `Authorization: Bearer`。代价是登出/失效不能靠删 Session，需要黑名单，这也是我实现 TokenBlacklist 的原因。

### Q2：JWT 无状态，登出怎么让 Token 失效？

登出时解析 Token 的过期时间，把 Token 放进内存黑名单，Filter 每次校验都查黑名单；黑名单项到自然过期时间自动清理。当前是单机 `ConcurrentHashMap`，多实例应换 Redis。

### Q3：Refresh 怎么做？旧 Token 还能用吗？

`/api/auth/refresh` 用当前 Access Token 换新 Token，不要求密码。按契约旧 Token 不拉黑，在原有效期内仍可访问，新旧共存；过期/已登出的 Token 刷新返回 401。前端在临期 60 秒或 401 时静默刷新一次，失败才跳登录。

### Q4：401 和 403 怎么区分？

401 是身份不通过：无 Token、签名错误、Token 过期、已登出；403 是已认证但无权限。当前项目只有 user 角色，所以主要处理 401；返回统一 `Result` + `20001/20002`，前端拦截器按码清 Token。

### Q5：库存怎么防止超卖？

不能“先查再减”，并发下会超卖。我用原子 SQL：

```sql
UPDATE dish SET stock = stock - ? WHERE id = ? AND stock >= ?
```

受影响行数为 0 就是库存不足，抛 `30006`。并加了并发测试：库存 1 时两笔并发下单，只有一笔成功。

### Q6：取消订单怎么保证只回补一次库存？

取消用条件更新：

```sql
UPDATE orders SET status='CANCELED'
WHERE id=? AND status IN ('PENDING_PAY','PENDING_ACCEPT')
```

只有更新成功的那次才回补库存、写时间轴；并发取消只有一个请求成功，另一个返回 `40002`。

### Q7：超时未支付自动取消怎么做的？

`@Scheduled` 每 60 秒扫描 `PENDING_PAY` 且下单时间超过 15 分钟的订单，用条件更新抢取消权，成功才回补库存、写时间轴。测试里关闭调度线程，直接调 Service 固定时间断言，并验证重复扫描幂等。

### Q8：订单状态机有哪些状态？

`PENDING_PAY → PENDING_ACCEPT → ACCEPTED → DELIVERING → COMPLETED`，以及 `PENDING_PAY/PENDING_ACCEPT → CANCELED`。支付、取消、确认收货都校验当前状态，非法流转返回 `40002`；15 个状态机测试 + 并发/库存/超时测试。

### Q9：AI 助手怎么调用真实业务？

LLM 走 OpenAI 兼容协议（DeepSeek），后端定义 4 个工具：

- `searchDishes`：查菜品/价格
- `searchShops`：按评分找商家
- `getOrderStatus`：查当前用户订单
- `addToCart`：加购物车

模型返回 `tool_calls` 后，后端执行工具、把结果作为 `tool` 消息回传，最多 3 轮，最后生成回答。无 Key 或调用失败时降级规则助手；AI 不能直接下单/支付，是安全边界。

### Q10：SSE 流式怎么实现？

Provider 的 `stream:true` 返回 `data:` 行；后端用 Java HttpClient 逐行解析 `delta.content`，通过 `SseEmitter` 推 `event=delta`，结束后推 `event=done` 带完整 `AiChatResponse`。前端用 `fetch` + `ReadableStream` 解析，逐字渲染；工具调用阶段通常没有文本 token，属于正常。

### Q11：AI 安全怎么做的？

- Key 只在后端环境变量 `AI_API_KEY`，前端不接触
- 输入 ≤ 500 字
- 提示词注入/索要 Key/数据库密码直接拒绝，不调用模型
- 每用户 60 秒最多 20 次限流
- AI 只读查询/加购，不暴露下单/支付工具

### Q12：评测怎么做的？100% 可信吗？

105 条固定用例，覆盖推荐、订单、预算、安全边界和配送/退款等规则；脚本校验 `code`、`actions`、关键字和延迟。调优前真实 DeepSeek 27/30，补 `searchShops`、`searchKnowledge`、向量 RAG 和提示词后 105/105。**这是固定集回归结果，不代表任意问题 100% 正确**，样本量仍不算大，后续应加人工复核与 LLM-as-judge。

### Q15：多轮对话怎么做的？

前端生成并持久化 `sessionId` 到 localStorage，每次请求带上；后端 `AiSessionStore` 按 sessionId 保存最近 12 条 user/assistant 消息（30 分钟 TTL），调用 LLM 前拼在 system 后面。只存最终文本，不存工具中间态，避免上下文膨胀；单机内存，多实例应换 Redis。前端有「新对话」按钮重置 session。

### Q16：AI 的延迟/成功率/成本怎么观测？

`AiMetrics` 记录请求数、失败数、总延迟和最近 500 次样本，`/api/ai/metrics` 返回成功率、P95、prompt/completion/total tokens。实测普通请求 `1397 prompt + 67 completion = 1464 tokens`；两次请求累计 3047 tokens、平均 2061ms、P95 2607ms。费用按 provider 单价乘 token 数即可，暂未按价格换算。

### Q17：RAG 怎么做的？

当前是 **bge-m3 向量检索**：本机 Ollama 把 8 条知识文档编码成 1024 维向量，查询时余弦相似度取 Top3，阈值 0.60 过滤误召回；Ollama 不可用时回退关键词。LLM 通过 `searchKnowledge` 工具调用。局限是内存向量库、文档只有 8 条，生产应换 pgvector/Milvus 并加 rerank。

### Q18：LLM-as-judge 怎么做的？

`scripts/eval-ai-judge.ps1` 读取最近一次评测明细，把用户问题、期望工具/关键词、实际回复交给 judge，按相关性/事实一致性/安全 1–5 分，输出均分与低分案例。支持 DeepSeek 或本机 Ollama。DeepSeek judge 跑到 59/105 时余额不足（HTTP 402，余额 0.02 元），所以没有把它当作最终质量结论；本地 1.5B judge 只验证了链路。充值后可直接复跑。

### Q13：为什么 H2 和 MySQL 都支持？

H2 零配置，适合测试和本地快速启动；MySQL 用于真实环境验证。两套 schema/seed 脚本分开，MySQL 用 `mysql` profile；测试用 H2 内存库，保证快和隔离。生产应上 Flyway 做版本化迁移，而不是每次 `REPLACE INTO`。

### Q14：这个项目最大的不足？

- 没有商家端/管理端，只有用户端 + 后端用户侧
- 支付是 Mock，没有真实渠道
- Token 黑名单、AI 限流是单机内存，多实例需 Redis
- 数据库迁移没有 Flyway
- AI 评测集只有 105 条，且 judge 因余额不足未完整跑完
- 真实 LLM 调用会产生费用，不能无限复跑

## 5. 简历写法

### AI 应用开发方向

> **校园外卖系统（个人项目，Vue 3 + Spring Boot 4）**
> - 基于 Function Calling + SSE 实现 AI 点餐助手，调用菜品/商家/订单/购物车工具，支持流式输出与规则降级
> - 设计 105 条评测集，真实 DeepSeek + 向量 RAG 调优后 105/105，平均 1.61s、P95 2.56s
> - JWT 登录/登出/刷新 + BCrypt + Token 黑名单；前端 401 静默续期
> - 库存原子扣减、取消/超时幂等回补；75 个 JUnit + 62 个 Vitest + 7 个 E2E

### Java 后端方向

> - Spring Boot 4 + JPA + Security，36 个 REST 接口、13 个实体；JWT 无状态鉴权与统一错误码
> - 订单状态机、库存并发控制、15 分钟超时取消；75 个集成测试覆盖鉴权/状态流转/并发
> - H2/MySQL 双模式、本地 CI 脚本、接口契约文档

## 6. 演示顺序（3 分钟）

1. 登录：`/login`，演示 JWT 与 401 跳转
2. 点餐：商家 → 加购 → 结算 → 支付成功
3. 订单：列表/详情/取消/确认收货
4. AI 助手：问“推荐一杯奶茶”“推荐评分高的店”“查订单 CE202610130001”
5. 打开 `docs/ai-evaluation.md` 讲评测与调优

## 7. 常用命令

```powershell
# 启动 MySQL 3307（已配置开机自启，可手动）
D:\mysql\start-fooddelivery-mysql.ps1

# 后端（MySQL + JWT）
D:\mysql\run-fooddelivery-backend.ps1

# 前端
D:\mysql\run-fooddelivery-frontend.ps1

# 测试
cd backend; .\mvnw.cmd test
cd frontend/user; pnpm test; pnpm test:e2e
powershell -File scripts/e2e-real.ps1
powershell -File scripts/eval-ai.ps1 -BaseUrl http://127.0.0.1:8082
```

## 8. 不要说的话

- 不要说“三端闭环”“生产级高并发”“真实支付”
- 不要把规则基线的 100% 说成大模型效果
- 不要背不出库存/取消/超时的条件更新
- 不要说 AI 能直接下单/支付
