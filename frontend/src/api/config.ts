import { request } from '@/utils/request'
import type { FrontendConfig } from './types'

export function fetchFrontendConfig(): Promise<FrontendConfig> {
  return request({ url: '/api/v1/config/frontend', method: 'GET' })
}
