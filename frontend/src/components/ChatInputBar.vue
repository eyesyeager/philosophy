<script setup lang="ts">
import { ref, computed, nextTick, watch } from 'vue'
import { Send, Square } from 'lucide-vue-next'

interface Props {
  maxChars: number
  streaming?: boolean
  disabled?: boolean
  disabledHint?: string
}
const props = withDefaults(defineProps<Props>(), { streaming: false, disabled: false, disabledHint: '' })
const emit = defineEmits<{ send: [content: string]; stop: [] }>()

const text = ref('')
const textareaRef = ref<HTMLTextAreaElement | null>(null)

const trimmed = computed(() => text.value.trim())
const overLimit = computed(() => trimmed.value.length > props.maxChars)
const canSend = computed(() => !props.streaming && !props.disabled && trimmed.value.length > 0 && !overLimit.value)

function autoGrow() {
  const el = textareaRef.value
  if (!el) return
  el.style.height = 'auto'
  el.style.height = `${Math.min(el.scrollHeight, 160)}px`
}

watch(text, () => nextTick(autoGrow))

function onKeydown(e: KeyboardEvent) {
  // Enter 发送，Shift+Enter 换行
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
    e.preventDefault()
    submit()
  }
}

function submit() {
  if (!canSend.value) return
  emit('send', trimmed.value)
  text.value = ''
  nextTick(autoGrow)
}

/** 供父组件填入追问文本并发送 */
function fillAndSend(content: string) {
  if (props.streaming || props.disabled) return
  emit('send', content)
}
defineExpose({ fillAndSend })
</script>

<template>
  <div class="glass-panel safe-bottom rounded-2xl p-3">
    <div class="flex items-end gap-2">
      <textarea
        ref="textareaRef"
        v-model="text"
        rows="1"
        :placeholder="disabled ? (disabledHint || '暂不可发送') : '说点什么…（Enter 发送，Shift+Enter 换行）'"
        :disabled="disabled"
        class="max-h-40 min-h-[44px] flex-1 resize-none bg-transparent px-2 py-2.5 text-body leading-relaxed text-text-primary outline-none placeholder:text-text-tertiary disabled:opacity-60"
        @keydown="onKeydown"
      />

      <button
        v-if="streaming"
        class="inline-flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-fill-strong text-text-primary transition-transform duration-instant ease-enter active:scale-95"
        aria-label="停止生成"
        @click="emit('stop')"
      >
        <Square :size="18" fill="currentColor" />
      </button>
      <button
        v-else
        class="inline-flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-brand text-text-inverse transition-[transform,opacity] duration-instant ease-enter active:scale-95 disabled:opacity-40 disabled:active:scale-100"
        aria-label="发送"
        :disabled="!canSend"
        @click="submit"
      >
        <Send :size="18" />
      </button>
    </div>

    <div class="flex items-center justify-between px-2 pt-1.5">
      <span v-if="disabled && disabledHint" class="text-footnote text-warning">{{ disabledHint }}</span>
      <span v-else-if="overLimit" class="text-footnote text-error">最多输入 {{ maxChars }} 字</span>
      <span v-else class="text-footnote text-text-tertiary">&nbsp;</span>
      <span class="text-caption tabular-nums" :class="overLimit ? 'text-error' : 'text-text-tertiary'">
        {{ trimmed.length }}/{{ maxChars }}
      </span>
    </div>
  </div>
</template>
