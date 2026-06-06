import { streamChat, regenerateChat, stopChat } from '@/api/chat'
import { useChatStore } from '@/stores/chat'
import type { ChatStreamReq, ChatRegenerateReq } from '@/api/types'

/** 生成幂等 clientMessageId */
function genClientId(): string {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) return `c-${crypto.randomUUID()}`
  return `c-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

/**
 * SSE 对话组合式（KD-01 / api-spec §六）。
 * 接管 message_start / delta / suggestions / message_end / error / done，
 * 并维护 chat store 的状态机。
 */
export function useSSE() {
  const chat = useChatStore()
  let controller: AbortController | null = null
  let currentAssistantId: number | null = null

  /** 发送一条用户消息并接收流式回答 */
  function send(content: string): void {
    if (chat.streaming || chat.sessionId == null) return
    const clientMessageId = genClientId()
    const tmpUser = chat.appendUserMessage(content, clientMessageId)
    const tmpUserId = tmpUser.id
    chat.streaming = true
    chat.waitingFirstToken = true
    currentAssistantId = null

    const req: ChatStreamReq = { sessionId: chat.sessionId, content, clientMessageId }
    controller = streamChat(req, {
      onMessageStart: (d) => {
        currentAssistantId = d.assistantMessageId
        chat.startAssistant(d.assistantMessageId, d.userMessageId, tmpUserId, {
          promptVersion: d.promptVersion,
          modelName: d.modelName,
        })
      },
      onDelta: (d) => chat.appendDelta(d.messageId, d.content),
      onSuggestions: (d) => chat.setSuggestions(d.messageId, d.suggestions),
      onMessageEnd: (d) => chat.endMessage(d.messageId, d.status, d.quota),
      onError: (d) => chat.failMessage(d.messageId, d.message),
      onDone: () => {
        chat.streaming = false
        chat.waitingFirstToken = false
      },
      onNetworkError: (e) => {
        console.error('[sse] network error', e)
        chat.markInterrupted(currentAssistantId)
      },
    })
  }

  /** 重新回答最后一条 assistant 消息 */
  function regenerate(assistantMessageId: number): void {
    if (chat.streaming || chat.sessionId == null) return
    chat.markSuperseded(assistantMessageId)
    chat.streaming = true
    chat.waitingFirstToken = true
    currentAssistantId = null

    const req: ChatRegenerateReq = { sessionId: chat.sessionId, assistantMessageId }
    controller = regenerateChat(req, {
      onMessageStart: (d) => {
        currentAssistantId = d.assistantMessageId
        // 重答不新增 user message：直接追加新 assistant
        chat.messages.push({
          id: d.assistantMessageId,
          role: 'assistant',
          content: '',
          status: 'streaming',
          promptVersion: d.promptVersion,
          modelName: d.modelName,
          parentMessageId: d.userMessageId,
          regeneratedFromId: assistantMessageId,
          createdAt: new Date().toISOString(),
        })
        chat.suggestions = []
      },
      onDelta: (d) => chat.appendDelta(d.messageId, d.content),
      onSuggestions: (d) => chat.setSuggestions(d.messageId, d.suggestions),
      onMessageEnd: (d) => chat.endMessage(d.messageId, d.status, d.quota),
      onError: (d) => chat.failMessage(d.messageId, d.message),
      onDone: () => {
        chat.streaming = false
        chat.waitingFirstToken = false
      },
      onNetworkError: (e) => {
        console.error('[sse] network error', e)
        chat.markInterrupted(currentAssistantId)
      },
    })
  }

  /** 用户主动中断 */
  async function stop(): Promise<void> {
    controller?.abort()
    if (chat.sessionId != null && currentAssistantId != null) {
      try {
        await stopChat({ sessionId: chat.sessionId, messageId: currentAssistantId })
        chat.markInterrupted(currentAssistantId)
      } catch (e) {
        console.error('[sse] stop failed', e)
        chat.markInterrupted(currentAssistantId)
      }
    } else {
      chat.markInterrupted(currentAssistantId)
    }
  }

  return { send, regenerate, stop }
}
