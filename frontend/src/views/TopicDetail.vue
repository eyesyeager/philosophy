<script setup lang="ts">
import { ref, onMounted, onServerPrefetch } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import PublicLayout from '@/components/PublicLayout.vue'
import TagChip from '@/components/TagChip.vue'
import AppAvatar from '@/components/AppAvatar.vue'
import AppButton from '@/components/AppButton.vue'
import { fetchTopicDetail } from '@/api/topic'
import { createSession } from '@/api/session'
import { useAppConfig } from '@/composables/useAppConfig'
import { useSeoController, fromSeoMeta } from '@/composables/useSeo'
import { useAuth } from '@/composables/useAuth'
import { useToast } from '@/composables/useToast'
import { savePendingIntent, takePendingIntent } from '@/utils/pendingIntent'
import type { TopicDetail } from '@/api/types'

const route = useRoute()
const router = useRouter()
const { siteName } = useAppConfig()
const { isLogin, ensureLogin } = useAuth()
const toast = useToast()
// 在 setup 同步阶段捕获 head 实例，供 SSG 期异步 load() 安全注入（BUG-002）
const seo = useSeoController()

const detail = ref<TopicDetail | null>(null)
const loading = ref(true)
const notFound = ref(false)
const creatingId = ref<number | null>(null)

const slug = String(route.params.slug || '')

async function load() {
  loading.value = true
  notFound.value = false
  try {
    detail.value = await fetchTopicDetail(slug)
    seo.set(
      fromSeoMeta(
        detail.value.seo,
        detail.value.jsonLd,
        siteName(),
        `/topics/${slug}`,
        detail.value.title,
      ),
    )
  } catch (e) {
    console.error('[topic-detail] load failed', e)
    notFound.value = true
  } finally {
    loading.value = false
  }
}

/** 实际创建带议题上下文的会话并进入对话页 */
async function createTopicSession(philId: number, topicId: number) {
  creatingId.value = philId
  try {
    const resp = await createSession({
      philosopherId: philId,
      topicId,
      mode: 'single',
    })
    router.push(`/chat/${resp.sessionId}`)
  } catch (e) {
    console.error('[topic-detail] create session failed', e)
    toast.error((e as Error).message || '创建会话失败，请重试')
  } finally {
    creatingId.value = null
  }
}

/** 选择推荐哲学家继续讨论（带议题上下文创建会话） */
async function discussWith(philId: number) {
  if (!detail.value) return
  if (!isLogin()) {
    // 跳 SSO 前持久化“已选哲学家 + 议题”意图，回跳后自动恢复续做（BUG-004）
    const phil = detail.value.recommendedPhilosophers.find((p) => p.id === philId)
    savePendingIntent({
      action: 'create-session',
      topicId: detail.value.id,
      philosopherId: philId,
      philosopherSlug: phil?.slug ?? '',
    })
    ensureLogin()
    return
  }
  await createTopicSession(philId, detail.value.id)
}

/** 回跳后恢复“登录后讨论”意图：登录态 + 当前议题匹配则自动续做创建会话 */
async function resumePendingIntent() {
  if (!isLogin() || !detail.value) return
  const intent = takePendingIntent()
  if (!intent || intent.action !== 'create-session') return
  // 仅恢复属于当前议题的意图，避免跨议题误触发
  if (intent.topicId !== detail.value.id) return
  await createTopicSession(intent.philosopherId, intent.topicId)
}

onServerPrefetch(load)
onMounted(async () => {
  if (!detail.value) await load()
  await resumePendingIntent()
})
</script>

