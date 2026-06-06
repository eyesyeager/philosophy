// 类型定义 —— 与 docs/api-spec.md §八 保持一致（唯一基线）

export interface ApiResult<T = unknown> {
  code: number
  message: string
  data: T
  timestamp: number
}

export interface Page<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}

export interface SchoolBrief { slug: string; nameZh: string; nameEn?: string }

export interface PhilosopherCard {
  id: number; code: string; slug: string
  nameZh: string; nameEn: string; originalName?: string
  avatarUrl: string; avatarAlt?: string
  birthDeath: string; countryRegion: string; era: string
  oneLiner: string; schools: SchoolBrief[]; thoughtTags: string[]
  sortWeight: number
}
export interface Quote { content: string; source?: string }
export interface SeoMeta { title: string; description: string; ogImageUrl?: string; canonical?: string }
export interface PhilosopherDetail extends PhilosopherCard {
  bio: string; works: string[]; quotes: Quote[]
  recommendedTopics: { id: number; slug: string; title: string }[]
  seo: SeoMeta; jsonLd: Record<string, unknown>
}

export interface TopicCard {
  id: number; code: string; slug: string
  title: string; intro: string
  schools: SchoolBrief[]
  recommendedPhilosophers: { slug: string; nameZh: string }[]
  seoKeywords: string[]; sortWeight: number
}
export interface TopicDetail {
  id: number; code: string; slug: string
  title: string; intro: string; body: string; bodyOutline: string[]
  schools: SchoolBrief[]
  recommendedPhilosophers: { id: number; slug: string; nameZh: string; avatarUrl: string; oneLiner: string }[]
  seoKeywords: string[]
  relatedTopics: { slug: string; title: string }[]
  seo: SeoMeta; jsonLd: Record<string, unknown>
}

export interface Quota { used: number; limit: number; remaining: number }

export type MessageStatus = 'pending' | 'streaming' | 'completed' | 'failed' | 'interrupted' | 'superseded'
export type MessageRole = 'user' | 'assistant' | 'system'

export interface ChatMessage {
  id: number; role: MessageRole; content: string; status: MessageStatus
  suggestions?: string[]; promptVersion?: string; modelName?: string
  parentMessageId?: number; regeneratedFromId?: number; createdAt: string
}

export interface SessionBrief {
  sessionId: number; title: string
  philosopher: { slug: string; nameZh: string; avatarUrl: string }
  topic?: { slug: string; title: string }
  lastMessagePreview?: string; messageCount: number
  isPinned: boolean; pinnedAt?: string; lastActiveAt: string; status: string
}
export interface CreateSessionResp {
  sessionId: number; title: string
  philosopher: { id: number; slug: string; nameZh: string; avatarUrl: string }
  topic?: { id: number; slug: string; title: string }
  welcomeMessage: string; suggestions: string[]; quota: Quota
}
export interface SessionDetail {
  session: {
    sessionId: number; title: string; mode: string
    philosopher: { id: number; slug: string; nameZh: string; avatarUrl: string; welcomeMessage: string }
    topic?: { id: number; slug: string; title: string }
    isPinned: boolean; status: string; lastActiveAt: string
  }
  messages: ChatMessage[]
  quota: Quota
}

export type SseEventType = 'message_start' | 'delta' | 'suggestions' | 'message_end' | 'error' | 'done'
export interface SseMessageStart { userMessageId: number; assistantMessageId: number; sessionId: number; promptVersion: string; modelName: string }
export interface SseDelta { messageId: number; content: string }
export interface SseSuggestions { messageId: number; suggestions: string[] }
export interface SseMessageEnd { messageId: number; status: MessageStatus; latencyFirstTokenMs?: number; latencyTotalMs?: number; quota?: Quota }
export interface SseError { messageId: number; code: number; message: string; status: 'failed' }
export interface SseDone { messageId: number }

export interface CreateSessionReq { philosopherId: number; topicId?: number | null; mode?: 'single' }
export interface UpdateSessionReq { title?: string; isPinned?: boolean }
export interface ChatStreamReq { sessionId: number; content: string; clientMessageId: string }
export interface ChatStopReq { sessionId: number; messageId: number }
export interface ChatRegenerateReq { sessionId: number; assistantMessageId: number }

export type FrontendConfig = Record<string, string | number | boolean | string[] | number[]>
