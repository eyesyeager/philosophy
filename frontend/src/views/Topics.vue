<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { Search } from 'lucide-vue-next'
import PublicLayout from '@/components/PublicLayout.vue'
import TopicCardItem from '@/components/TopicCardItem.vue'
import SkeletonGrid from '@/components/SkeletonGrid.vue'
import TagChip from '@/components/TagChip.vue'
import EmptyState from '@/components/EmptyState.vue'
import AppButton from '@/components/AppButton.vue'
import { fetchTopics, type TopicQuery } from '@/api/topic'
import { fetchSchools, type SchoolItem } from '@/api/school'
import { useAppConfig } from '@/composables/useAppConfig'
import { useSeo } from '@/composables/useSeo'
import { absoluteUrl } from '@/utils/site'
import type { TopicCard } from '@/api/types'

const { siteName } = useAppConfig()

const list = ref<TopicCard[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 12
const loading = ref(true)
const schools = ref<SchoolItem[]>([])
const keyword = ref('')
const activeSchool = ref('')

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))

useSeo({
  title: `议题广场 · ${siteName()}`,
  description: '探讨自由意志、美好生活、死亡意义、技术异化等哲学议题，选择一位哲学家深入讨论。',
  siteName: siteName(),
  canonical: absoluteUrl('/topics'),
})

async function loadSchools() {
  try {
    const res = await fetchSchools()
    schools.value = ('list' in res ? res.list : []) as SchoolItem[]
  } catch (e) {
    console.error('[topics] load schools failed', e)
  }
}

async function load() {
  loading.value = true
  try {
    const params: TopicQuery = { page: page.value, pageSize }
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    if (activeSchool.value) params.schoolSlug = activeSchool.value
    const res = await fetchTopics(params)
    list.value = res.list
    total.value = res.total
  } catch (e) {
    console.error('[topics] load failed', e)
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

let timer: ReturnType<typeof setTimeout> | null = null
function onSearch() {
  if (timer) clearTimeout(timer)
  timer = setTimeout(() => {
    page.value = 1
    load()
  }, 400)
}
function toggleSchool(s: string) {
  activeSchool.value = activeSchool.value === s ? '' : s
  page.value = 1
  load()
}
function reset() {
  keyword.value = ''
  activeSchool.value = ''
  page.value = 1
  load()
}

watch(page, load)
onMounted(() => {
  loadSchools()
  load()
})
</script>

<template>
  <PublicLayout>
    <section class="py-8">
      <h1 class="font-display text-title-1 font-semibold text-text-primary">议题广场</h1>
      <p class="mt-2 text-body text-text-secondary">从一个困惑出发，让三位哲学家陪你深入。</p>

      <div class="mt-6 flex flex-wrap items-center gap-3">
        <div class="relative flex-1 mobile:w-full">
          <Search :size="18" class="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-text-tertiary" />
          <input
            v-model="keyword"
            type="search"
            placeholder="搜索议题…"
            class="h-11 w-full rounded-md border border-border bg-background-elevated/88 pl-11 pr-4 text-body text-text-primary outline-none transition-[border-color,box-shadow] duration-fast placeholder:text-text-tertiary focus:border-brand-muted focus:ring-2 focus:ring-brand-muted/15"
            @input="onSearch"
          />
        </div>
      </div>

      <div v-if="schools.length" class="mt-5 flex flex-wrap items-center gap-2">
        <span class="text-footnote text-text-tertiary">流派</span>
        <TagChip
          v-for="s in schools"
          :key="s.slug"
          clickable
          :active="activeSchool === s.slug"
          @click="toggleSchool(s.slug)"
        >
          {{ s.nameZh }}
        </TagChip>
      </div>
    </section>

    <section class="pb-12">
      <SkeletonGrid v-if="loading" :count="9" :with-media="false" />
      <EmptyState
        v-else-if="!list.length"
        title="没有匹配的议题"
        description="换个关键词试试。"
        action-text="清除筛选"
        @action="reset"
      />
      <template v-else>
        <div class="grid gap-5 mobile:grid-cols-1 tablet:grid-cols-2 desktop:grid-cols-3">
          <TopicCardItem v-for="t in list" :key="t.slug" :topic="t" />
        </div>
        <div v-if="totalPages > 1" class="mt-10 flex items-center justify-center gap-3">
          <AppButton variant="secondary" size="sm" :disabled="page <= 1" @click="page--">上一页</AppButton>
          <span class="text-callout text-text-secondary">{{ page }} / {{ totalPages }}</span>
          <AppButton variant="secondary" size="sm" :disabled="page >= totalPages" @click="page++">下一页</AppButton>
        </div>
      </template>
    </section>
  </PublicLayout>
</template>
