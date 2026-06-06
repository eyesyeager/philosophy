import { reactive } from 'vue'

export type ToastType = 'success' | 'error' | 'warning' | 'info'

export interface ToastItem {
  id: number
  type: ToastType
  message: string
}

interface ToastState {
  list: ToastItem[]
}

// 全局单例 Toast 状态（避免每页重复实例化）
const state = reactive<ToastState>({ list: [] })
let seed = 0

function push(type: ToastType, message: string, duration = 2600): void {
  const id = ++seed
  state.list.push({ id, type, message })
  if (typeof window !== 'undefined') {
    window.setTimeout(() => remove(id), duration)
  }
}

function remove(id: number): void {
  const idx = state.list.findIndex((t) => t.id === id)
  if (idx !== -1) state.list.splice(idx, 1)
}

export function useToast() {
  return {
    toasts: state.list,
    remove,
    success: (m: string) => push('success', m),
    error: (m: string) => push('error', m),
    warning: (m: string) => push('warning', m),
    info: (m: string) => push('info', m),
  }
}
