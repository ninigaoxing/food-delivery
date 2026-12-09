/** AI 点餐助手类型。 */
export interface AiChatPayload {
  message: string
  /** 多轮会话 id；为空时后端按单轮处理 */
  sessionId?: string
}

export interface AiTokenUsage {
  promptTokens: number
  completionTokens: number
  totalTokens: number
}

export interface AiChatResponse {
  reply: string
  /** llm = 真实大模型；rule = 未配置 Key 时的规则兜底；mock = 前端 Mock */
  source: string
  actions: string[]
  /** provider 返回的 token 用量；规则兜底为 0 */
  usage?: AiTokenUsage
}
