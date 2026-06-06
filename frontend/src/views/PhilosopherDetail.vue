<script setup lang="ts">
import { ref, onMounted, onServerPrefetch } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import { ArrowRight, Quote as QuoteIcon } from 'lucide-vue-next'
import PublicLayout from '@/components/PublicLayout.vue'
import TagChip from '@/components/TagChip.vue'
import AppButton from '@/components/AppButton.vue'
import { fetchPhilosopherDetail } from '@/api/philosopher'
import { createSession } from '@/api/session'
import { useAppConfig } from '@/composables/useAppConfig'
import { useSeoController, fromSeoMeta } from '@/composables/useSeo'
import { useAuth } from '@/composables/useAuth'
import { useToast } from '@/composables/useToast'
import { savePendingIntent, takePendingIntent } from '@/utils/pendingIntent'
import type { PhilosopherDetail } from '@/api/types'

const route = useRoute()
const router = useRouter()
const { siteName, guestChatBlocked } = useAppConfig()
const { isLogin, ensureLogin } = useAuth()
const toast = useToast()
// 在 setup 同步阶段捕获 head 实例，供 SSG 期异步 load() 安全注入（BUG-002）
const seo = useSeoController()

const detail = ref<PhilosopherDetail | null>(null)
const loading = ref(true)
const notFound = ref(false)
const creating = ref(false)
const creatingTopicId = ref<number | null>(null)

const slug = String(route.params.slug || '')

async function load() {
  loading.value = true
  notFound.value = false
  try {
    detail.value = await fetchPhilosopherDetail(slug)
    seo.set(
      fromSeoMeta(
        detail.value.seo,
        detail.value.jsonLd,
        siteName(),
        `/philosophers/${slug}`,
        detail.value.nameZh,
      ),
    )
  } catch (e) {
    console.error('[philosopher-detail] load failed', e)
    notFound.value = true
  } finally {
    loading.value = false
  }
}

async function startChat() {
  if (!detail.value) return
  if (!isLogin()) {
    ensureLogin() // 跳 SSO（E001）
    return
  }
  creating.value = true
  try {
    const resp = await createSession({ philosopherId: detail.value.id, mode: 'single' })
    router.push(`/chat/${resp.sessionId}`)
  } catch (e) {
    console.error('[philosopher-detail] create session failed', e)
    toast.error((e as Error).message || '创建会话失败，请重试')
  } finally {
    creating.value = false
  }
}

/** 实际创建带议题上下文的会话并进入对话页 */
async function startChatWithTopic(topicId: number) {
  if (!detail.value) return
  creatingTopicId.value = topicId
  try {
    const resp = await createSession({
      philosopherId: detail.value.id,
      topicId,
      mode: 'single',
    })
    router.push(`/chat/${resp.sessionId}`)
  } catch (e) {
    console.error('[philosopher-detail] create topic session failed', e)
    toast.error((e as Error).message || '创建会话失败，请重试')
  } finally {
    creatingTopicId.value = null
  }
}

/** 选择推荐议题开始讨论（带议题上下文创建会话）。
 *  兼容后端推荐议题数据中可能缺少 id 的情况，通过 fetchTopicDetail 回退获取。 */
async function discussTopic(topic: { id?: number; slug: string; title: string }) {
  if (!detail.value) return
  let topicId = topic.id
  if (!topicId) {
    try {
      const { fetchTopicDetail } = await import('@/api/topic')
      const td = await fetchTopicDetail(topic.slug)
      topicId = td.id
    } catch (e) {
      console.error('[philosopher-detail] fetch topic id by slug failed', e)
      toast.error('获取议题信息失败，请重试')
      return
    }
  }
  if (!isLogin()) {
    savePendingIntent({
      action: 'create-session',
      topicId,
      philosopherId: detail.value.id,
      philosopherSlug: detail.value.slug,
    })
    ensureLogin()
    return
  }
  await startChatWithTopic(topicId)
}

/** 回跳后恢复"登录后讨论"意图：登录态 + 当前哲学家匹配则自动续做创建会话 */
async function resumePendingIntent() {
  if (!isLogin() || !detail.value) return
  const intent = takePendingIntent()
  if (!intent || intent.action !== 'create-session') return
  // 仅恢复属于当前哲学家的意图
  if (intent.philosopherId !== detail.value.id) return
  await startChatWithTopic(intent.topicId)
}

onServerPrefetch(load)
onMounted(async () => {
  if (!detail.value) await load()
  await resumePendingIntent()
})
</script>

