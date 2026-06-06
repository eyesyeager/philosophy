<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { Menu, X } from 'lucide-vue-next'
import { useAppConfig } from '@/composables/useAppConfig'
import { useUserStore } from '@/stores/user'

const { siteName } = useAppConfig()
const userStore = useUserStore()
const open = ref(false)

const links = [
  { to: '/philosophers', label: '哲学家' },
  { to: '/topics', label: '议题' },
  { to: '/schools', label: '流派' },
]

function goChat() {
  open.value = false
  if (userStore.isLogin()) location.assign('/me')
  else userStore.login()
}
</script>

<template>
  <header class="fixed inset-x-0 top-4 z-header px-4">
    <nav class="glass-panel mx-auto flex h-14 max-w-content items-center justify-between rounded-full px-5 mobile:rounded-[18px]">
      <RouterLink to="/" class="font-display text-subtitle font-semibold tracking-tight text-text-primary">
        {{ siteName() }}
      </RouterLink>

      <!-- 桌面/平板导航 -->
      <div class="flex items-center gap-1 mobile:hidden">
        <RouterLink
          v-for="l in links"
          :key="l.to"
          :to="l.to"
          class="nav-link rounded-full px-4 py-2 text-callout text-text-secondary transition-colors duration-fast hover:text-text-primary"
          active-class="nav-active"
        >
          {{ l.label }}
        </RouterLink>
        <button
          class="ml-2 inline-flex h-10 items-center rounded-full bg-brand px-5 text-callout font-medium text-text-inverse transition-[transform,background-color] duration-fast ease-enter hover:bg-brand-hover active:scale-[0.97]"
          @click="goChat"
        >
          {{ userStore.isLogin() ? '我的对话' : '开始对话' }}
        </button>
      </div>

      <!-- 移动菜单按钮 -->
      <button
        class="hidden h-11 w-11 items-center justify-center rounded-full text-text-primary mobile:inline-flex"
        :aria-label="open ? '关闭菜单' : '打开菜单'"
        @click="open = !open"
      >
        <X v-if="open" :size="22" />
        <Menu v-else :size="22" />
      </button>
    </nav>

    <!-- 移动展开菜单 -->
    <Transition name="menu">
      <div v-if="open" class="glass-panel mx-auto mt-2 hidden max-w-content flex-col gap-1 rounded-[18px] p-3 mobile:flex">
        <RouterLink
          v-for="l in links"
          :key="l.to"
          :to="l.to"
          class="rounded-md px-4 py-3 text-body text-text-primary hover:bg-fill"
          @click="open = false"
        >
          {{ l.label }}
        </RouterLink>
        <button
          class="mt-1 h-12 rounded-md bg-brand text-body font-medium text-text-inverse active:scale-[0.98]"
          @click="goChat"
        >
          {{ userStore.isLogin() ? '我的对话' : '开始对话' }}
        </button>
      </div>
    </Transition>
  </header>
</template>

<style scoped>
.nav-active {
  color: hsl(var(--color-text-primary));
  position: relative;
}
.nav-active::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: 4px;
  width: 4px;
  height: 4px;
  border-radius: var(--radius-full);
  background: hsl(var(--color-accent));
  transform: translateX(-50%);
}
.menu-enter-active,
.menu-leave-active {
  transition: opacity var(--duration-normal) var(--ease-enter),
    transform var(--duration-normal) var(--ease-enter);
}
.menu-enter-from,
.menu-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
