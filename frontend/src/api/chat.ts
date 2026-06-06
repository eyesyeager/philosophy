import { request } from '@/utils/request'
import { startSse, type SseHandlers } from '@/utils/sse'
import type { ChatStreamReq, ChatStopReq, ChatRegenerateReq } from './types'

/** 发起流式对话（SSE，KD-01）。返回 AbortController 供中断。 */
export function streamChat(body: ChatStreamReq, handlers: SseHandlers): AbortController {
  const controller = new AbortController()
  void startSse({ url: '/api/v1/chat/stream', body, handlers, signal: controller.signal })
  return controller
}

/** 重新回答（SSE）。 */
export function regenerateChat(body: ChatRegenerateReq, handlers: SseHandlers): AbortController {
  const controller = new AbortController()
  void startSse({ url: '/api/v1/chat/regenerate', body, handlers, signal: controller.signal })
  return controller
}

/** 通知后端中断生成。 */
export function stopChat(body: ChatStopReq): Promise<{ messageId: number; status: string }> {
  return request({ url: '/api/v1/chat/stop', method: 'POST', data: body })
}
