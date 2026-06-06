<script setup lang="ts">
import AppNav from './AppNav.vue'
import AppFooter from './AppFooter.vue'

interface Props {
  /** 内容区是否限制最大宽度 */
  narrow?: boolean
}
withDefaults(defineProps<Props>(), { narrow: false })
</script>

<template>
  <div class="flex min-h-screen flex-col bg-background-base">
    <AppNav />
    <main class="flex-1 pt-24 mobile:pt-20">
      <div class="mx-auto px-4" :class="narrow ? 'max-w-reading' : 'max-w-content'">
        <slot />
      </div>
    </main>
    <AppFooter />
  </div>
</template>
