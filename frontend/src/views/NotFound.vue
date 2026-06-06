<script setup lang="ts">
import { RouterLink } from 'vue-router'
import PublicLayout from '@/components/PublicLayout.vue'
import AppButton from '@/components/AppButton.vue'
import { useSeo } from '@/composables/useSeo'

useSeo({ title: '页面不存在', noindex: true })
</script>

<template>
  <PublicLayout>
    <div class="py-32 text-center">
      <p class="font-display text-display font-semibold text-text-tertiary">404</p>
      <h1 class="mt-2 font-display text-title-1 font-semibold text-text-primary">这里空无一物</h1>
      <p class="mt-3 text-body text-text-secondary">你寻找的页面或许从未存在，或已成为过去。</p>
      <RouterLink to="/" class="mt-8 inline-block">
        <AppButton>返回首页</AppButton>
      </RouterLink>
    </div>
  </PublicLayout>
</template>
