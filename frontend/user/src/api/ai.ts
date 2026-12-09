import { http } from '@/utils/request'
import { getToken, handleUnauthorized } from '@/utils/auth'
import type { AiChatResponse } from '@/types'

/** AI 点餐助手（非流式，Mock 与降级场景使用）。 */
export function chatWithAssistant(message: string, sessionId?: string): Promise<AiChatResponse> {
  return http<AiChatResponse>({
    method: 'POST',
    url: '/ai/chat',
    data: { message, sessionId },
  })
}

export interface AiStreamHandlers {
  onDelta: (delta: string) => void
  onDone: (result: AiChatResponse) => void
}

/**
 * SSE 流式对话：POST /api/ai/chat/stream，逐 token 回调。
 * 不用 axios 是因为需要读取 ReadableStream；401 仍复用统一登录失效处理。
 */
export async function chatWithAssistantStream(
  message: string,
  sessionId: string | undefined,
  handlers: AiStreamHandlers,
): Promise<void> {
  const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api'
  const token = getToken()
  const response = await fetch(`${baseURL}/ai/chat/stream`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify({ message, sessionId }),
  })

  if (response.status === 401) {
    handleUnauthorized()
    throw new Error('登录已失效')
  }
  if (!response.ok || !response.body) {
    throw new Error(`AI 流式接口失败：${response.status}`)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''
  let done = false

  const handleBlock = (block: string): void => {
    let event = 'message'
    const dataLines: string[] = []
    block.split('\n').forEach((line) => {
      if (line.startsWith('event:')) event = line.slice(6).trim()
      else if (line.startsWith('data:')) dataLines.push(line.slice(5).trimStart())
    })
    const data = dataLines.join('\n')
    if (!data) return

    if (event === 'delta') {
      handlers.onDelta(data)
    } else if (event === 'done') {
      const result = JSON.parse(data) as AiChatResponse
      done = true
      handlers.onDone(result)
    } else if (event === 'error') {
      throw new Error(data)
    }
  }

  while (true) {
    const { value, done: streamDone } = await reader.read()
    if (streamDone) break
    buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n')
    let index = buffer.indexOf('\n\n')
    while (index >= 0) {
      const block = buffer.slice(0, index)
      buffer = buffer.slice(index + 2)
      handleBlock(block)
      index = buffer.indexOf('\n\n')
    }
  }

  if (!done) {
    throw new Error('AI 流式响应未正常结束')
  }
}