<template>
  <PublicLayout>
    <!-- 加载骨架 -->
    <div v-if="loading" class="py-12">
      <div class="grid gap-8 desktop:grid-cols-[300px_1fr]">
        <div class="skeleton-shimmer aspect-[4/5] w-full max-w-[300px] rounded-card" />
        <div class="space-y-4">
          <div class="skeleton-shimmer h-9 w-1/2 rounded-md" />
          <div class="skeleton-shimmer h-5 w-1/3 rounded-sm" />
          <div class="skeleton-shimmer h-20 w-full rounded-md" />
        </div>
      </div>
    </div>

    <!-- 404 -->
    <div v-else-if="notFound || !detail" class="py-24 text-center">
      <h1 class="font-display text-title-1 font-semibold text-text-primary">该哲学家暂不可访问</h1>
      <p class="mt-3 text-body text-text-secondary">内容可能已下架或不存在。</p>
      <RouterLink to="/philosophers" class="mt-6 inline-block">
        <AppButton variant="secondary">返回哲学家库</AppButton>
      </RouterLink>
    </div>

    <template v-else>
      <!-- Hero -->
      <section class="grid gap-8 py-10 desktop:grid-cols-[300px_1fr]">
        <div class="surface-card overflow-hidden p-0 desktop:sticky desktop:top-24 desktop:self-start">
          <img
            :src="detail.avatarUrl"
            :alt="detail.avatarAlt || `${detail.nameZh}肖像`"
            class="aspect-[4/5] w-full object-cover"
          />
        </div>

        <div class="animate-page-in">
          <h1 class="font-display text-title-1 font-semibold tracking-tight text-text-primary">
            {{ detail.nameZh }}
          </h1>
          <p class="mt-1 text-subtitle text-text-secondary">
            {{ detail.nameEn }}<span v-if="detail.originalName"> · {{ detail.originalName }}</span>
          </p>
          <p class="mt-2 text-footnote text-text-tertiary">
            {{ detail.birthDeath }} · {{ detail.countryRegion }} · {{ detail.era }}
          </p>

          <div class="mt-4 flex flex-wrap gap-2">
            <TagChip v-for="s in detail.schools" :key="s.slug">{{ s.nameZh }}</TagChip>
          </div>

          <p class="mt-6 font-quote text-subtitle leading-relaxed text-text-primary">
            {{ detail.oneLiner }}
          </p>

          <div class="mt-8 flex flex-wrap items-center gap-3 mobile:flex-col mobile:items-stretch">
            <AppButton size="lg" :loading="creating" @click="startChat">
              {{ isLogin() ? `与 ${detail.nameZh} 对话` : guestChatBlocked() }}
              <ArrowRight v-if="isLogin()" :size="18" />
            </AppButton>
            <p v-if="!isLogin()" class="text-footnote text-text-tertiary">登录后即可开始对话，不消耗任何次数。</p>
          </div>
        </div>
      </section>

      <!-- 语录 -->
      <section v-if="detail.quotes.length" class="py-6">
        <h2 class="mb-4 font-display text-title-2 font-semibold text-text-primary">经典语录</h2>
        <div class="grid gap-4 tablet:grid-cols-2 desktop:grid-cols-2">
          <blockquote
            v-for="(q, i) in detail.quotes"
            :key="i"
            class="surface-card relative border-l-2 border-accent/60 p-5"
          >
            <QuoteIcon :size="18" class="mb-2 text-accent" />
            <p class="font-quote text-headline leading-relaxed text-text-primary">{{ q.content }}</p>
            <cite v-if="q.source" class="mt-2 block text-footnote not-italic text-text-tertiary">— {{ q.source }}</cite>
          </blockquote>
        </div>
      </section>

      <!-- 简介 + 著作 + 思想标签 -->
      <section class="grid gap-8 py-6 desktop:grid-cols-[1fr_300px]">
        <div>
          <h2 class="mb-4 font-display text-title-2 font-semibold text-text-primary">生平与思想</h2>
          <p class="max-w-reading whitespace-pre-line text-body leading-loose text-text-secondary">
            {{ detail.bio }}
          </p>
        </div>
        <aside class="space-y-6">
          <div v-if="detail.works.length">
            <h3 class="mb-3 text-subtitle font-semibold text-text-primary">代表著作</h3>
            <ul class="space-y-1.5 text-callout text-text-secondary">
              <li v-for="w in detail.works" :key="w" class="font-quote">{{ w }}</li>
            </ul>
          </div>
          <div v-if="detail.thoughtTags.length">
            <h3 class="mb-3 text-subtitle font-semibold text-text-primary">核心思想</h3>
            <div class="flex flex-wrap gap-2">
              <TagChip v-for="t in detail.thoughtTags" :key="t" accent>{{ t }}</TagChip>
            </div>
          </div>
        </aside>
      </section>

      <!-- 推荐议题 -->
      <section v-if="detail.recommendedTopics.length" class="py-6">
        <h2 class="mb-4 font-display text-title-2 font-semibold text-text-primary">推荐议题</h2>
        <div class="flex flex-wrap gap-3">
          <button
            v-for="t in detail.recommendedTopics"
            :key="t.slug"
            :disabled="creatingTopicId != null"
            class="surface-card surface-card-interactive px-5 py-3 text-callout text-text-primary disabled:opacity-60"
            @click="discussTopic(t)"
          >
            <span v-if="creatingTopicId === t.id" class="inline-block mr-2 h-3 w-3 animate-spin rounded-full border-2 border-current border-r-transparent" />
            {{ t.title }}
          </button>
        </div>
      </section>
    </template>
  </PublicLayout>
</template>
