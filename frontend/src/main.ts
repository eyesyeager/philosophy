import { ViteSSG } from 'vite-ssg'
import { createPinia } from 'pinia'
import App from './App.vue'
import { routes } from './router'
import './styles/tailwind.css'
import { useConfigStore } from './stores/config'
import { useUserStore } from './stores/user'
import { HEADER_TOKEN } from './utils/auth'

// vite-ssg 入口：公开页构建期预渲染，/chat/* 与 /me 为 CSR（router meta.noindex）
export const createApp = ViteSSG(
  App,
  { routes },
  ({ app, router, isClient }) => {
    const pinia = createPinia()
    app.use(pinia)

    if (isClient) {
      // 客户端启动早期：处理 SSO 回跳 token（saveTokenFromUrl + replaceState 清理 URL，E003 / BUG-001）
      // 在路由解析前同步执行一次，保证首屏即不残留 URL token。
      const userStore = useUserStore(pinia)
      userStore.syncFromUrl()

      // 客户端启动：拉取前端配置（反硬编码，禁止前端写死业务参数）
      const configStore = useConfigStore(pinia)
      configStore.load().catch(() => {
        // 失败降级使用内置默认值（E021）
      })

      // 全局守卫：每次导航在路由解析前无条件处理 URL token（覆盖所有路由，含动态详情/对话/首页回跳）
      // 1) syncFromUrl 立即保存 token 并 history.replaceState 清掉浏览器地址栏 query（防泄露）；
      // 2) 若目标路由 query 仍含 authorization（vue-router 已解析的导航对象），
      //    用 next() 重写为去掉该参数的目标，保证 router 内部状态与地址栏一致、刷新/二次导航不回填。
      router.beforeEach((to, _from, next) => {
        userStore.syncFromUrl()
        if (to.query[HEADER_TOKEN] != null) {
          const { [HEADER_TOKEN]: _omit, ...rest } = to.query
          next({ path: to.path, query: rest, hash: to.hash, replace: true })
          return
        }
        if (to.meta?.requiresAuth && !userStore.isLogin()) {
          userStore.login()
          return
        }
        next()
      })

      router.afterEach((to) => {
        if (to.meta?.noindex) {
          let meta = document.querySelector('meta[name="robots"]')
          if (!meta) {
            meta = document.createElement('meta')
            meta.setAttribute('name', 'robots')
            document.head.appendChild(meta)
          }
          meta.setAttribute('content', 'noindex, nofollow')
        }
      })
    }
  },
)
