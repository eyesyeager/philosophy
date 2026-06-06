import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { SessionBrief } from '@/api/types'
import { fetchSessions, updateSession, deleteSession } from '@/api/session'

/** 会话列表 store：列表、搜索、置顶、重命名、软删除。 */
export const useSessionStore = defineStore('session', () => {
  const list = ref<SessionBrief[]>([])
  const loading = ref(false)

  function sortList(): void {
    list.value.sort((a, b) => {
      if (a.isPinned !== b.isPinned) return a.isPinned ? -1 : 1
      const at = a.isPinned ? (a.pinnedAt ?? a.lastActiveAt) : a.lastActiveAt
      const bt = b.isPinned ? (b.pinnedAt ?? b.lastActiveAt) : b.lastActiveAt
      return new Date(bt).getTime() - new Date(at).getTime()
    })
  }

  async function loadList(keyword?: string): Promise<void> {
    loading.value = true
    try {
      const page = await fetchSessions({ keyword, pageSize: 50 })
      list.value = page.list
      sortList()
    } finally {
      loading.value = false
    }
  }

  async function rename(id: number, title: string): Promise<void> {
    const updated = await updateSession(id, { title })
    patch(id, updated)
  }

  async function togglePin(id: number): Promise<void> {
    const item = list.value.find((s) => s.sessionId === id)
    if (!item) return
    const updated = await updateSession(id, { isPinned: !item.isPinned })
    patch(id, updated)
    sortList()
  }

  async function remove(id: number): Promise<void> {
    await deleteSession(id)
    const idx = list.value.findIndex((s) => s.sessionId === id)
    if (idx !== -1) list.value.splice(idx, 1)
  }

  function patch(id: number, data: SessionBrief): void {
    const idx = list.value.findIndex((s) => s.sessionId === id)
    if (idx !== -1) list.value[idx] = { ...list.value[idx], ...data }
  }

  return { list, loading, loadList, rename, togglePin, remove, patch }
})
