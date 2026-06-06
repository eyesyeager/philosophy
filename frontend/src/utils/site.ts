// 站点对外域名工具（BUG-002）。
// 构建期（vite-ssg）无 window，canonical 必须依赖注入的站点域名，禁止仅依赖运行时 location。
// 来源优先级：VITE_SITE_URL（构建/运行期注入） > 运行时 location.origin > 空串。

const RAW_SITE_URL = (import.meta.env.VITE_SITE_URL as string | undefined) || ''

/** 去除尾部斜杠，规整为 origin 形态（如 https://example.com） */
function normalizeOrigin(url: string): string {
  return url.replace(/\/+$/, '')
}

/** 返回站点 origin：SSG 期取注入域名；运行时优先注入域名，回退 location.origin。 */
export function siteOrigin(): string {
  if (RAW_SITE_URL) return normalizeOrigin(RAW_SITE_URL)
  if (typeof window !== 'undefined' && window.location?.origin) return window.location.origin
  return ''
}

/**
 * 构造绝对 canonical（构建期可用）。
 * @param path 形如 '/philosophers' 或 '/'，必须以 '/' 开头
 * @param fallback 后端返回的 seo.canonical（可能已是绝对地址）
 */
export function absoluteUrl(path: string, fallback?: string): string | undefined {
  if (fallback && /^https?:\/\//i.test(fallback)) return fallback
  const origin = siteOrigin()
  if (!origin) return fallback || undefined
  const p = path.startsWith('/') ? path : `/${path}`
  // 后端返回相对 canonical 时也拼成绝对地址
  if (fallback && fallback.startsWith('/')) return `${origin}${fallback}`
  return `${origin}${p}`
}
