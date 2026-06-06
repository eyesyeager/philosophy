<script setup lang="ts">
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import { Menu, ArrowLeft } from 'lucide-vue-next'
import ChatMessageItem from '@/components/ChatMessageItem.vue'
import ChatInputBar from '@/components/ChatInputBar.vue'
import SessionSidebar from '@/components/SessionSidebar.vue'
import AppAvatar from '@/components/AppAvatar.vue'
import { fetchSessionDetail } from '@/api/session'
import { useChatStore } from '@/stores/chat'
import { useSSE } from '@/composables/useSSE'
import { useAuth } from '@/composables/useAuth'
import { useAppConfig } from '@/composables/useAppConfig'
import { useToast } from '@/composables/useToast'
import { useSeo } from '@/composables/useSeo'
import type { ChatMessage } from '@/api/types'

const route = useRoute()
const router = useRouter()
const chat = useChatStore()
const { send, regenerate, stop } = useSSE()
const { ensureLogin } = useAuth()
const { inputMaxChars, dailyLimit, limitReached } = useAppConfig()
const toast = useToast()

useSeo({ title: '对话', noindex: true })

const loading = ref(true)
const loadError = ref(false)
const drawerOpen = ref(false)
const msgScroll = ref<HTMLElement | null>(null)
const inputRef = ref<InstanceType<typeof ChatInputBar> | null>(null)

const sessionId = computed(() => Number(route.params.sessionId))
const phi = computed(() => chat.session?.philosopher)
const quotaExhausted = computed(() => chat.quota.remaining <= 0)

// 连续 assistant 仅首条显示头像
function showAvatar(idx: number): boolean {
  const m = chat.messages[idx]
  if (m.role !== 'assistant') return true
  const prev = chat.messages[idx - 1]
  return !prev || prev.role !== 'assistant'
}
// 最后一条可重答的 assistant
const lastRegenerableId = computed(() => {
  for (let i = chat.messages.length - 1; i >= 0; i--) {
    const m = chat.messages[i]
    if (m.role === 'assistant' && (m.status === 'completed' || m.status === 'interrupted')) return m.id
    if (m.role === 'assistant' && m.status === 'superseded') continue
  }
  return null
})

async function scrollToBottom() {
  await nextTick()
  const el = msgScroll.value
  if (el) el.scrollTop = el.scrollHeight
}

async function load() {
  if (!ensureLogin()) return
  loading.value = true
  loadError.value = false
  try {
    const detail = await fetchSessionDetail(sessionId.value)
    chat.hydrate(detail)
    // 无历史消息时展示欢迎语
    if (!chat.messages.length && detail.session.philosopher.welcomeMessage) {
      chat.messages.push({
        id: -1,
        role: 'assistant',
        content: detail.session.philosopher.welcomeMessage,
        status: 'completed',
        createdAt: detail.session.lastActiveAt,
      } as ChatMessage)
    }
    await scrollToBottom()
    // 新会话（无真实消息）且有议题上下文时，自动触发哲学家围绕议题展开讨论
    const hasRealMessages = chat.messages.some((m) => m.id > 0)
    if (!hasRealMessages && chat.session?.topic && !chat.streaming) {
      send(`我们来讨论「${chat.session.topic.title}」这个议题吧`)
      scrollToBottom()
    }
  } catch (e) {
    console.error('[chat] load session failed', e)
    loadError.value = true
    toast.error((e as Error).message || '会话不存在或已删除')
  } finally {
    loading.value = false
  }
}

function onSend(content: string) {
  if (quotaExhausted.value) {
    toast.warning(limitReached())
    return
  }
  send(content)
  scrollToBottom()
}
function onSuggestion(s: string) {
  if (chat.streaming || quotaExhausted.value) return
  inputRef.value?.fillAndSend(s)
  scrollToBottom()
}
function onRegenerate(id: number) {
  if (quotaExhausted.value) {
    toast.warning(limitReached())
    return
  }
  regenerate(id)
  scrollToBottom()
}
function onStop() {
  stop()
}
function onNavigate(id: number) {
  drawerOpen.value = false
  if (id !== sessionId.value) router.push(`/chat/${id}`)
}

watch(() => chat.messages.map((m) => m.content).join('|'), scrollToBottom)
watch(sessionId, load)
onMounted(load)
</script>

