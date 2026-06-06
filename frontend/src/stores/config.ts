import { defineStore } from 'pinia'
import { ref } from 'vue'
import { fetchFrontendConfig } from '@/api/config'
import type { FrontendConfig } from '@/api/types'

// 反硬编码：所有业务文案/枚举/上限从此 store 读取，禁止前端写死。
const DEFAULT_CONFIG: FrontendConfig = {
  'chat.input.max_chars': 500,
  'chat.daily_limit.per_user': 30,
  'chat.suggestions.count_min': 2,
  'chat.suggestions.count_max': 3,
  'chat.session.title.max_chars': 40,
  'auth.client_id': '659812',
  'auth.sso_url': 'https://user.eyescode.top',
  'auth.error_codes.relogin': [20000, 20001, 20002, 20003, 20004, 20005],
  'seo.site_name': '耶瞳哲域',
  'copy.guest.chat_blocked': '登录后即可与哲学家对话',
  'copy.limit.reached': '今日对话次数已用完，请明天再来继续思考。',
}

const CACHE_KEY = 'frontend_config'
const CACHE_TTL = 5 * 60 * 1000

export const useConfigStore = defineStore('config', () => {
  const config = ref<FrontendConfig>({ ...DEFAULT_CONFIG })
  const loaded = ref(false)

  async function load(force = false): Promise<void> {
    // sessionStorage 缓存（5 分钟）
    if (!force && typeof sessionStorage !== 'undefined') {
      const raw = sessionStorage.getItem(CACHE_KEY)
      if (raw) {
        try {
          const { t, c } = JSON.parse(raw)
          if (Date.now() - t < CACHE_TTL) {
            config.value = { ...DEFAULT_CONFIG, ...c }
            loaded.value = true
            return
          }
        } catch {
          // ignore
        }
      }
    }
    try {
      const data = await fetchFrontendConfig()
      config.value = { ...DEFAULT_CONFIG, ...data }
      loaded.value = true
      if (typeof sessionStorage !== 'undefined') {
        sessionStorage.setItem(CACHE_KEY, JSON.stringify({ t: Date.now(), c: data }))
      }
    } catch {
      // E021 降级：保持内置默认值
      config.value = { ...DEFAULT_CONFIG }
    }
  }

  function get<T = unknown>(key: string, fallback?: T): T {
    return (config.value[key] as T) ?? (fallback as T)
  }

  return { config, loaded, load, get }
})
