<script setup lang="ts">
interface Props {
  /** 是否激活（筛选选中态） */
  active?: boolean
  /** 是否为推荐/精选金色标签 */
  accent?: boolean
  /** 可点击（渲染为 button） */
  clickable?: boolean
}
withDefaults(defineProps<Props>(), { active: false, accent: false, clickable: false })
</script>

<template>
  <component
    :is="clickable ? 'button' : 'span'"
    class="tag-chip inline-flex items-center rounded-full px-3 py-1 text-caption transition-[background-color,border-color,color,transform] duration-fast ease-enter"
    :class="[
      active
        ? 'bg-brand-muted text-text-inverse border border-brand-muted'
        : accent
          ? 'bg-accent/8 text-brand-muted border border-accent/40'
          : 'bg-fill text-text-secondary border border-border',
      clickable ? 'cursor-pointer hover:border-brand-muted/60' : '',
    ]"
  >
    <slot />
  </component>
</template>

<style scoped>
.tag-chip:is(button):active {
  transform: scale(0.98);
}
</style>
