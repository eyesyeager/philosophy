// SSO 鉴权工具（对齐 耶瞳用户中心接入文档 + architecture KD-09）
const TOKEN_KEY = 'authorization'

// 这些键最终来自 configStore（auth.client_id / auth.sso_url）；此处提供安全默认值（E021 降级）
const DEFAULT_CLIENT_ID = '659812'
const DEFAULT_SSO_URL = 'https://user.eyescode.top'

let memoryToken: string | null = null // localStorage 不可用时的内存降级（E023）

function safeLocalStorage(): Storage | null {
  try {
    const t = '__t__'
    window.localStorage.setItem(t, t)
    window.localStorage.removeItem(t)
    return window.localStorage
  } catch {
    return null
  }
}

export function getToken(): string | null {
  const ls = safeLocalStorage()
  if (ls) return ls.getItem(TOKEN_KEY)
  return memoryToken
}

export function setToken(token: string): void {
  const ls = safeLocalStorage()
  if (ls) ls.setItem(TOKEN_KEY, token)
  else memoryToken = token
}

export function clearToken(): void {
  const ls = safeLocalStorage()
  if (ls) ls.removeItem(TOKEN_KEY)
  memoryToken = null
}

/**
 * 回跳入口：保存 URL 中的 token 并立即清理 URL（防泄露，E003 / BUG-001）。
 * - 仅移除 authorization 参数，保留其他合法 query（如排序/筛选），避免误删业务参数。
 * - 解析存入 localStorage 后立即 history.replaceState 清除 URL token。
 * - 任意入口路径（首页/列表/动态详情/对话页）回跳都生效，刷新/二次进入不残留。
 * @returns 本次是否处理了 URL 中的 token
 */
export function saveTokenFromUrl(): boolean {
  if (typeof window === 'undefined') return false
  const qs = new URLSearchParams(location.search)
  const token = qs.get(TOKEN_KEY)
  if (!token) return false
  setToken(token)
  // 仅删除 authorization，保留其余 query 与 hash
  qs.delete(TOKEN_KEY)
  const rest = qs.toString()
  const cleanUrl = location.pathname + (rest ? `?${rest}` : '') + location.hash
  history.replaceState(null, '', cleanUrl)
  return true
}

/** 跳转 SSO 授权页，回跳到当前页 */
export function redirectToSso(clientId = DEFAULT_CLIENT_ID, ssoUrl = DEFAULT_SSO_URL): void {
  const redirect = encodeURIComponent(location.href)
  location.href = `${ssoUrl}/OAuth2?clientId=${clientId}&redirectUrl=${redirect}`
}

export const HEADER_TOKEN = TOKEN_KEY
export const AUTH_ERROR_CODES = [20000, 20001, 20002, 20003, 20004, 20005]
