// 登录意图持久化（BUG-004）。
// 游客在议题页选择哲学家点击“登录后讨论”时，跳 SSO 前持久化“创建会话”意图；
// SSO 回跳后读取并自动续做（创建带议题上下文的会话），用完即清。
// 用 sessionStorage：仅当前标签页有效，刷新可保留，关闭标签即失效，避免长期残留。

const KEY = 'philo:pending-intent'

export interface CreateSessionIntent {
  action: 'create-session'
  topicId: number
  philosopherId: number
  philosopherSlug: string
  /** 写入时间戳，用于过期保护 */
  ts: number
}

function safeSessionStorage(): Storage | null {
  try {
    const t = '__t__'
    window.sessionStorage.setItem(t, t)
    window.sessionStorage.removeItem(t)
    return window.sessionStorage
  } catch {
    return null
  }
}

/** 意图有效期（毫秒）：超时视为失效，防止久置后误触发。 */
const MAX_AGE_MS = 10 * 60 * 1000

export function savePendingIntent(intent: Omit<CreateSessionIntent, 'ts'>): void {
  const ss = safeSessionStorage()
  if (!ss) return
  ss.setItem(KEY, JSON.stringify({ ...intent, ts: Date.now() }))
}

export function takePendingIntent(): CreateSessionIntent | null {
  const ss = safeSessionStorage()
  if (!ss) return null
  const raw = ss.getItem(KEY)
  if (!raw) return null
  ss.removeItem(KEY) // 用完即清（一次性）
  const data = JSON.parse(raw) as CreateSessionIntent
  if (!data || data.action !== 'create-session') return null
  if (!Number.isFinite(data.ts) || Date.now() - data.ts > MAX_AGE_MS) return null
  return data
}

export function clearPendingIntent(): void {
  const ss = safeSessionStorage()
  if (ss) ss.removeItem(KEY)
}
