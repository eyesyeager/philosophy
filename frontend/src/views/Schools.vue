<script setup lang="ts">
import { ref, computed, watch, onMounted, onServerPrefetch } from 'vue'
import { useRoute, RouterLink } from 'vue-router'
import PublicLayout from '@/components/PublicLayout.vue'
import AppAvatar from '@/components/AppAvatar.vue'
import TagChip from '@/components/TagChip.vue'
import SkeletonGrid from '@/components/SkeletonGrid.vue'
import AppButton from '@/components/AppButton.vue'
import { fetchSchools, fetchSchoolDetail, type SchoolItem, type SchoolDetail } from '@/api/school'
import { useAppConfig } from '@/composables/useAppConfig'
import { useSeoController, fromSeoMeta } from '@/composables/useSeo'
import { absoluteUrl } from '@/utils/site'

const route = useRoute()
const { siteName } = useAppConfig()
// setup 同步阶段捕获 head 实例，供 SSG 期异步 load() 安全注入（BUG-002）
const seo = useSeoController()

const isDetail = computed(() => !!route.params.slug)

const list = ref<SchoolItem[]>([])
const detail = ref<SchoolDetail | null>(null)
const loading = ref(true)
const notFound = ref(false)

async function loadList() {
  loading.value = true
  try {
    const res = await fetchSchools()
    list.value = ('list' in res ? res.list : []) as SchoolItem[]
    seo.set({
      title: `哲学流派 · ${siteName()}`,
      description: '从古希腊哲学、德国古典哲学到存在主义、儒家、道家、心学，了解哲学传统的脉络与代表人物。',
      siteName: siteName(),
      canonical: absoluteUrl('/schools'),
    })
  } catch (e) {
    console.error('[schools] load list failed', e)
    list.value = []
  } finally {
    loading.value = false
  }
}

async function loadDetail() {
  loading.value = true
  notFound.value = false
  try {
    detail.value = await fetchSchoolDetail(String(route.params.slug))
    seo.set(fromSeoMeta(detail.value.seo, detail.value.jsonLd, siteName(), `/schools/${route.params.slug}`))
  } catch (e) {
    console.error('[schools] load detail failed', e)
    notFound.value = true
  } finally {
    loading.value = false
  }
}

function load() {
  if (isDetail.value) loadDetail()
  else loadList()
}

onServerPrefetch(load)
onMounted(() => {
  if (isDetail.value ? !detail.value : !list.value.length) load()
})
watch(() => route.fullPath, load)
</script>

<template>
  <PublicLayout>
    <!-- 列表 -->
    <template v-if="!isDetail">
      <section class="py-8">
        <h1 class="font-display text-title-1 font-semibold text-text-primary">哲学流派</h1>
        <p class="mt-2 text-body text-text-secondary">沿着思想传统的脉络，理解每位哲学家的来处。</p>
      </section>
      <section class="pb-12">
        <SkeletonGrid v-if="loading" :count="6" :with-media="false" />
        <div v-else class="grid gap-5 mobile:grid-cols-1 tablet:grid-cols-2 desktop:grid-cols-3">
          <RouterLink
            v-for="s in list"
            :key="s.slug"
            :to="`/schools/${s.slug}`"
            class="surface-card surface-card-interactive flex flex-col p-5 animate-card-in"
          >
            <h3 class="font-display text-subtitle font-semibold text-text-primary">{{ s.nameZh }}</h3>
            <p v-if="s.nameEn" class="text-footnote text-text-tertiary">{{ s.nameEn }}</p>
            <p class="mt-3 line-clamp-3 text-body leading-relaxed text-text-secondary">{{ s.description }}</p>
            <div class="mt-auto flex gap-2 pt-4">
              <TagChip>{{ s.philosopherCount }} 位哲学家</TagChip>
              <TagChip>{{ s.topicCount }} 个议题</TagChip>
            </div>
          </RouterLink>
        </div>
      </section>
    </template>

    <!-- 详情 -->
    <template v-else>
      <div v-if="loading" class="py-12">
        <div class="skeleton-shimmer mb-4 h-9 w-1/2 rounded-md" />
        <div class="skeleton-shimmer h-32 w-full rounded-md" />
      </div>
      <div v-else-if="notFound || !detail" class="py-24 text-center">
        <h1 class="font-display text-title-1 font-semibold text-text-primary">流派暂不可访问</h1>
        <RouterLink to="/schools" class="mt-6 inline-block">
          <AppButton variant="secondary">返回流派列表</AppButton>
        </RouterLink>
      </div>
      <template v-else>
        <article class="py-10 animate-page-in">
          <nav class="mb-4 text-footnote text-text-tertiary">
            <RouterLink to="/schools" class="hover:text-text-primary">流派</RouterLink>
            <span> / {{ detail.nameZh }}</span>
          </nav>
          <h1 class="font-display text-title-1 font-semibold text-text-primary">{{ detail.nameZh }}</h1>
          <p v-if="detail.nameEn" class="mt-1 text-subtitle text-text-secondary">{{ detail.nameEn }}</p>
          <p class="mt-5 max-w-reading text-body leading-loose text-text-secondary">{{ detail.description }}</p>
        </article>

        <section v-if="detail.philosophers.length" class="py-6">
          <h2 class="mb-4 font-display text-title-2 font-semibold text-text-primary">代表哲学家</h2>
          <div class="grid gap-5 mobile:grid-cols-1 tablet:grid-cols-2 desktop:grid-cols-3">
            <RouterLink
              v-for="p in detail.philosophers"
              :key="p.slug"
              :to="`/philosophers/${p.slug}`"
              class="surface-card surface-card-interactive flex items-start gap-4 p-5"
            >
              <AppAvatar :src="p.avatarUrl" :name="p.nameZh" :size="56" />
              <div class="min-w-0">
                <h3 class="font-display text-subtitle font-semibold text-text-primary">{{ p.nameZh }}</h3>
                <p class="mt-1 line-clamp-2 font-quote text-callout text-text-secondary">{{ p.oneLiner }}</p>
              </div>
            </RouterLink>
          </div>
        </section>

        <section v-if="detail.topics.length" class="py-6">
          <h2 class="mb-4 font-display text-title-2 font-semibold text-text-primary">相关议题</h2>
          <div class="flex flex-wrap gap-3">
            <RouterLink
              v-for="t in detail.topics"
              :key="t.slug"
              :to="`/topics/${t.slug}`"
              class="surface-card surface-card-interactive px-5 py-3 text-callout text-text-primary"
            >
              {{ t.title }}
            </RouterLink>
          </div>
        </section>
      </template>
    </template>
  </PublicLayout>
</template>
