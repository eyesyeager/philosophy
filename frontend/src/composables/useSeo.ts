import { getCurrentInstance } from 'vue'
import { injectHead, useHead } from '@unhead/vue'
import type { ActiveHeadEntry, UseHeadInput, VueHeadClient } from '@unhead/vue'
import type { SeoMeta } from '@/api/types'
import { absoluteUrl } from '@/utils/site'

interface SeoInput {
  title?: string
  description?: string
  canonical?: string
  ogImageUrl?: string
  jsonLd?: Record<string, unknown> | null
  noindex?: boolean
  siteName?: string
}

/** 将 SeoInput 规整为 unhead 的 head 输入（唯一 title/description/og/twitter/canonical + JSON-LD）。 */
function toHeadInput(input: SeoInput): UseHeadInput<never> {
  const meta: Record<string, unknown>[] = []

  if (input.description) {
    meta.push({ name: 'description', content: input.description })
    meta.push({ property: 'og:description', content: input.description })
    meta.push({ name: 'twitter:description', content: input.description })
  }
  const fullTitle = input.title || input.siteName || '耶瞳哲域'
  meta.push({ property: 'og:title', content: fullTitle })
  meta.push({ property: 'og:type', content: 'website' })
  meta.push({ name: 'twitter:title', content: fullTitle })
  meta.push({ name: 'twitter:card', content: input.ogImageUrl ? 'summary_large_image' : 'summary' })
  if (input.siteName) meta.push({ property: 'og:site_name', content: input.siteName })
  if (input.ogImageUrl) {
    meta.push({ property: 'og:image', content: input.ogImageUrl })
    meta.push({ name: 'twitter:image', content: input.ogImageUrl })
  }
  if (input.canonical) meta.push({ property: 'og:url', content: input.canonical })
  if (input.noindex) meta.push({ name: 'robots', content: 'noindex, nofollow' })

  const link: Record<string, unknown>[] = []
  if (input.canonical) link.push({ rel: 'canonical', href: input.canonical })

  const script: Record<string, unknown>[] = []
  if (input.jsonLd && Object.keys(input.jsonLd).length > 0) {
    script.push({ type: 'application/ld+json', innerHTML: JSON.stringify(input.jsonLd) })
  }

  return {
    title: input.title,
    meta: meta as never,
    link: link as never,
    script: script as never,
  }
}

/**
 * 统一 SEO head 注入（vite-ssg 构建期 + 运行时）—— 同步调用场景。
 * ⚠️ 必须在组件 setup 同步阶段调用（如列表页顶层），不能在 await 之后调用。
 * 异步注入（详情页 onServerPrefetch/load）请使用 useSeoController()。
 */
export function useSeo(input: SeoInput): void {
  useHead(toHeadInput(input))
}

/**
 * SEO 控制器（BUG-002 修复核心）：
 * 在 setup 同步阶段调用以捕获 unhead 的 head 实例（injectHead 依赖组件上下文）。
 * 返回 set()，可在 onServerPrefetch / 异步 load() 中安全注入——
 * 此时已脱离 setup 上下文，因此不再走 useHead（其 client 分支会触发 watchEffect/
 * 生命周期钩子并隐式调用 injectHead()，导致 "Unhead is missing Vue context"）。
 *
 * 改为：
 * - SSG 构建期（无 window）：直接 head.push(input, { mode: 'server' })，
 *   确保 renderDOMHead 把 title/description/og/twitter/canonical/JSON-LD 真正写入静态 HTML。
 * - 客户端运行时：在 setup 同步阶段用 useHead 创建响应式 entry，异步阶段仅 entry.patch()，
 *   既保证 hydration 一致，又避免脱离上下文调用 useHead。
 */
export function useSeoController() {
  // setup 同步阶段：此处有活动组件实例，injectHead() 可拿到 vite-ssg 安装的同一个 head 实例
  const head = injectHead() as VueHeadClient<never>
  const isServer = typeof window === 'undefined'
  let entry: ActiveHeadEntry<UseHeadInput<never>> | undefined

  // 客户端：在 setup 同步阶段先建立占位 entry（持有响应式上下文），
  // 之后异步 set() 只做 patch，不再触碰 setup 依赖。
  if (!isServer && getCurrentInstance()) {
    const created = useHead({}, { head })
    if (created) entry = created
  }

  function set(input: SeoInput): void {
    const headInput = toHeadInput(input)
    if (isServer) {
      // 构建期：用闭包持有的 head 显式 server push（不依赖当前调用栈的组件上下文）
      if (entry) entry.patch(headInput)
      else entry = head.push(headInput, { mode: 'server' })
      return
    }
    if (entry) {
      entry.patch(headInput)
    } else {
      // 兜底：若同步阶段未建立 entry（无组件实例），显式传 head 创建，避免隐式 injectHead
      const created = useHead(headInput, { head })
      if (created) entry = created
    }
  }

  return { set }
}

/** 从 SeoMeta + jsonLd 构造 SEO 输入；canonical 统一生成构建期可用的绝对 URL。 */
export function fromSeoMeta(
  seo: SeoMeta | undefined,
  jsonLd: Record<string, unknown> | undefined,
  siteName: string,
  path?: string,
  fallbackTitle?: string,
): SeoInput {
  // title 优先后端 seo.title；缺失时用实体名拼站点名，避免回退到全站默认 title（BUG-002）
  const title =
    seo?.title || (fallbackTitle ? `${fallbackTitle} · ${siteName}` : undefined)
  return {
    title,
    description: seo?.description,
    canonical: absoluteUrl(path ?? '/', seo?.canonical),
    ogImageUrl: seo?.ogImageUrl,
    jsonLd: jsonLd ?? null,
    siteName,
  }
}
