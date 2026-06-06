import { request } from '@/utils/request'
import type { Page, TopicCard, TopicDetail } from './types'

export interface TopicQuery {
  schoolSlug?: string
  keyword?: string
  page?: number
  pageSize?: number
}

export function fetchTopics(params: TopicQuery = {}): Promise<Page<TopicCard>> {
  return request({ url: '/api/v1/topics', method: 'GET', params })
}

export function fetchTopicDetail(slug: string): Promise<TopicDetail> {
  return request({ url: `/api/v1/topics/${slug}`, method: 'GET' })
}
