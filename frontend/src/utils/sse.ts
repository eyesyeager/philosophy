import { getToken, setToken, HEADER_TOKEN } from '@/utils/auth'
import type {
  SseEventType,
  SseMessageStart,
  SseDelta,
  SseSuggestions,
  SseMessageEnd,
  SseError,
  SseDone,
} from '@/api/types'

// SSE 客户端（架构裁决 KD-01）：POST + fetch + ReadableStream，携带 authorization Header。
// 协议见 api-spec.md §六。

export interface SseHandlers {
  onMessageStart?: (d: SseMessageStart) => void
  onDelta?: (d: SseDelta) => void
  onSuggestions?: (d: SseSuggestions) => void
  onMessageEnd?: (d: SseMessageEnd) => void
  onError?: (d: SseError) => void
  onDone?: (d: SseDone) => void
  onNetworkError?: (e: unknown) => void
}

export interface SseOptions {
  url: string
  body: unknown
  handlers: SseHandlers
  signal?: AbortSignal
}

export async function startSse(opts: SseOptions): Promise<void> {
  const { url, body, handlers, signal } = opts
  const base = import.meta.env.VITE_API_DOMAIN || ''
  const token = getToken()

  try {
    const resp = await fetch(`${base}${url}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { [HEADER_TOKEN]: token } : {}),
        Accept: 'text/event-stream',
      },
      body: JSON.stringify(body),
      signal,
    })

    // 续期 token 回写（KD-09）
    const newToken = resp.headers.get(HEADER_TOKEN)
    if (newToken) setToken(newToken)

    if (!resp.body) {
      handlers.onNetworkError?.(new Error('no response body'))
      return
    }

    const reader = resp.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''

    while (true) {
      const { value, done } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })

      // SSE 事件以空行分隔
      let idx: number
      while ((idx = buffer.indexOf('\n\n')) !== -1) {
        const chunk = buffer.slice(0, idx)
        buffer = buffer.slice(idx + 2)
        dispatch(chunk, handlers)
      }
    }
  } catch (e) {
    // 用户主动中断（AbortError）不视为网络错误
    if ((e as Error)?.name === 'AbortError') return
    handlers.onNetworkError?.(e)
  }
}

function dispatch(chunk: string, handlers: SseHandlers): void {
  let event: SseEventType | '' = ''
  let dataLine = ''
  for (const line of chunk.split('\n')) {
    if (line.startsWith('event:')) event = line.slice(6).trim() as SseEventType
    else if (line.startsWith('data:')) dataLine += line.slice(5).trim()
  }
  if (!event || !dataLine) return
  let data: unknown
  try {
    data = JSON.parse(dataLine)
  } catch {
    return
  }
  switch (event) {
    case 'message_start': handlers.onMessageStart?.(data as SseMessageStart); break
    case 'delta': handlers.onDelta?.(data as SseDelta); break
    case 'suggestions': handlers.onSuggestions?.(data as SseSuggestions); break
    case 'message_end': handlers.onMessageEnd?.(data as SseMessageEnd); break
    case 'error': handlers.onError?.(data as SseError); break
    case 'done': handlers.onDone?.(data as SseDone); break
  }
}
