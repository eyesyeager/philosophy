import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'
import type {} from 'vite-ssg'

// vite-ssg 的 includedRoutes 在构建期枚举动态 slug 路由（KD-08）。
// 数据来源：构建期 HTTP 调用已部署后端（VITE_API_DOMAIN）拉取 published 内容。
export default defineConfig({
  plugins: [vue()],
  // 站点对外域名（BUG-002）：构建期注入绝对 canonical。
  // 优先 VITE_SITE_URL；未设置时回退 SITE_URL（与 gen-seo 脚本同源），避免重复配置。
  define: {
    'import.meta.env.VITE_SITE_URL': JSON.stringify(
      process.env.VITE_SITE_URL || process.env.SITE_URL || '',
    ),
  },
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    host: '0.0.0.0',
    port: 5173,
    // 允许任意主机访问（开发预览/隧道场景）
    allowedHosts: true,
  },
  preview: {
    host: '0.0.0.0',
    allowedHosts: true,
  },
  // vite-ssg 扩展选项
  ssgOptions: {
    script: 'async',
    formatting: 'minify',
    // 构建期枚举动态路由：失败时回退仅静态路由（KD-08 风险应对）
    includedRoutes: async (paths: string[]) => {
      const base = process.env.VITE_API_DOMAIN || ''
      const dynamic: string[] = []
      try {
        if (base) {
          const phi = await fetch(`${base}/api/v1/philosophers?pageSize=50`).then(r => r.json())
          for (const p of phi?.data?.list ?? []) dynamic.push(`/philosophers/${p.slug}`)
          const topics = await fetch(`${base}/api/v1/topics?pageSize=50`).then(r => r.json())
          for (const t of topics?.data?.list ?? []) dynamic.push(`/topics/${t.slug}`)
          const schools = await fetch(`${base}/api/v1/schools`).then(r => r.json())
          for (const s of schools?.data?.list ?? []) dynamic.push(`/schools/${s.slug}`)
        }
      } catch (e) {
        console.warn('[ssg] fetch dynamic routes failed, fallback to static routes only:', e)
      }
      // 受限页 /chat/* /me 不预渲染（CSR + noindex）；
      // 过滤掉含动态参数占位（:slug / :pathMatch 等）的字面路由，避免生成无意义的占位 html
      const staticPublic = paths.filter(
        (p) => !p.startsWith('/chat') && p !== '/me' && !p.includes(':') && !p.includes('*'),
      )
      return [...new Set([...staticPublic, ...dynamic])]
    },
  },
})
