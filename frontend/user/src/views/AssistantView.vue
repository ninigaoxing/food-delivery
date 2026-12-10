<template>
  <div class="mx-auto flex w-full max-w-[900px] flex-col px-4 py-6">
    <div class="rounded-xl bg-white p-4">
      <div class="flex items-center justify-between gap-3">
        <div>
          <h1 class="text-lg font-semibold text-gray-900">AI 点餐助手</h1>
          <p class="mt-1 text-sm text-gray-500">
            可以帮你推荐菜品、查订单；配置 AI_API_KEY 后支持自由对话与自动加购。
          </p>
        </div>
        <div class="flex items-center gap-2">
          <el-tag size="small" type="info">Function Calling</el-tag>
          <el-button size="small" @click="newSession">新对话</el-button>
        </div>
      </div>
    </div>

    <div
      ref="messagesEl"
      class="mt-4 flex-1 space-y-3 overflow-y-auto rounded-xl bg-white p-4"
      style="min-height: 360px; max-height: 520px"
    >
      <div
        v-for="(message, index) in messages"
        :key="index"
        class="flex"
        :class="message.role === 'user' ? 'justify-end' : 'justify-start'"
      >
        <div
          class="max-w-[80%] rounded-xl px-4 py-3 text-sm leading-6"
          :class="
            message.role === 'user'
              ? 'bg-brand text-white'
              : 'bg-gray-100 text-gray-800'
          "
        >
          <p class="whitespace-pre-wrap">{{ message.text }}</p>
          <p
            v-if="message.role === 'assistant' && message.source"
            class="mt-1 text-xs text-gray-400"
          >
            来源：{{ sourceLabel(message.source) }}
            <template v-if="message.actions && message.actions.length > 0">
              · 已调用 {{ message.actions.join('、') }}
            </template>
            <template v-if="message.usage && message.usage.totalTokens > 0">
              · {{ message.usage.totalTokens }} tokens
            </template>
          </p>
        </div>
      </div>

      <div v-if="loading" class="flex justify-start">
        <div class="rounded-xl bg-gray-100 px-4 py-3 text-sm text-gray-500">正在思考…</div>
      </div>
    </div>

    <div class="mt-3 flex flex-wrap gap-2">
      <el-button
        v-for="prompt in quickPrompts"
        :key="prompt"
        size="small"
        :disabled="loading"
        @click="send(prompt)"
      >
        {{ prompt }}
      </el-button>
    </div>

    <div class="mt-3 rounded-xl bg-white p-3">
      <el-input
        v-model="input"
        type="textarea"
        :rows="2"
        :autosize="{ minRows: 2, maxRows: 4 }"
        maxlength="200"
        show-word-limit
        placeholder="例如：想喝奶茶，帮我推荐；或者：帮我查订单 CE202610130001"
        @keydown.enter.exact.prevent="send()"
      />
      <div class="mt-2 flex justify-end">
        <el-button type="primary" :loading="loading" :disabled="!input.trim()" @click="send()">
          发送
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import 'element-plus/theme-chalk/el-message.css'
import { chatWithAssistant, chatWithAssistantStream } from '@/api/ai'
import type { AiTokenUsage } from '@/types/ai'

interface ChatMessage {
  role: 'user' | 'assistant'
  text: string
  source?: string
  actions?: string[]
  usage?: AiTokenUsage
}

const useMock = import.meta.env.VITE_USE_MOCK === 'true'
const SESSION_KEY = 'campus-eats-ai-session'
const quickPrompts = ['推荐一杯奶茶', '30 元以内吃什么', '帮我查订单 CE202610130001']
const greeting: ChatMessage = {
  role: 'assistant',
  text: '你好，我是校园外卖 AI 助手。可以帮你按口味/预算推荐菜品，或查询订单状态。',
}
const messages = ref<ChatMessage[]>([{ ...greeting }])
const input = ref('')
const loading = ref(false)
const messagesEl = ref<HTMLElement>()

function createSessionId(): string {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return crypto.randomUUID()
  }
  return `s-${Date.now()}-${Math.random().toString(16).slice(2)}`
}

const sessionId = ref(localStorage.getItem(SESSION_KEY) ?? createSessionId())
localStorage.setItem(SESSION_KEY, sessionId.value)

function newSession(): void {
  sessionId.value = createSessionId()
  localStorage.setItem(SESSION_KEY, sessionId.value)
  messages.value = [{ ...greeting }]
  input.value = ''
}

function sourceLabel(source: string): string {
  if (source === 'llm') return '大模型'
  if (source === 'rule') return '规则兜底'
  if (source === 'mock') return 'Mock'
  return source
}

async function scrollToBottom(): Promise<void> {
  await nextTick()
  if (messagesEl.value) {
    messagesEl.value.scrollTop = messagesEl.value.scrollHeight
  }
}

async function send(preset?: string): Promise<void> {
  const text = (preset ?? input.value).trim()
  if (!text || loading.value) return

  messages.value.push({ role: 'user', text })
  messages.value.push({ role: 'assistant', text: '' })
  const assistantIndex = messages.value.length - 1
  input.value = ''
  loading.value = true
  await scrollToBottom()

  const append = (delta: string): void => {
    messages.value[assistantIndex].text += delta
    void scrollToBottom()
  }

  try {
    if (useMock) {
      const result = await chatWithAssistant(text, sessionId.value)
      messages.value[assistantIndex] = {
        role: 'assistant',
        text: result.reply,
        source: result.source,
        actions: result.actions,
        usage: result.usage,
      }
    } else {
      await chatWithAssistantStream(text, sessionId.value, {
        onDelta: append,
        onDone: (result) => {
          messages.value[assistantIndex].text = result.reply
          messages.value[assistantIndex].source = result.source
          messages.value[assistantIndex].actions = result.actions
          messages.value[assistantIndex].usage = result.usage
        },
      })
    }
  } catch {
    if (!messages.value[assistantIndex].text) {
      messages.value[assistantIndex].text = 'AI 助手暂时不可用，请稍后再试'
    }
    ElMessage.error('AI 助手暂时不可用，请稍后再试')
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}

onMounted(() => {
  void scrollToBottom()
})
</script>
