<script setup lang="ts">
import { computed } from 'vue'

interface Props {
  variant?: 'primary' | 'secondary' | 'ghost' | 'danger'
  size?: 'sm' | 'md' | 'lg'
  block?: boolean
  loading?: boolean
  disabled?: boolean
  type?: 'button' | 'submit'
}

const props = withDefaults(defineProps<Props>(), {
  variant: 'primary',
  size: 'md',
  block: false,
  loading: false,
  disabled: false,
  type: 'button',
})

const sizeClass = computed(() => {
  switch (props.size) {
    case 'sm': return 'h-9 px-4 text-callout'
    case 'lg': return 'h-[52px] px-8 text-subtitle'
    default: return 'h-11 px-6 text-body'
  }
})

const variantClass = computed(() => {
  switch (props.variant) {
    case 'secondary':
      return 'bg-fill text-brand-muted border border-border hover:bg-fill-strong'
    case 'ghost':
      return 'bg-transparent text-text-secondary hover:bg-fill'
    case 'danger':
      return 'bg-transparent text-error border border-error/40 hover:bg-error/8'
    default:
      return 'bg-brand text-text-inverse hover:bg-brand-hover'
  }
})
</script>

<template>
  <button
    :type="type"
    :disabled="disabled || loading"
    class="app-button inline-flex items-center justify-center gap-2 rounded-md font-medium transition-[transform,background-color,border-color,color] duration-fast ease-enter disabled:opacity-50 disabled:pointer-events-none"
    :class="[sizeClass, variantClass, block ? 'w-full' : '']"
  >
    <span
      v-if="loading"
      class="inline-block h-4 w-4 animate-spin rounded-full border-2 border-current border-t-transparent"
      aria-hidden="true"
    />
    <slot />
  </button>
</template>

<style scoped>
.app-button:active:not(:disabled) {
  transform: scale(0.97);
}
</style>