<template>
  <div class="flex h-screen overflow-hidden bg-background-base">
    <!-- 桌面侧栏 -->
    <aside class="w-80 shrink-0 border-r border-border bg-background-elevated/60 mobile:hidden tablet:hidden desktop:block">
      <SessionSidebar :active-id="sessionId" @navigate="onNavigate" />
    </aside>

    <!-- 主聊天区 -->
    <div class="flex min-w-0 flex-1 flex-col">
      <!-- Header -->
      <header class="glass-panel z-header flex h-16 shrink-0 items-center gap-3 rounded-none border-x-0 border-t-0 px-4">
        <button
          class="hidden h-10 w-10 items-center justify-center rounded-full text-text-primary mobile:inline-flex tablet:inline-flex"
          aria-label="会话列表"
          @click="drawerOpen = true"
        >
          <Menu :size="20" />
        </button>
        <RouterLink to="/me" class="hidden h-10 w-10 items-center justify-center rounded-full text-text-primary desktop:hidden mobile:hidden" aria-label="返回">
          <ArrowLeft :size="20" />
        </RouterLink>

        <template v-if="phi">
          <AppAvatar :src="phi.avatarUrl" :name="phi.nameZh" :size="40" />
          <div class="min-w-0 flex-1">
            <h1 class="truncate text-headline font-semibold text-text-primary">{{ phi.nameZh }}</h1>
            <p v-if="chat.session?.topic" class="truncate text-footnote text-text-tertiary">
              议题：{{ chat.session.topic.title }}
            </p>
          </div>
        </template>
        <div v-else class="flex-1" />

        <!-- 配额 -->
        <div class="shrink-0 text-right">
          <p class="text-caption text-text-tertiary">今日剩余</p>
          <p class="text-callout font-semibold tabular-nums" :class="quotaExhausted ? 'text-error' : 'text-text-primary'">
            {{ chat.quota.remaining }}/{{ chat.quota.limit || dailyLimit() }}
          </p>
        </div>
      </header>

      <!-- 消息流 -->
      <div ref="msgScroll" class="scrollbar-calm min-h-0 flex-1 overflow-y-auto">
        <div class="mx-auto max-w-chat px-4 py-6">
          <!-- 加载骨架 -->
          <div v-if="loading" class="space-y-4">
            <div class="skeleton-shimmer h-20 w-2/3 rounded-card" />
            <div class="skeleton-shimmer ml-auto h-16 w-1/2 rounded-card" />
            <div class="skeleton-shimmer h-24 w-3/4 rounded-card" />
          </div>

          <!-- 加载失败 -->
          <div v-else-if="loadError" class="py-24 text-center">
            <p class="text-body text-text-secondary">会话不存在或已删除。</p>
            <RouterLink to="/me" class="mt-4 inline-block text-callout text-brand-muted hover:underline">返回会话列表</RouterLink>
          </div>

          <!-- 消息 -->
          <div v-else class="space-y-6">
            <ChatMessageItem
              v-for="(m, idx) in chat.messages"
              :key="m.id"
              :message="m"
              :philosopher-name="phi?.nameZh || ''"
              :philosopher-avatar="phi?.avatarUrl || ''"
              :show-avatar="showAvatar(idx)"
              :can-regenerate="m.id === lastRegenerableId"
              :streaming="chat.streaming"
              @regenerate="onRegenerate(m.id)"
              @retry="onRegenerate(m.id)"
            />

            <!-- 追问气泡 -->
            <div v-if="chat.suggestions.length && !chat.streaming" class="flex flex-wrap gap-2 pl-13 mobile:pl-0">
              <button
                v-for="(s, i) in chat.suggestions"
                :key="i"
                class="rounded-full border border-accent/34 bg-accent/8 px-4 py-2 text-callout text-brand-muted transition-[transform,background-color,border-color] duration-fast ease-enter hover:-translate-y-px hover:border-accent/60 hover:bg-accent/13 active:scale-[0.98] disabled:opacity-50"
                :disabled="quotaExhausted"
                @click="onSuggestion(s)"
              >
                {{ s }}
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- 输入栏 -->
      <div class="shrink-0 px-4 pb-4 mobile:px-3">
        <div class="mx-auto max-w-chat">
          <ChatInputBar
            ref="inputRef"
            :max-chars="inputMaxChars()"
            :streaming="chat.streaming"
            :disabled="quotaExhausted"
            :disabled-hint="quotaExhausted ? limitReached() : ''"
            @send="onSend"
            @stop="onStop"
          />
        </div>
      </div>
    </div>

    <!-- 移动/平板抽屉 -->
    <Transition name="drawer-fade">
      <div v-if="drawerOpen" class="fixed inset-0 z-drawer desktop:hidden" @click="drawerOpen = false">
        <div class="absolute inset-0 bg-brand/28" />
        <Transition name="drawer-slide" appear>
          <aside
            v-if="drawerOpen"
            class="glass-panel absolute left-0 top-0 h-full w-[86%] max-w-sm rounded-none"
            @click.stop
          >
            <SessionSidebar :active-id="sessionId" @navigate="onNavigate" />
          </aside>
        </Transition>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.pl-13 {
  padding-left: 52px;
}
.drawer-fade-enter-active,
.drawer-fade-leave-active {
  transition: opacity var(--duration-normal) var(--ease-enter);
}
.drawer-fade-enter-from,
.drawer-fade-leave-to {
  opacity: 0;
}
.drawer-slide-enter-active {
  transition: transform var(--duration-normal) var(--ease-ios);
}
.drawer-slide-leave-active {
  transition: transform var(--duration-fast) var(--ease-exit);
}
.drawer-slide-enter-from,
.drawer-slide-leave-to {
  transform: translateX(-100%);
}
</style>
