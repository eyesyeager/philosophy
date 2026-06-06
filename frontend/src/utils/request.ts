import axios, { type AxiosInstance } from 'axios'
import type { ApiResult } from '@/api/types'
import {
  getToken,
  setToken,
  clearToken,
  redirectToSso,
  HEADER_TOKEN,
  AUTH_ERROR_CODES,
} from '@/utils/auth'

// 统一 request 封装（对齐接入文档 §3.3 + architecture KD-09）
const service: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_DOMAIN || '',
  timeout: 60 * 1000,
})

// 请求拦截器：注入 token
service.interceptors.request.use((cfg) => {
  const token = getToken()
  if (token) {
    cfg.headers = cfg.headers || {}
    cfg.headers[HEADER_TOKEN] = token
  }
  return cfg
})

// 响应拦截器：① 回写续期 token；② 鉴权失效跳登录
service.interceptors.response.use(
  (resp) => {
    // ① 单 token 续期回写
    const newToken = resp.headers[HEADER_TOKEN]
    if (newToken) {
      setToken(newToken as string)
    }
    // ② 鉴权失效统一处理（E002）
    const data = resp.data as ApiResult
    if (data && AUTH_ERROR_CODES.includes(data.code)) {
      clearToken()
      redirectToSso()
    }
    return data as unknown as never
  },
  (error) => {
    // 网络异常（E024）
    return Promise.reject(error)
  },
)

/** 业务调用：自动解包 ApiResult，非 200 抛错供调用方处理 */
export async function request<T = unknown>(config: Parameters<AxiosInstance['request']>[0]): Promise<T> {
  const res = (await service.request(config)) as unknown as ApiResult<T>
  if (res.code !== 200) {
    throw Object.assign(new Error(res.message), { code: res.code })
  }
  return res.data
}

export default service
