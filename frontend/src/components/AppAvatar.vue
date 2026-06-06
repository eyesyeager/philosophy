<script setup lang="ts">
import { ref, computed } from 'vue'

interface Props {
  src?: string
  alt?: string
  name?: string
  /** 像素尺寸 */
  size?: number
  rounded?: 'full' | 'lg'
}
const props = withDefaults(defineProps<Props>(), { size: 56, rounded: 'full' })

const failed = ref(false)
const initial = computed(() => (props.name ? props.name.trim().charAt(0) : '?'))
const sizeStyle = computed(() => ({ width: `${props.size}px`, height: `${props.size}px` }))
</script>

<template>
  <div
    class="app-avatar relative shrink-0 overflow-hidden border border-border bg-background-subtle"
    :class="rounded === 'full' ? 'rounded-full' : 'rounded-lg'"
    :style="sizeStyle"
  >
    <img
      v-if="src && !failed"
      :src="src"
      :alt="alt || name || ''"
      class="h-full w-full object-cover"
      loading="lazy"
      decoding="async"
      @error="failed = true"
    />
    <div
      v-else
      class="flex h-full w-full items-center justify-center font-display font-semibold text-text-secondary"
      :style="{ fontSize: `${Math.round(size * 0.4)}px` }"
      aria-hidden="true"
    >
      {{ initial }}
    </div>
  </div>
</template>
