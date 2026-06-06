<script setup lang="ts">
import { useToast } from '@/composables/useToast'

const { toasts, remove } = useToast()

const lineClass: Record<string, string> = {
  success: 'before:bg-success',
  error: 'before:bg-error',
  warning: 'before:bg-warning',
  info: 'before:bg-info',
}
</script>

<template>
  <Teleport to="body">
    <div
      class="pointer-events-none fixed z-toast flex flex-col gap-3 mobile:left-1/2 mobile:top-4 mobile:-translate-x-1/2 desktop:right-6 desktop:top-6 tablet:right-6 tablet:top-6"
      role="status"
      aria-live="polite"
    >
      <div
        v-for="t in toasts"
        :key="t.id"
        class="glass-panel pointer-events-auto relative flex min-w-[240px] max-w-sm items-center gap-3 overflow-hidden rounded-lg px-4 py-3 animate-toast-in before:absolute before:left-0 before:top-0 before:h-full before:w-[3px] before:content-['']"
        :class="lineClass[t.type]"
        @click="remove(t.id)"
      >
        <span class="text-callout text-text-primary">{{ t.message }}</span>
      </div>
    </div>
  </Teleport>
</template>
