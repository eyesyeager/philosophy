<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { ArrowRight } from 'lucide-vue-next'
import PublicLayout from '@/components/PublicLayout.vue'
import PhilosopherCardItem from '@/components/PhilosopherCardItem.vue'
import TopicCardItem from '@/components/TopicCardItem.vue'
import SkeletonGrid from '@/components/SkeletonGrid.vue'
import AppButton from '@/components/AppButton.vue'
import { fetchPhilosophers } from '@/api/philosopher'
import { fetchTopics } from '@/api/topic'
import { useAppConfig } from '@/composables/useAppConfig'
import { useSeo } from '@/composables/useSeo'
import { absoluteUrl } from '@/utils/site'
import { useUserStore } from '@/stores/user'
import type { PhilosopherCard, TopicCard } from '@/api/types'

const { siteName } = useAppConfig()
const router = useRouter()
const userStore = useUserStore()

const philosophers = ref<PhilosopherCard[]>([])
const topics = ref<TopicCard[]>([])
const loadingPhil = ref(true)
const loadingTopic = ref(true)

useSeo({
  title: `${siteName()} · 与思想史中的灵魂对话`,
  description: '与跨越古希腊到现代的哲学家跨时空对话，探讨自由、死亡、意义等哲学议题。',
  siteName: siteName(),
  canonical: absoluteUrl('/'),
})

async function load() {
  try {
    const phi = await fetchPhilosophers({ sort: 'recommended', pageSize: 6 })
    philosophers.value = phi.list
  } catch (e) {
    console.error('[home] load philosophers failed', e)
  } finally {
    loadingPhil.value = false
  }
  try {
    const top = await fetchTopics({ pageSize: 6 })
    topics.value = top.list
  } catch (e) {
    console.error('[home] load topics failed', e)
  } finally {
    loadingTopic.value = false
  }
}

function startCta() {
  if (userStore.isLogin()) router.push('/philosophers')
  else userStore.login()
}

onMounted(load)
</script>

<template>
  <PublicLayout>
    <!-- Hero -->
    <section class="flex flex-col items-center py-12 desktop:py-16">
      <div class="animate-page-in text-center">
        <h1 class="text-balance font-display text-display font-semibold leading-tight tracking-tight text-text-primary mobile:text-title-1">
          未经审视的人生不值得过
        </h1>
        <p class="mx-auto mt-5 max-w-xl text-body leading-relaxed text-text-secondary">
          困惑于自由、死亡、意义与爱？让苏格拉底追问你，让康德为你划界，让尼采重估你的价值。每一次对话，都是一次被审视的思考。
        </p>
        <div class="mt-8 flex flex-wrap items-center justify-center gap-3 mobile:flex-col">
          <AppButton size="lg" :block="false" class="mobile:w-full" @click="startCta">
            开始对话
            <ArrowRight :size="18" />
          </AppButton>
          <RouterLink to="/topics" class="mobile:w-full">
            <AppButton variant="secondary" size="lg" block class="mobile:w-full">浏览议题</AppButton>
          </RouterLink>
        </div>
      </div>
    </section>

    <!-- 推荐哲学家 -->
    <section class="py-10">
      <div class="mb-6 flex items-end justify-between">
        <h2 class="font-display text-title-2 font-semibold text-text-primary">精选哲学家</h2>
        <RouterLink to="/philosophers" class="inline-flex items-center gap-1 text-callout text-brand-muted hover:text-text-primary">
          全部 <ArrowRight :size="15" />
        </RouterLink>
      </div>
      <SkeletonGrid v-if="loadingPhil" :count="6" />
      <div v-else class="grid gap-5 mobile:grid-cols-1 tablet:grid-cols-2 desktop:grid-cols-3">
        <PhilosopherCardItem v-for="p in philosophers" :key="p.slug" :philosopher="p" />
      </div>
    </section>

    <!-- 热门议题 -->
    <section class="py-10">
      <div class="mb-6 flex items-end justify-between">
        <h2 class="font-display text-title-2 font-semibold text-text-primary">热门议题</h2>
        <RouterLink to="/topics" class="inline-flex items-center gap-1 text-callout text-brand-muted hover:text-text-primary">
          全部 <ArrowRight :size="15" />
        </RouterLink>
      </div>
      <SkeletonGrid v-if="loadingTopic" :count="6" :with-media="false" />
      <div v-else class="grid gap-5 mobile:grid-cols-1 tablet:grid-cols-2 desktop:grid-cols-3">
        <TopicCardItem v-for="t in topics" :key="t.slug" :topic="t" />
      </div>
    </section>
  </PublicLayout>
</template>
