import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { ChatMessage, Quota, SessionDetail } from '@/api/types'

/**
 * 对话 store：管理当前会话的消息流、流式状态、配额、会话元信息。
 * 实现 api-spec §6.3 状态机：streaming/completed/failed/interrupted/superseded。
 */
export const useChatStore = defineStore('chat', () => {
  const sessionId = ref<number | null>(null)
  const session = ref<SessionDetail['session'] | null>(null)
  const messages = ref<ChatMessage[]>([])
  const suggestions = ref<string[]>([])
  const streaming = ref(false)
  /** 等待首字（已发 start 未收 delta），用于"正在思考" */
  const waitingFirstToken = ref(false)
  const quota = ref<Quota>({ used: 0, limit: 30, remaining: 30 })

  function hydrate(detail: SessionDetail): void {
    sessionId.value = detail.session.sessionId
    session.value = detail.session
    messages.value = detail.messages
    quota.value = detail.quota
    streaming.value = false
    waitingFirstToken.value = false
    // 取最后一条 assistant 的 suggestions 作为当前追问
    const lastAssistant = [...detail.messages].reverse().find((m) => m.role === 'assistant' && m.status === 'completed')
    suggestions.value = lastAssistant?.suggestions ?? []
  }

  function appendUserMessage(content: string, clientMessageId: string): ChatMessage {
    // 临时负数 id，待 message_start 回填真实 id
    const tmp: ChatMessage = {
      id: -Date.now(),
      role: 'user',
      content,
      status: 'completed',
      createdAt: new Date().toISOString(),
    }
    messages.value.push(tmp)
    // 同步追加一个 pending 的 assistant 占位
    return tmp
  }

  function startAssistant(assistantMessageId: number, userMessageId: number, tmpUserId: number, meta: { promptVersion?: string; modelName?: string }): void {
    // 回填 user message 真实 id
    const u = messages.value.find((m) => m.id === tmpUserId)
    if (u) u.id = userMessageId
    messages.value.push({
      id: assistantMessageId,
      role: 'assistant',
      content: '',
      status: 'streaming',
      promptVersion: meta.promptVersion,
      modelName: meta.modelName,
      parentMessageId: userMessageId,
      createdAt: new Date().toISOString(),
    })
    suggestions.value = []
  }

  function appendDelta(messageId: number, content: string): void {
    const m = messages.value.find((x) => x.id === messageId)
    if (m) {
      m.content += content
      m.status = 'streaming'
    }
    waitingFirstToken.value = false
  }

  function setSuggestions(messageId: number, items: string[]): void {
    const m = messages.value.find((x) => x.id === messageId)
    if (m) m.suggestions = items
    suggestions.value = items
  }

  function endMessage(messageId: number, status: ChatMessage['status'], q?: Quota): void {
    const m = messages.value.find((x) => x.id === messageId)
    if (m) m.status = status
    if (q) quota.value = q
    streaming.value = false
    waitingFirstToken.value = false
  }

  function failMessage(messageId: number, errMsg: string): void {
    const m = messages.value.find((x) => x.id === messageId)
    if (m) {
      m.status = 'failed'
      if (!m.content) m.content = errMsg
    }
    streaming.value = false
    waitingFirstToken.value = false
  }

  /** 网络中断：把当前 streaming 消息标记 interrupted */
  function markInterrupted(messageId: number | null): void {
    const target = messageId
      ? messages.value.find((x) => x.id === messageId)
      : [...messages.value].reverse().find((m) => m.role === 'assistant' && m.status === 'streaming')
    if (target) target.status = 'interrupted'
    streaming.value = false
    waitingFirstToken.value = false
  }

  /** 重答：把旧 assistant 标记 superseded */
  function markSuperseded(messageId: number): void {
    const m = messages.value.find((x) => x.id === messageId)
    if (m) m.status = 'superseded'
  }

  function reset(): void {
    sessionId.value = null
    session.value = null
    messages.value = []
    suggestions.value = []
    streaming.value = false
    waitingFirstToken.value = false
  }

  return {
    sessionId, session, messages, suggestions, streaming, waitingFirstToken, quota,
    hydrate, appendUserMessage, startAssistant, appendDelta, setSuggestions,
    endMessage, failMessage, markInterrupted, markSuperseded, reset,
  }
})
