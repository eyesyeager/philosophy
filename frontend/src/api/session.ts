import { request } from '@/utils/request'
import type {
  Page,
  SessionBrief,
  SessionDetail,
  CreateSessionReq,
  CreateSessionResp,
  UpdateSessionReq,
} from './types'

export function createSession(body: CreateSessionReq): Promise<CreateSessionResp> {
  return request({ url: '/api/v1/sessions', method: 'POST', data: body })
}

export interface SessionListQuery {
  keyword?: string
  includeDeleted?: boolean
  page?: number
  pageSize?: number
}

export function fetchSessions(params: SessionListQuery = {}): Promise<Page<SessionBrief>> {
  return request({ url: '/api/v1/sessions', method: 'GET', params })
}

export function fetchSessionDetail(id: number): Promise<SessionDetail> {
  return request({ url: `/api/v1/sessions/${id}`, method: 'GET' })
}

export function updateSession(id: number, body: UpdateSessionReq): Promise<SessionBrief> {
  return request({ url: `/api/v1/sessions/${id}`, method: 'PATCH', data: body })
}

export function deleteSession(id: number): Promise<{ sessionId: number; deletedAt: string }> {
  return request({ url: `/api/v1/sessions/${id}`, method: 'DELETE' })
}
