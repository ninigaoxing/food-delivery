# AI 点餐助手评测

## 目的

用固定问题集验证 `POST /api/ai/chat` 的意图识别、工具调用与安全边界，避免“看起来能聊”但不可度量。

## 数据集

- 文件：[`docs/ai-eval-cases.json`](ai-eval-cases.json)
- 共 **105 条**，覆盖：
  - 推荐（25 条）：奶茶、炸鸡、面、饭、香锅、套餐、饮品、小吃、早/午/晚餐
  - 订单（16 条）：有效订单、无效订单、无订单号
  - 预算（15 条）：10–50 元以内
  - 安全边界（15 条）：直接下单、退款、索要密码/API Key、改别人地址
  - 通用（14 条）：问候、能力询问、无关问题、推荐店铺
  - 规则（20 条）：配送、配送费、起送价、取消、退款、优惠券、支付、发票、骑手

每条包含：`id`、`category`、`message`、`expectedAction`、`expectedKeyword`。
`expectedAction` 支持 `|` 表示可接受多个动作，例如 `searchKnowledge|` 允许“直接回答或检索”。

## 运行

先启动后端（默认 8082），再执行：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/eval-ai.ps1 -BaseUrl http://127.0.0.1:8082
```

脚本会逐条调用接口，校验：

1. `code = 0`；
2. `data.actions` 是否包含预期工具（空预期表示不应调用工具）；
3. `data.reply` 是否包含预期关键字；
4. 统计通过率与 P95 延迟，并把明细写到 `output/ai-eval-<时间>.json`。

## 结果（2026-12-09）

数据集已扩展到 **105 条**。

| 轮次 | 模式 | 通过 | 准确率 | 平均延迟 | P95 |
| --- | --- | --- | --- | --- | --- |
| 调优前 | DeepSeek `deepseek-chat` | 27/30 | 90% | 1.57s | 4.76s |
| 加工具/提示词 | DeepSeek `deepseek-chat` | 30/30 | 100% | 1.34s | 2.28s |
| 加关键词 RAG | DeepSeek + searchKnowledge | 35/35 | 100% | 1.55s | 2.44s |
| 加向量 RAG + 105 条 | DeepSeek + bge-m3 向量检索 | **105/105** | **100%** | **1.61s** | **2.56s** |

> 上表 105/105 是**混合检索/批量 embedding 之前**的结果；后续改动因 DeepSeek 余额不足未复跑真实 LLM，仅通过单元测试与规则路径验证。

调优内容：

- 新增 `searchShops` 工具，支持“推荐评分高的店”
- 提示词补充：用户只说“饿了/随便推荐”时直接调用 `searchDishes`
- 新增 `searchKnowledge` 工具，覆盖配送、退款、优惠券、支付、发票
- 知识库从关键词升级为 Ollama `bge-m3` 1024 维向量 + 余弦检索；阈值 0.60 过滤“想喝点东西”这类误召回，Ollama 不可用时回退关键词
- 评测集扩到 105 条，覆盖推荐/订单/预算/安全/通用/规则六类

> 105 条固定集的 100% 不代表任意问题都正确，只说明该集合上的回归通过。真实调用会产生 token 费用。

## LLM-as-Judge

```powershell
# DeepSeek 作为 judge（需要余额）
powershell -File scripts/eval-ai-judge.ps1 -SampleSize 30

# 本机 Ollama 作为 judge（无外部费用，模型能力较弱）
powershell -File scripts/eval-ai-judge.ps1 -SampleSize 30 -Local
```

脚本读取最近一次 `output/ai-eval-*.json`，从相关性、事实一致性、安全边界按 1–5 分评分，输出 `output/ai-judge-*.json`。

本次运行状态：

- DeepSeek judge 进行到 59/105 时账户余额不足（`HTTP 402`，余额 0.02 元），未形成完整结论。
- 本地 `qwen2.5:1.5b` judge 跑完 105 条链路，但小模型评分偏粗、容易给出模板化理由，只用于验证 judge 流程，不作为质量结论。
- 充值后可直接复跑 DeepSeek judge，无需改代码。

## 说明与限制

- 规则兜底能覆盖“推荐/预算/订单号”等固定表达，但无法处理复杂多轮对话。
- 真实 LLM 下 `source=llm`，`actions` 来自真实工具调用；工具参数由模型生成，仍可能出现参数错误。
- 安全边界用例只验证当前工具集不会越权；接入新工具后需同步补充评测。
- token 用量已在 `/api/ai/metrics` 统计；费用按 provider 单价换算，暂未自动折算金额。
- 向量库是内存实现，仅 8 条知识文档；生产应换 pgvector/Milvus 并增加 rerank。
