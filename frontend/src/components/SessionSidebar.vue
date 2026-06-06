<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Plus, Pin, PinOff, Pencil, Trash2, Check, X } from 'lucide-vue-next'
import AppAvatar from './AppAvatar.vue'
import EmptyState from './EmptyState.vue'
import { useSessionStore } from '@/stores/session'
import { useAppConfig } from '@/composables/useAppConfig'
import { useToast } from '@/composables/useToast'

interface Props {
  activeId?: number | null
}
const props = withDefaults(defineProps<Props>(), { activeId: null })
const emit = defineEmits<{ navigate: [id: number] }>()

const router = useRouter()
const store = useSessionStore()
const { titleMaxChars } = useAppConfig()
const toast = useToast()

const keyword = ref('')
const editingId = ref<number | null>(null)
const editTitle = ref('')
const confirmDeleteId = ref<number | null>(null)

const sorted = computed(() => store.list)

let timer: ReturnType<typeof setTimeout> | null = null
function onSearch() {
  if (timer) clearTimeout(timer)
  timer = setTimeout(() => store.loadList(keyword.value.trim() || undefined), 400)
}

function open(id: number) {
  if (editingId.value === id) return
  emit('navigate', id)
}

function startRename(id: number, current: string) {
  editingId.value = id
  editTitle.value = current
}
async function confirmRename(id: number) {
  const t = editTitle.value.trim()
  if (!t || t.length > titleMaxChars()) {
    toast.error(`标题需为 1-${titleMaxChars()} 字`)
    return
  }
  try {
    await store.rename(id, t)
    toast.success('已重命名')
  } catch (e) {
    console.error('[sidebar] rename failed', e)
    toast.error((e as Error).message || '重命名失败')
  } finally {
    editingId.value = null
  }
}

async function togglePin(id: number) {
  try {
    await store.togglePin(id)
  } catch (e) {
    console.error('[sidebar] pin failed', e)
    toast.error('操作失败')
  }
}

async function doDelete(id: number) {
  try {
    await store.remove(id)
    toast.success('会话已删除')
    confirmDeleteId.value = null
    if (props.activeId === id) router.push('/me')
  } catch (e) {
    console.error('[sidebar] delete failed', e)
    toast.error('删除失败')
  }
}

watch(() => keyword.value, () => { /* handled by onSearch */ })
onMounted(() => store.loadList())
</script>

<template>
  <div class="flex h-full flex-col">
    <!-- 顶部：搜索 + 新建 -->
    <div class="shrink-0 space-y-3 p-4">
      <button
        class="inline-flex h-11 w-full items-center justify-center gap-2 rounded-md bg-brand text-callout font-medium text-text-inverse transition-[transform,background-color] duration-fast ease-enter hover:bg-brand-hover active:scale-[0.98]"
        @click="router.push('/philosophers')"
      >
        <Plus :size="18" /> 新对话
      </button>
      <div class="relative">
        <Search :size="16" class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-text-tertiary" />
        <input
          v-model="keyword"
          type="search"
          placeholder="搜索会话…"
          class="h-10 w-full rounded-md border border-border bg-background-elevated/88 pl-9 pr-3 text-callout text-text-primary outline-none focus:border-brand-muted focus:ring-2 focus:ring-brand-muted/15"
          @input="onSearch"
        />
      </div>
    </div>

    <!-- 列表 -->
    <div class="scrollbar-calm min-h-0 flex-1 overflow-y-auto px-3 pb-4">
      <div v-if="store.loading" class="space-y-2 px-1">
        <div v-for="i in 5" :key="i" class="skeleton-shimmer h-16 rounded-md" />
      </div>

      <EmptyState
        v-else-if="!sorted.length"
        title="还没有一段被保存的思考。"
        description="选择一位哲学家，开始你的第一段对话。"
        action-text="去选择一位哲学家"
        @action="router.push('/philosophers')"
      />

      <ul v-else class="space-y-1">
        <li
          v-for="s in sorted"
          :key="s.sessionId"
          class="group rounded-md border border-transparent p-3 transition-colors duration-fast hover:bg-fill"
          :class="{ 'border-border bg-fill': activeId === s.sessionId }"
        >
          <!-- 编辑模式 -->
          <div v-if="editingId === s.sessionId" class="flex items-center gap-2">
            <input
              v-model="editTitle"
              :maxlength="titleMaxChars()"
              class="h-9 flex-1 rounded-sm border border-brand-muted bg-background-elevated px-2 text-callout text-text-primary outline-none"
              @keydown.enter="confirmRename(s.sessionId)"
              @keydown.esc="editingId = null"
            />
            <button class="text-success" aria-label="确认" @click="confirmRename(s.sessionId)"><Check :size="18" /></button>
            <button class="text-text-tertiary" aria-label="取消" @click="editingId = null"><X :size="18" /></button>
          </div>

          <!-- 删除确认 -->
          <div v-else-if="confirmDeleteId === s.sessionId" class="flex items-center justify-between gap-2">
            <span class="text-footnote text-error">删除这段对话？</span>
            <div class="flex gap-2">
              <button class="text-footnote text-error hover:underline" @click="doDelete(s.sessionId)">删除</button>
              <button class="text-footnote text-text-tertiary hover:underline" @click="confirmDeleteId = null">取消</button>
            </div>
          </div>

          <!-- 正常条目 -->
          <div v-else class="flex cursor-pointer items-start gap-3" @click="open(s.sessionId)">
            <AppAvatar :src="s.philosopher.avatarUrl" :name="s.philosopher.nameZh" :size="36" />
            <div class="min-w-0 flex-1">
              <div class="flex items-center gap-1.5">
                <Pin v-if="s.isPinned" :size="12" class="shrink-0 text-accent" />
                <span class="truncate text-callout font-medium text-text-primary">{{ s.title }}</span>
              </div>
              <p class="mt-0.5 truncate text-footnote text-text-tertiary">
                {{ s.lastMessagePreview || s.philosopher.nameZh }}
              </p>
            </div>
            <!-- 操作 -->
            <div class="flex shrink-0 items-center gap-1 opacity-0 transition-opacity duration-fast group-hover:opacity-100 mobile:opacity-100" @click.stop>
              <button class="rounded p-1 text-text-tertiary hover:text-brand-muted" :aria-label="s.isPinned ? '取消置顶' : '置顶'" @click="togglePin(s.sessionId)">
                <PinOff v-if="s.isPinned" :size="15" />
                <Pin v-else :size="15" />
              </button>
              <button class="rounded p-1 text-text-tertiary hover:text-brand-muted" aria-label="重命名" @click="startRename(s.sessionId, s.title)">
                <Pencil :size="15" />
              </button>
              <button class="rounded p-1 text-text-tertiary hover:text-error" aria-label="删除" @click="confirmDeleteId = s.sessionId">
                <Trash2 :size="15" />
              </button>
            </div>
          </div>
        </li>
      </ul>
    </div>
  </div>
</template>
