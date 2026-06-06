<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { useAppConfig } from '@/composables/useAppConfig'

const { siteName } = useAppConfig()
const year = new Date().getFullYear()
</script>

<template>
  <footer class="mt-20 border-t border-border/70 bg-background-subtle/50 flex flex-col items-center justify-center py-5">
    <p class="text-center text-sm text-muted-foreground/60">总是在矛盾与否定中螺旋前进</p>
    <p class="text-center text-sm text-muted-foreground/60">© {{ year }} <a href="https://space.eyescode.top" target="_blank" rel="noopener noreferrer" class="hover:underline">{{ siteName() }}</a></p>
  </footer>
</template>
