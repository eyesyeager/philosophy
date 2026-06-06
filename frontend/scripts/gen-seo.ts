/**
 * 构建期 SEO 资产生成脚本（KD-08）。
 * 在 vite-ssg build 之后运行：拉取已部署后端的 published 内容，生成 sitemap.xml / robots.txt。
 * 用法：VITE_API_DOMAIN=https://api.example.com SITE_URL=https://example.com npm run gen:seo
 *
 * 注意：robots 的 disallow 路径来自 sys_config seo.robots.disallow（构建期可经接口/配置注入）。
 */
import { writeFileSync, mkdirSync } from 'node:fs'
import { resolve } from 'node:path'

const API = process.env.VITE_API_DOMAIN || ''
const SITE = process.env.SITE_URL || 'https://example.com'
const OUT = resolve(process.cwd(), 'dist')

interface Item { slug: string }

async function getList(path: string): Promise<Item[]> {
  if (!API) return []
  try {
    const res = await fetch(`${API}${path}`).then((r) => r.json())
    return res?.data?.list ?? []
  } catch (e) {
    console.warn(`[gen-seo] fetch ${path} failed:`, e)
    return []
  }
}

async function main() {
  const urls: string[] = ['/', '/philosophers', '/topics', '/schools']
  for (const p of await getList('/api/v1/philosophers?pageSize=50')) urls.push(`/philosophers/${p.slug}`)
  for (const t of await getList('/api/v1/topics?pageSize=50')) urls.push(`/topics/${t.slug}`)
  for (const s of await getList('/api/v1/schools')) urls.push(`/schools/${s.slug}`)

  const sitemap =
    `<?xml version="1.0" encoding="UTF-8"?>\n` +
    `<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n` +
    urls.map((u) => `  <url><loc>${SITE}${u}</loc></url>`).join('\n') +
    `\n</urlset>\n`

  // 受限页禁止索引（seo.robots.disallow）
  const robots = `User-agent: *\nDisallow: /chat/\nDisallow: /me\nDisallow: /api/\nSitemap: ${SITE}/sitemap.xml\n`

  mkdirSync(OUT, { recursive: true })
  writeFileSync(resolve(OUT, 'sitemap.xml'), sitemap, 'utf-8')
  writeFileSync(resolve(OUT, 'robots.txt'), robots, 'utf-8')
  console.log(`[gen-seo] wrote sitemap.xml (${urls.length} urls) and robots.txt`)
}

main()
