<script setup lang="ts">
import { RouterLink } from 'vue-router'
import AppAvatar from './AppAvatar.vue'
import TagChip from './TagChip.vue'
import type { PhilosopherCard } from '@/api/types'

defineProps<{ philosopher: PhilosopherCard }>()
</script>

<template>
  <RouterLink
    :to="`/philosophers/${philosopher.slug}`"
    class="surface-card surface-card-interactive group block animate-card-in p-5"
  >
    <div class="flex items-start gap-4">
      <AppAvatar
        :src="philosopher.avatarUrl"
        :alt="philosopher.avatarAlt"
        :name="philosopher.nameZh"
        :size="56"
      />
      <div class="min-w-0 flex-1">
        <h3 class="truncate font-display text-subtitle font-semibold text-text-primary">
          {{ philosopher.nameZh }}
        </h3>
        <p class="truncate text-footnote text-text-tertiary">
          {{ philosopher.nameEn }} · {{ philosopher.era }}
        </p>
      </div>
    </div>

    <p class="mt-4 line-clamp-2 font-quote text-body leading-relaxed text-text-secondary">
      {{ philosopher.oneLiner }}
    </p>

    <div class="mt-4 flex flex-wrap gap-2">
      <TagChip v-for="s in philosopher.schools.slice(0, 2)" :key="s.slug">{{ s.nameZh }}</TagChip>
      <TagChip v-for="t in philosopher.thoughtTags.slice(0, 2)" :key="t" accent>{{ t }}</TagChip>
    </div>
  </RouterLink>
</template>
