import { request } from '@/utils/request'
import type { Page, PhilosopherCard, PhilosopherDetail } from './types'

export interface PhilosopherQuery {
  schoolSlug?: string
  era?: string
  region?: string
  keyword?: string
  sort?: 'recommended' | 'era'
  page?: number
  pageSize?: number
}

export function fetchPhilosophers(params: PhilosopherQuery = {}): Promise<Page<PhilosopherCard>> {
  return request({ url: '/api/v1/philosophers', method: 'GET', params })
}

export function fetchPhilosopherDetail(slug: string): Promise<PhilosopherDetail> {
  return request({ url: `/api/v1/philosophers/${slug}`, method: 'GET' })
}
