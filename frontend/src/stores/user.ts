import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getToken, clearToken, saveTokenFromUrl, redirectToSso } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref<string | null>(typeof window !== 'undefined' ? getToken() : null)

  function isLogin(): boolean {
    return !!token.value
  }

  /** 在应用入口/全局守卫调用：处理回跳 token（保存并清理 URL）。返回是否处理了 URL token。 */
  function syncFromUrl(): boolean {
    const handled = saveTokenFromUrl()
    token.value = getToken()
    return handled
  }

  function login(): void {
    redirectToSso()
  }

  function logout(): void {
    clearToken()
    token.value = null
  }

  return { token, isLogin, syncFromUrl, login, logout }
})