<template>
  <PublicLayout>
    <div v-if="loading" class="py-12">
      <div class="skeleton-shimmer mb-4 h-9 w-2/3 rounded-md" />
      <div class="skeleton-shimmer mb-3 h-5 w-1/2 rounded-sm" />
      <div class="skeleton-shimmer h-64 w-full rounded-md" />
    </div>

    <div v-else-if="notFound || !detail" class="py-24 text-center">
      <h1 class="font-display text-title-1 font-semibold text-text-primary">议题暂不可访问</h1>
      <p class="mt-3 text-body text-text-secondary">内容可能已下架或不存在。</p>
      <RouterLink to="/topics" class="mt-6 inline-block">
        <AppButton variant="secondary">返回议题广场</AppButton>
      </RouterLink>
    </div>

    <template v-else>
      <article class="mx-auto max-w-reading py-10 animate-page-in">
        <!-- 面包屑 + 流派 -->
        <nav class="mb-4 flex flex-wrap items-center gap-2 text-footnote text-text-tertiary" aria-label="面包屑">
          <RouterLink to="/topics" class="hover:text-text-primary">议题</RouterLink>
          <span>/</span>
          <TagChip v-for="s in detail.schools" :key="s.slug">{{ s.nameZh }}</TagChip>
        </nav>

        <h1 class="text-balance font-display text-title-1 font-semibold leading-tight text-text-primary">
          {{ detail.title }}
        </h1>
        <p class="mt-4 font-quote text-subtitle leading-relaxed text-text-secondary">{{ detail.intro }}</p>

        <div v-if="detail.seoKeywords.length" class="mt-4 flex flex-wrap gap-2">
          <TagChip v-for="k in detail.seoKeywords" :key="k">{{ k }}</TagChip>
        </div>

        <!-- 正文 -->
        <div class="mt-8 space-y-5 text-body leading-loose text-text-primary">
          <p v-for="(para, i) in detail.body.split('\n').filter((p) => p.trim())" :key="i">
            {{ para }}
          </p>
        </div>
      </article>

      <!-- 推荐哲学家选择卡 -->
      <section class="mx-auto max-w-content py-8">
        <h2 class="mb-2 text-center font-display text-title-2 font-semibold text-text-primary">
          选择一位哲学家继续讨论
        </h2>
        <p class="mb-8 text-center text-body text-text-secondary">他们将围绕这个议题与你展开对话。</p>

        <div class="grid gap-5 mobile:grid-cols-1 tablet:grid-cols-3 desktop:grid-cols-3">
          <div
            v-for="p in detail.recommendedPhilosophers"
            :key="p.slug"
            class="surface-card surface-card-interactive flex flex-col items-center p-6 text-center"
          >
            <AppAvatar :src="p.avatarUrl" :name="p.nameZh" :size="80" />
            <h3 class="mt-4 font-display text-subtitle font-semibold text-text-primary">{{ p.nameZh }}</h3>
            <p class="mt-1 line-clamp-2 font-quote text-callout text-text-secondary">{{ p.oneLiner }}</p>
            <AppButton
              class="mt-5"
              block
              :loading="creatingId === p.id"
              @click="discussWith(p.id)"
            >
              {{ isLogin() ? `找 ${p.nameZh} 讨论` : '登录后讨论' }}
              <ArrowRight v-if="isLogin()" :size="16" />
            </AppButton>
            <RouterLink :to="`/philosophers/${p.slug}`" class="mt-3 text-footnote text-brand-muted hover:underline">
              了解 {{ p.nameZh }}
            </RouterLink>
          </div>
        </div>
      </section>

      <!-- 相关议题 -->
      <section v-if="detail.relatedTopics.length" class="mx-auto max-w-content py-6">
        <h2 class="mb-4 font-display text-title-2 font-semibold text-text-primary">相关议题</h2>
        <div class="flex flex-wrap gap-3">
          <RouterLink
            v-for="t in detail.relatedTopics"
            :key="t.slug"
            :to="`/topics/${t.slug}`"
            class="surface-card surface-card-interactive px-5 py-3 text-callout text-text-primary"
          >
            {{ t.title }}
          </RouterLink>
        </div>
      </section>
    </template>
  </PublicLayout>
</template>
