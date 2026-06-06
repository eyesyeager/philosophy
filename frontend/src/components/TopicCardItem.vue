<script setup lang="ts">
import { RouterLink } from 'vue-router'
import TagChip from './TagChip.vue'
import type { TopicCard } from '@/api/types'

defineProps<{ topic: TopicCard }>()
</script>

<template>
  <RouterLink
    :to="`/topics/${topic.slug}`"
    class="surface-card surface-card-interactive group flex h-full animate-card-in flex-col p-5"
  >
    <h3 class="font-display text-subtitle font-semibold leading-snug text-text-primary">
      {{ topic.title }}
    </h3>
    <p class="mt-3 line-clamp-2 text-body leading-relaxed text-text-secondary">
      {{ topic.intro }}
    </p>

    <div class="mt-auto flex flex-wrap items-center gap-2 pt-4">
      <TagChip v-for="s in topic.schools.slice(0, 2)" :key="s.slug">{{ s.nameZh }}</TagChip>
      <span
        v-if="topic.recommendedPhilosophers.length"
        class="ml-auto text-footnote text-text-tertiary"
      >
        {{ topic.recommendedPhilosophers.map((p) => p.nameZh).join(' · ') }}
      </span>
    </div>
  </RouterLink>
</template>
