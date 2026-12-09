import { http } from '@/utils/request'
import type { AiChatResponse } from '@/types'

/** AI 点餐助手（后端代理 LLM，前端不接触 API Key）。 */
export function chatWithAssistant(message: string): Promise<AiChatResponse> {
  return http<AiChatResponse>({ method: 'POST', url: '/ai/chat', data: { message } })
}
