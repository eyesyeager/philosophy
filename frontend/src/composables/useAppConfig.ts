import { useConfigStore } from '@/stores/config'

/**
 * 配置消费组合式（反硬编码）：所有业务文案/枚举/限值从此读取，禁止页面写死。
 * 提供带类型转换的便捷读取。
 */
export function useAppConfig() {
  const store = useConfigStore()

  function num(key: string, fallback: number): number {
    const v = store.get<unknown>(key)
    const n = typeof v === 'string' ? Number(v) : (v as number)
    return Number.isFinite(n) ? (n as number) : fallback
  }

  function str(key: string, fallback = ''): string {
    const v = store.get<unknown>(key)
    return v == null ? fallback : String(v)
  }

  function arr(key: string, fallback: string[] = []): string[] {
    const v = store.get<unknown>(key)
    return Array.isArray(v) ? (v as string[]) : fallback
  }

  return {
    store,
    num,
    str,
    arr,
    // 常用业务配置快捷读取（带与后端一致的安全默认值）
    inputMaxChars: () => num('chat.input.max_chars', 500),
    dailyLimit: () => num('chat.daily_limit.per_user', 30),
    titleMaxChars: () => num('chat.session.title.max_chars', 40),
    siteName: () => str('seo.site_name', '耶瞳哲域'),
    guestChatBlocked: () => str('copy.guest.chat_blocked', '登录后即可与哲学家对话'),
    limitReached: () => str('copy.limit.reached', '今日对话次数已用完，请明天再来继续思考。'),
  }
}
