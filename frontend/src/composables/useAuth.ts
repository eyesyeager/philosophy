import { useUserStore } from '@/stores/user'
import { useConfigStore } from '@/stores/config'

/**
 * 鉴权组合式（KD-09）：受限页/对话 CTA 调用。
 * 未登录触发对话能力时：保存当前 URL → 跳 SSO（不创建会话、不消耗次数，E001）。
 */
export function useAuth() {
  const userStore = useUserStore()
  const configStore = useConfigStore()

  function ensureLogin(): boolean {
    userStore.syncFromUrl()
    if (userStore.isLogin()) return true
    // 跳 SSO（client_id / sso_url 来自配置，禁止写死）
    const clientId = String(configStore.get('auth.client_id', '659812'))
    const ssoUrl = String(configStore.get('auth.sso_url', 'https://user.eyescode.top'))
    const redirect = encodeURIComponent(location.href)
    location.href = `${ssoUrl}/OAuth2?clientId=${clientId}&redirectUrl=${redirect}`
    return false
  }

  return { isLogin: () => userStore.isLogin(), ensureLogin }
}
