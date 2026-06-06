<script setup lang="ts">
import AppButton from './AppButton.vue'

interface Props {
  title: string
  description?: string
  actionText?: string
}
defineProps<Props>()
defineEmits<{ action: [] }>()
</script>

<template>
  <div class="empty-state flex flex-col items-center justify-center px-6 py-16 text-center">
    <svg
      class="mb-5 text-text-tertiary"
      width="56"
      height="56"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="1.4"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
    >
      <path d="M4 19.5A2.5 2.5 0 0 1 6.5 17H20" />
      <path d="M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z" />
    </svg>
    <h3 class="text-subtitle font-semibold text-text-primary">{{ title }}</h3>
    <p v-if="description" class="mt-2 max-w-sm text-body text-text-secondary">{{ description }}</p>
    <AppButton v-if="actionText" variant="secondary" class="mt-6" @click="$emit('action')">
      {{ actionText }}
    </AppButton>
  </div>
</template>
