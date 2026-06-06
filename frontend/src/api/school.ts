import { request } from '@/utils/request'
import type { Page, SeoMeta } from './types'

export interface SchoolItem {
  slug: string
  nameZh: string
  nameEn?: string
  description: string
  philosopherCount: number
  topicCount: number
}

export interface SchoolDetail extends SchoolItem {
  era?: string
  region?: string
  philosophers: { slug: string; nameZh: string; nameEn?: string; avatarUrl: string; oneLiner: string }[]
  topics: { slug: string; title: string; intro: string }[]
  seo: SeoMeta
  jsonLd: Record<string, unknown>
}

export function fetchSchools(): Promise<Page<SchoolItem> | { list: SchoolItem[] }> {
  return request({ url: '/api/v1/schools', method: 'GET' })
}

export function fetchSchoolDetail(slug: string): Promise<SchoolDetail> {
  return request({ url: `/api/v1/schools/${slug}`, method: 'GET' })
}
