<script setup lang="ts">
import ToastHost from '@/components/ToastHost.vue'
</script>

<template>
  <div id="app-root" class="min-h-screen">
    <router-view v-slot="{ Component }">
      <Transition name="route" mode="out-in">
        <component :is="Component" />
      </Transition>
    </router-view>
    <ToastHost />
  </div>
</template>

<style scoped>
.route-enter-active {
  transition: opacity var(--duration-slow) var(--ease-enter),
    transform var(--duration-slow) var(--ease-enter);
}
.route-enter-from {
  opacity: 0;
  transform: translateY(8px);
}
.route-leave-active {
  transition: opacity var(--duration-fast) var(--ease-exit);
}
.route-leave-to {
  opacity: 0;
}
</style>
