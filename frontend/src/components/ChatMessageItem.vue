<script setup lang="ts">
import { RotateCcw } from 'lucide-vue-next'
import AppAvatar from './AppAvatar.vue'
import type { ChatMessage } from '@/api/types'

interface Props {
  message: ChatMessage
  philosopherName: string
  philosopherAvatar: string
  /** 是否显示头像（连续 assistant 只首条显示） */
  showAvatar?: boolean
  /** 是否为最后一条 assistant（可重答） */
  canRegenerate?: boolean
  streaming?: boolean
}
withDefaults(defineProps<Props>(), { showAvatar: true, canRegenerate: false, streaming: false })
defineEmits<{ regenerate: []; retry: [] }>()
</script>

<template>
  <!-- 用户消息（右） -->
  <div v-if="message.role === 'user'" class="flex justify-end">
    <div class="max-w-[72%] rounded-[18px_18px_6px_18px] bg-brand px-4 py-3 text-body leading-relaxed text-text-inverse mobile:max-w-[86%]">
      {{ message.content }}
    </div>
  </div>

  <!-- 哲学家消息（左） -->
  <div v-else class="flex items-start gap-3">
    <div class="w-10 shrink-0">
      <AppAvatar
        v-if="showAvatar"
        :src="philosopherAvatar"
        :name="philosopherName"
        :size="40"
      />
    </div>

    <div class="min-w-0 max-w-[76%] mobile:max-w-[88%]">
      <!-- 失败占位 -->
      <div
        v-if="message.status === 'failed'"
        class="surface-card message-failed rounded-[18px_18px_18px_6px] px-4 py-3"
      >
        <p class="text-callout text-error">{{ message.content || '暂时无法回答，请重试' }}</p>
        <button
          class="mt-2 inline-flex items-center gap-1 text-footnote text-brand-muted hover:underline"
          @click="$emit('retry')"
        >
          <RotateCcw :size="13" /> 重试
        </button>
      </div>

      <!-- 正常 / streaming / interrupted / superseded -->
      <div
        v-else
        class="surface-card rounded-[18px_18px_18px_6px] px-4 py-3"
        :class="{
          'message-streaming': message.status === 'streaming',
          'message-interrupted': message.status === 'interrupted',
          'message-superseded': message.status === 'superseded',
        }"
      >
        <p
          class="whitespace-pre-wrap text-body leading-[1.72] text-text-primary"
          :class="{ 'streaming-caret': message.status === 'streaming' && message.content }"
        >{{ message.content }}</p>

        <!-- 思考中（streaming 但还无内容） -->
        <div v-if="message.status === 'streaming' && !message.content" class="flex items-center gap-2 py-1">
          <span class="text-footnote text-text-tertiary">哲学家正在思考</span>
          <span class="flex gap-1">
            <span class="h-1.5 w-1.5 rounded-full bg-text-tertiary animate-thinking-dot" style="animation-delay: 0ms" />
            <span class="h-1.5 w-1.5 rounded-full bg-text-tertiary animate-thinking-dot" style="animation-delay: 160ms" />
            <span class="h-1.5 w-1.5 rounded-full bg-text-tertiary animate-thinking-dot" style="animation-delay: 320ms" />
          </span>
        </div>
      </div>

      <!-- 中断状态条 -->
      <p v-if="message.status === 'interrupted'" class="mt-1.5 text-footnote text-warning">回答已中断</p>
      <p v-if="message.status === 'superseded'" class="mt-1.5 text-footnote text-text-tertiary">已被新回答替代</p>

      <!-- 重新回答 -->
      <button
        v-if="canRegenerate && (message.status === 'completed' || message.status === 'interrupted') && !streaming"
        class="mt-2 inline-flex items-center gap-1 text-footnote text-brand-muted transition-colors duration-fast hover:text-text-primary"
        @click="$emit('regenerate')"
      >
        <RotateCcw :size="13" /> 重新回答
      </button>
    </div>
  </div>
</template>
