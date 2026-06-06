<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { Search } from 'lucide-vue-next'
import PublicLayout from '@/components/PublicLayout.vue'
import PhilosopherCardItem from '@/components/PhilosopherCardItem.vue'
import SkeletonGrid from '@/components/SkeletonGrid.vue'
import TagChip from '@/components/TagChip.vue'
import EmptyState from '@/components/EmptyState.vue'
import AppButton from '@/components/AppButton.vue'
import { fetchPhilosophers, type PhilosopherQuery } from '@/api/philosopher'
import { fetchSchools, type SchoolItem } from '@/api/school'
import { useAppConfig } from '@/composables/useAppConfig'
import { useSeo } from '@/composables/useSeo'
import { absoluteUrl } from '@/utils/site'
import type { PhilosopherCard } from '@/api/types'

const { siteName } = useAppConfig()

const list = ref<PhilosopherCard[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 12
const loading = ref(true)

const schools = ref<SchoolItem[]>([])
const eras = ref<string[]>([])
const regions = ref<string[]>([])

const keyword = ref('')
const activeSchool = ref('')
const activeEra = ref('')
const activeRegion = ref('')
const sort = ref<'recommended' | 'era'>('recommended')

const totalPages = computed(() => Math.max(1, Math.ceil(total.value / pageSize)))

useSeo({
  title: `哲学家库 · ${siteName()}`,
  description: '浏览从古希腊到现代的哲学家，按流派、时代、地区筛选，选择一位开始跨时空对话。',
  siteName: siteName(),
  canonical: absoluteUrl('/philosophers'),
})

async function loadSchools() {
  try {
    const res = await fetchSchools()
    schools.value = ('list' in res ? res.list : []) as SchoolItem[]
  } catch (e) {
    console.error('[philosophers] load schools failed', e)
  }
}

async function load() {
  loading.value = true
  try {
    const params: PhilosopherQuery = {
      page: page.value,
      pageSize,
      sort: sort.value,
    }
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    if (activeSchool.value) params.schoolSlug = activeSchool.value
    if (activeEra.value) params.era = activeEra.value
    if (activeRegion.value) params.region = activeRegion.value
    const res = await fetchPhilosophers(params)
    list.value = res.list
    total.value = res.total
  } catch (e) {
    console.error('[philosophers] load failed', e)
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

/** 首次加载全量数据以聚合完整的筛选选项（时代/地区），避免仅基于第一页数据导致选项不完整 */
async function loadFilterOptions() {
  try {
    const res = await fetchPhilosophers({ pageSize: 200, sort: 'recommended' })
    eras.value = [...new Set(res.list.map((p) => p.era).filter(Boolean))]
    regions.value = [...new Set(res.list.map((p) => p.countryRegion).filter(Boolean))]
  } catch (e) {
    console.error('[philosophers] load filter options failed', e)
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

function toggleSchool(slug: string) {
  activeSchool.value = activeSchool.value === slug ? '' : slug
  page.value = 1
  load()
}
function toggleEra(era: string) {
  activeEra.value = activeEra.value === era ? '' : era
  page.value = 1
  load()
}
function toggleRegion(region: string) {
  activeRegion.value = activeRegion.value === region ? '' : region
  page.value = 1
  load()
}
function resetFilters() {
  keyword.value = ''
  activeSchool.value = ''
  activeEra.value = ''
  activeRegion.value = ''
  page.value = 1
  load()
}

watch(sort, () => {
  page.value = 1
  load()
})
watch(page, load)

onMounted(() => {
  loadSchools()
  load()
  loadFilterOptions()
})
</script>

<template>
  <PublicLayout>
    <section class="py-8">
      <h1 class="font-display text-title-1 font-semibold text-text-primary">选择一位对话者</h1>
      <p class="mt-2 text-body text-text-secondary">跨越古希腊到现代，与思想史上的灵魂对话。</p>

      <!-- 搜索 + 排序 -->
      <div class="mt-6 flex flex-wrap items-center gap-3">
        <div class="relative flex-1 mobile:w-full">
          <Search :size="18" class="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-text-tertiary" />
          <input
            v-model="keyword"
            type="search"
            placeholder="搜索姓名、流派…"
            class="h-11 w-full rounded-md border border-border bg-background-elevated/88 pl-11 pr-4 text-body text-text-primary outline-none transition-[border-color,box-shadow] duration-fast placeholder:text-text-tertiary focus:border-brand-muted focus:ring-2 focus:ring-brand-muted/15"
            @input="onSearch"
          />
        </div>
        <div class="flex items-center gap-2">
          <label for="sort" class="text-footnote text-text-tertiary">排序</label>
          <select
            id="sort"
            v-model="sort"
            class="h-11 rounded-md border border-border bg-background-elevated/88 px-3 text-callout text-text-primary outline-none focus:border-brand-muted"
          >
            <option value="recommended">推荐</option>
            <option value="era">按时代</option>
          </select>
        </div>
      </div>

      <!-- 筛选 chips -->
      <div class="mt-5 space-y-3">
        <div v-if="schools.length" class="flex flex-wrap items-center gap-2">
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
        <div v-if="eras.length" class="flex flex-wrap items-center gap-2">
          <span class="text-footnote text-text-tertiary">时代</span>
          <TagChip
            v-for="e in eras"
            :key="e"
            clickable
            :active="activeEra === e"
            @click="toggleEra(e)"
          >
            {{ e }}
          </TagChip>
        </div>
        <div v-if="regions.length" class="flex flex-wrap items-center gap-2">
          <span class="text-footnote text-text-tertiary">地区</span>
          <TagChip
            v-for="r in regions"
            :key="r"
            clickable
            :active="activeRegion === r"
            @click="toggleRegion(r)"
          >
            {{ r }}
          </TagChip>
        </div>
      </div>
    </section>

    <!-- 列表 -->
    <section class="pb-12">
      <SkeletonGrid v-if="loading" :count="9" />
      <EmptyState
        v-else-if="!list.length"
        title="没有匹配的哲学家"
        description="换个关键词或清除筛选试试。"
        action-text="清除筛选"
        @action="resetFilters"
      />
      <template v-else>
        <div class="grid gap-5 mobile:grid-cols-1 tablet:grid-cols-2 desktop:grid-cols-3">
          <PhilosopherCardItem v-for="p in list" :key="p.slug" :philosopher="p" />
        </div>

        <!-- 分页 -->
        <div v-if="totalPages > 1" class="mt-10 flex items-center justify-center gap-3">
          <AppButton variant="secondary" size="sm" :disabled="page <= 1" @click="page--">上一页</AppButton>
          <span class="text-callout text-text-secondary">{{ page }} / {{ totalPages }}</span>
          <AppButton variant="secondary" size="sm" :disabled="page >= totalPages" @click="page++">下一页</AppButton>
        </div>
      </template>
    </section>
  </PublicLayout>
</template>
