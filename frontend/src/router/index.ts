import type { RouteRecordRaw } from 'vue-router'

/**
 * 路由表（占位）。
 * 公开页：vite-ssg 构建期预渲染（KD-08）。
 * 受限页 /chat/:sessionId、/me：CSR + noindex（meta.noindex=true）。
 */
export const routes: RouteRecordRaw[] = [
  { path: '/', name: 'home', component: () => import('@/views/Home.vue'), meta: { title: '耶瞳哲域' } },
  { path: '/philosophers', name: 'philosophers', component: () => import('@/views/Philosophers.vue'), meta: { title: '哲学家库' } },
  { path: '/philosophers/:slug', name: 'philosopher-detail', component: () => import('@/views/PhilosopherDetail.vue') },
  { path: '/topics', name: 'topics', component: () => import('@/views/Topics.vue'), meta: { title: '议题广场' } },
  { path: '/topics/:slug', name: 'topic-detail', component: () => import('@/views/TopicDetail.vue') },
  { path: '/schools', name: 'schools', component: () => import('@/views/Schools.vue'), meta: { title: '哲学流派' } },
  { path: '/schools/:slug', name: 'school-detail', component: () => import('@/views/Schools.vue') },
  // 受限页：CSR + noindex
  { path: '/chat/:sessionId', name: 'chat', component: () => import('@/views/Chat.vue'), meta: { requiresAuth: true, noindex: true } },
  { path: '/me', name: 'me', component: () => import('@/views/Me.vue'), meta: { requiresAuth: true, noindex: true } },
  { path: '/:pathMatch(.*)*', name: 'not-found', component: () => import('@/views/NotFound.vue'), meta: { noindex: true } },
]
