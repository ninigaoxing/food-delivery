/** AI 点餐助手类型。 */
export interface AiChatPayload {
  message: string
}

export interface AiChatResponse {
  reply: string
  /** llm = 真实大模型；rule = 未配置 Key 时的规则兜底；mock = 前端 Mock */
  source: string
  actions: string[]
}
