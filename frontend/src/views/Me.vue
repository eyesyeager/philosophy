<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import SessionSidebar from '@/components/SessionSidebar.vue'
import { useAuth } from '@/composables/useAuth'
import { useSeo } from '@/composables/useSeo'

const router = useRouter()
const { ensureLogin } = useAuth()

useSeo({ title: '我的对话', noindex: true })

function onNavigate(id: number) {
  router.push(`/chat/${id}`)
}

onMounted(() => {
  ensureLogin()
})
</script>

<template>
  <div class="mx-auto flex h-screen max-w-2xl flex-col bg-background-base">
    <header class="flex h-16 shrink-0 items-center border-b border-border px-4">
      <h1 class="font-display text-subtitle font-semibold text-text-primary">我的对话</h1>
    </header>
    <div class="min-h-0 flex-1">
      <SessionSidebar @navigate="onNavigate" />
    </div>
  </div>
</template>
