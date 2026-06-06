<script setup lang="ts">
interface Props {
  /** 卡片数量 */
  count?: number
  /** 是否带图片占位（哲学家卡） */
  withMedia?: boolean
}
withDefaults(defineProps<Props>(), { count: 6, withMedia: true })
</script>

<template>
  <div class="grid gap-5 mobile:grid-cols-1 tablet:grid-cols-2 desktop:grid-cols-3">
    <div
      v-for="i in count"
      :key="i"
      class="surface-card p-5"
      aria-hidden="true"
    >
      <div v-if="withMedia" class="skeleton-shimmer mb-4 h-14 w-14 rounded-full" />
      <div class="skeleton-shimmer mb-3 h-5 w-1/2 rounded-sm" />
      <div class="skeleton-shimmer mb-2 h-4 w-3/4 rounded-sm" />
      <div class="skeleton-shimmer mb-4 h-4 w-2/3 rounded-sm" />
      <div class="flex gap-2">
        <div class="skeleton-shimmer h-6 w-16 rounded-full" />
        <div class="skeleton-shimmer h-6 w-20 rounded-full" />
      </div>
    </div>
  </div>
</template>
