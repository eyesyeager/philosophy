# 耶瞳哲域 - 接口契约（API Spec）

**版本**：v1.0（前后端共同遵守的唯一基线）
**创建日期**：2026-06-02
**负责人**：@架构师
**配套**：`docs/architecture.md` v1.0
**Base URL**：`${VITE_API_DOMAIN}`，统一前缀 `/api/v1`

> ⚠️ 任何接口变更必须由 @架构师广播并升版本号；@前端/@后端/@测试 以本文档为唯一基线。
> 比对矩阵：前后端实现须与本文逐字段一致（0 不一致才可签署）。

---

## 一、通用约定

### 1.1 统一响应格式
```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1735660800000
}
```
- `code`：`200`=成功；业务错误见 §1.3；鉴权错误 `20000~20008`（eyesUser）。
- `message`：人类可读信息。
- `data`：业务数据，失败时为 `null`。
- `timestamp`：服务器毫秒时间戳。
- HTTP 状态码统一 `200`（除 SSE/404/5xx），业务结果由 `code` 表达，便于前端拦截器统一处理鉴权码。

### 1.2 鉴权
- Header：`authorization: <jwt>`（请求与响应同名，响应头携带续期 token 需前端回写）。
- 权限注解：`@Permission(NO)` 公开 / `@Permission(USER)` 需登录。
- 当前用户：后端 `UserInfoHolder.getUid()`。

### 1.3 错误码字典
| code | 含义 | 触发 | 前端处理 |
|---|---|---|---|
| 200 | 成功 | - | 正常 |
| 40001 | 参数校验失败 | 缺参/格式错 | 字段级提示 |
| 40002 | 输入超长 | content > max_chars (E005) | 提示"最多输入 N 字" |
| 40003 | 空输入 | content 空白 (E006) | 禁用发送 |
| 40401 | 资源不存在 | 哲学家/议题 slug 无 (E016) | 404 页 |
| 40402 | 会话不存在 | sessionId 无效 (E013) | "会话不存在或已删除" |
| 40301 | 无权访问 | 会话不归属当前用户 (E014) | "无权访问该会话" |
| 40901 | 内容已下架 | philosopher/topic offline (E015/E016) | "暂不可对话/访问" |
| 42901 | 达每日上限 | Redis 计数≥上限 (E004) | 展示 limit.reached 文案 |
| 50001 | 模型超时 | >model_timeout_ms (E008) | 可重试占位 |
| 50002 | 模型失败 | 供应商错误/限流 (E009) | "暂时无法回答，请重试" |
| 50000 | 系统异常 | 未捕获 | "系统繁忙" |
| 20000 | 权限不足 | eyesUser | 清 token 跳登录 |
| 20001 | Token 非法/伪造/appId 不匹配 | eyesUser | 清 token 跳登录 |
| 20002 | Token 已过期 | eyesUser | 清 token 跳登录 |
| 20003 | 账号被冻结 | eyesUser | 提示并跳登录 |
| 20004 | 账户不存在 | eyesUser | 跳登录 |
| 20005 | 非法角色 | eyesUser | 跳登录 |
| 20008 | 参数非法（鉴权） | eyesUser | 修正参数 |

> 前端 `request.ts` 将 `[20000,20001,20002,20003,20004,20005]` 统一处理为"清 token + 跳 SSO"。

### 1.4 分页约定
- 请求：`page`(从1)、`pageSize`(默认20，最大50)。
- 响应：`{ list: [], total, page, pageSize }`。

---

## 二、配置接口

### 2.1 获取前端配置
**GET** `/api/v1/config/frontend`　`@Permission(NO)`
- 说明：返回 `sys_config` 中 `is_frontend=1` 的键，前端启动时拉取。
- 请求参数：无（可选 `?group=`）。
- 响应 `data`：
```json
{
  "chat.daily_limit.per_user": 30,
  "chat.input.max_chars": 500,
  "chat.suggestions.count_min": 2,
  "chat.suggestions.count_max": 3,
  "chat.session.title.max_chars": 40,
  "auth.client_id": "659812",
  "auth.sso_url": "https://user.eyescode.top",
  "auth.header_name": "authorization",
  "auth.error_codes.relogin": [20000,20001,20002,20003,20004,20005],
  "seo.site_name": "耶瞳哲域",
  "copy.guest.chat_blocked": "登录后即可与哲学家对话",
  "copy.limit.reached": "今日对话次数已用完，请明天再来继续思考。",
  "enum.session.mode": ["single","debate"],
  "enum.message.status": ["pending","streaming","completed","failed","interrupted","superseded"],
  "enum.content.status": ["draft","published","offline"]
}
```

---

## 三、内容接口（公开）

### 3.1 哲学家列表
**GET** `/api/v1/philosophers`　`@Permission(NO)`
- Query：`schoolSlug?`、`era?`、`region?`、`keyword?`、`sort?`(recommended|era，默认 recommended)、`page?`、`pageSize?`
- 响应 `data`：
```json
{
  "list": [{
    "id": 1, "code": "PHI-001", "slug": "socrates",
    "nameZh": "苏格拉底", "nameEn": "Socrates", "originalName": "Σωκράτης",
    "avatarUrl": "https://.../socrates.png", "avatarAlt": "苏格拉底肖像",
    "birthDeath": "前470–前399", "countryRegion": "古希腊·雅典", "era": "古典时期",
    "oneLiner": "以追问唤醒灵魂的哲学先师",
    "schools": [{"slug":"ancient-greek","nameZh":"古希腊哲学"}],
    "thoughtTags": ["认识你自己","德性即知识"],
    "sortWeight": 100
  }],
  "total": 12, "page": 1, "pageSize": 20
}
```

### 3.2 哲学家详情
**GET** `/api/v1/philosophers/{slug}`　`@Permission(NO)`
- 仅返回 `status=published`；否则 `40401`。
- 响应 `data`：
```json
{
  "id": 1, "code": "PHI-001", "slug": "socrates",
  "nameZh": "苏格拉底", "nameEn": "Socrates", "originalName": "Σωκράτης",
  "avatarUrl": "...", "avatarAlt": "苏格拉底肖像",
  "birthDeath": "前470–前399", "countryRegion": "古希腊·雅典", "era": "古典时期",
  "oneLiner": "以追问唤醒灵魂的哲学先师",
  "bio": "200-500字简介...",
  "works": ["《申辩篇》","《克里同篇》"],
  "thoughtTags": ["认识你自己","德性即知识","诘问"],
  "quotes": [{"content":"未经审视的人生不值得过","source":"《申辩篇》"}],
  "schools": [{"slug":"ancient-greek","nameZh":"古希腊哲学"}],
  "recommendedTopics": [{"slug":"good-life","title":"什么是美好生活？"}],
  "seo": {"title":"...","description":"...","ogImageUrl":"...","canonical":"..."},
  "jsonLd": { "@context":"https://schema.org","@type":"Person","name":"苏格拉底" }
}
```

### 3.3 议题列表
**GET** `/api/v1/topics`　`@Permission(NO)`
- Query：`schoolSlug?`、`keyword?`、`page?`、`pageSize?`
- 响应 `data`：
```json
{
  "list": [{
    "id": 1, "code": "TOPIC-001", "slug": "free-will",
    "title": "自由意志是否存在？", "intro": "当选择受性格、环境和算法影响时，我们还自由吗？",
    "schools": [{"slug":"german-classical","nameZh":"德国古典哲学"}],
    "recommendedPhilosophers": [{"slug":"immanuel-kant","nameZh":"康德"}],
    "seoKeywords": ["自由意志","决定论"], "sortWeight": 100
  }],
  "total": 24, "page": 1, "pageSize": 20
}
```

### 3.4 议题详情
**GET** `/api/v1/topics/{slug}`　`@Permission(NO)`
- 仅 `published`；否则 `40401`。
- 响应 `data`：
```json
{
  "id": 1, "code": "TOPIC-001", "slug": "free-will",
  "title": "自由意志是否存在？", "intro": "...",
  "body": "正文≥600字（HTML 或 Markdown 约定为纯文本段落）",
  "bodyOutline": ["问题引入","哲学史脉络","三位哲学家视角","现实案例","对话引导"],
  "schools": [{"slug":"german-classical","nameZh":"德国古典哲学"}],
  "recommendedPhilosophers": [
    {"id":4,"slug":"immanuel-kant","nameZh":"康德","avatarUrl":"...","oneLiner":"..."}
  ],
  "seoKeywords": ["自由意志","决定论","康德自由","萨特选择"],
  "relatedTopics": [{"slug":"authentic-self","title":"何为真实的自我？"}],
  "seo": {"title":"...","description":"...","ogImageUrl":"...","canonical":"..."},
  "jsonLd": {"@context":"https://schema.org","@type":"Article","headline":"自由意志是否存在？"}
}
```
> `recommendedPhilosophers` 恰好 3 位（PRD 约束）。

### 3.5 流派列表 / 详情（SEO 预留页）
**GET** `/api/v1/schools`　`@Permission(NO)` → `{list:[{slug,nameZh,nameEn,description,philosopherCount,topicCount}]}`
**GET** `/api/v1/schools/{slug}`　`@Permission(NO)` → 流派详情 + 关联哲学家/议题列表 + seo/jsonLd。

---

## 四、会话接口（需登录）

### 4.1 创建会话
**POST** `/api/v1/sessions`　`@Permission(USER)`
- Body：
```json
{ "philosopherId": 1, "topicId": null, "mode": "single" }
```
- 校验：哲学家须 published（否则 40901/E015）；topicId 非空时须 published；mode 固定 single。
- 响应 `data`：
```json
{
  "sessionId": 1001,
  "title": "与苏格拉底的对话",
  "philosopher": {"id":1,"slug":"socrates","nameZh":"苏格拉底","avatarUrl":"..."},
  "topic": {"id":1,"slug":"free-will","title":"自由意志是否存在？"},
  "welcomeMessage": "欢迎你，让我们一起审视...",
  "suggestions": ["什么是真正的知识？","德性可以被教导吗？","如何认识自己？"],
  "quota": {"used": 0, "limit": 30, "remaining": 30}
}
```

### 4.2 会话列表 / 搜索
**GET** `/api/v1/sessions`　`@Permission(USER)`
- Query：`keyword?`(标题+消息内容搜索)、`includeDeleted?`(默认 false)、`page?`、`pageSize?`
- 排序：`is_pinned desc, pinned_at desc, last_active_at desc`。
- 响应 `data`：
```json
{
  "list": [{
    "sessionId": 1001, "title": "与苏格拉底的对话",
    "philosopher": {"slug":"socrates","nameZh":"苏格拉底","avatarUrl":"..."},
    "topic": {"slug":"free-will","title":"自由意志是否存在？"},
    "lastMessagePreview": "我认为知识是...", "messageCount": 6,
    "isPinned": true, "pinnedAt": "2026-06-02T10:00:00", "lastActiveAt": "2026-06-02T12:00:00",
    "status": "active"
  }],
  "total": 5, "page": 1, "pageSize": 20
}
```

### 4.3 会话详情（含消息与配额）
**GET** `/api/v1/sessions/{id}`　`@Permission(USER)`
- 仅本人 active 会话；非本人 40301；不存在 40402。
- 响应 `data`：
```json
{
  "session": {
    "sessionId": 1001, "title": "...", "mode": "single",
    "philosopher": {"id":1,"slug":"socrates","nameZh":"苏格拉底","avatarUrl":"...","welcomeMessage":"..."},
    "topic": {"id":1,"slug":"free-will","title":"..."},
    "isPinned": false, "status": "active", "lastActiveAt": "..."
  },
  "messages": [{
    "id": 5001, "role": "user", "content": "什么是知识？",
    "status": "completed", "createdAt": "..."
  },{
    "id": 5002, "role": "assistant", "content": "我以为...",
    "status": "completed", "suggestions": ["...","..."],
    "promptVersion": "2026-06-02", "modelName": "hunyuan-turbos-latest",
    "parentMessageId": 5001, "createdAt": "..."
  }],
  "quota": {"used": 3, "limit": 30, "remaining": 27}
}
```

### 4.4 更新会话（重命名/置顶）
**PATCH** `/api/v1/sessions/{id}`　`@Permission(USER)`
- Body（字段可选其一或都传）：
```json
{ "title": "新的标题", "isPinned": true }
```
- 校验：title 去首尾空格后 1–40 字（`chat.session.title.max_chars`），空/超长 40001(E019)。
- 响应 `data`：更新后 session 摘要对象（同 4.2 list 元素）。

### 4.5 删除会话（软删除）
**DELETE** `/api/v1/sessions/{id}`　`@Permission(USER)`
- 写 `deleted_at` + `status=deleted`，默认列表不可见（E020 取消则不调用本接口）。
- 响应 `data`：`{ "sessionId": 1001, "deletedAt": "2026-06-02T13:00:00" }`

---

## 五、对话接口（需登录）

### 5.1 流式对话 ★SSE
**POST** `/api/v1/chat/stream`　`@Permission(USER)`
- Content-Type：`application/json`；响应 Content-Type：`text/event-stream; charset=utf-8`。
- Body：
```json
{ "sessionId": 1001, "content": "什么是自由意志？", "clientMessageId": "c-uuid-123" }
```
- 前置校验顺序（任一失败返回普通 JSON 错误，不进入 SSE）：
  1. 会话存在(40402)/归属(40301)
  2. content 非空(40003)、≤max_chars(40002)
  3. 配额未达上限(42901)
- 通过校验后返回 SSE 事件流（见 §六）。
- `clientMessageId`：前端生成，幂等键，重复发送同 id 在 `chat:idem` TTL 内不重复计数。

### 5.2 中断生成
**POST** `/api/v1/chat/stop`　`@Permission(USER)`
- Body：`{ "sessionId": 1001, "messageId": 5002 }`
- 行为：写 Redis `sse:stop:{sessionId}:{messageId}`；编排循环检测后关闭流，消息标记 `interrupted`（已生成部分内容保留）。
- 响应 `data`：`{ "messageId": 5002, "status": "interrupted" }`

### 5.3 重新回答
**POST** `/api/v1/chat/regenerate`　`@Permission(USER)`
- Body：`{ "sessionId": 1001, "assistantMessageId": 5002 }`
- 约束：仅允许最后一条 assistant 消息；旧消息标记 `superseded`；**不新增 user message**，新 assistant 关联原 user message（`regenerated_from_id=5002`，`parent_message_id` = 原 user id）。
- 是否计入配额：重答**计入**每日次数（与首次发送一致；如需不计入由 `chat.regenerate.count_quota` 配置，默认 true）。
- 返回：同 §5.1 的 SSE 事件流。

---

## 六、SSE 协议（裁决基线，前后端严格遵守）

### 6.1 传输
- 后端 Spring MVC `SseEmitter`，每个事件按 SSE 规范输出：
```
event: <eventType>
data: <json>

```
- 前端用 `fetch` + `ReadableStream`（携带 `authorization` Header），按 `\n\n` 分包解析。
- 首个响应头若含 `authorization`（续期 token），前端必须回写 localStorage。

### 6.2 事件类型与字段
| event | 时机 | data 结构 |
|---|---|---|
| `message_start` | 用户消息落库后、首 token 前 | `{"userMessageId":5001,"assistantMessageId":5002,"sessionId":1001,"promptVersion":"2026-06-02","modelName":"hunyuan-turbos-latest"}` |
| `delta` | 每个/每批 token | `{"messageId":5002,"content":"我以为"}` （增量片段，前端累加） |
| `suggestions` | 正文完成后 | `{"messageId":5002,"suggestions":["问题1","问题2","问题3"]}`（2~3条） |
| `message_end` | assistant 完成 | `{"messageId":5002,"status":"completed","latencyFirstTokenMs":850,"latencyTotalMs":4200,"quota":{"used":4,"limit":30,"remaining":26}}` |
| `error` | 模型超时/失败/越界兜底失败 | `{"messageId":5002,"code":50001,"message":"哲学家正在沉思，请稍后重试","status":"failed"}` |
| `done` | 流结束（成功或失败后都发） | `{"messageId":5002}` |

### 6.3 状态机与场景
- **正常**：`message_start` → 多个 `delta` → `suggestions` → `message_end(completed)` → `done`。
- **首字慢(E007)**：`message_start` 后若 > `first_token_sla_ms` 仍无 `delta`，前端保持"正在思考"，**不报错**；直到 `delta` 或 `model_timeout_ms` 触发 `error`。
- **模型超时(E008)/失败(E009)**：发 `error(50001/50002, status:failed)` → `done`；assistant 消息 `status=failed`，**不计入上下文**，前端展示可重试占位。该次**不计入配额**（消息 `is_counted_quota=false`，已 INCR 的需回滚 DECR）。
- **用户中断(E011)**：`/chat/stop` → 后端发 `message_end(status:interrupted)` → `done`；保留 partial 内容，消息 `interrupted`。
- **网络中断(E010)**：前端流读取异常 → 标记本地 `interrupted`，提供"重新回答"；后端检测连接断开同样标记 interrupted。
- **角色越界(E012)**：后端内部重试，对前端无感；兜底失败时正文替换为兜底文案，`message_end(completed)` 携带 `ext.roleguard=true`（前端可忽略）。

### 6.4 计费与配额时序
- INCR 在 §5.1 校验通过、落 user message 时执行（保证达限拦截）。
- 若最终 `failed`（非用户中断），后端 DECR 回滚并置 `is_counted_quota=false`。
- 用户主动中断**计入**配额（已消耗模型资源）。

---

## 七、健康检查
**GET** `/api/v1/health`　`@Permission(NO)` → `{ "status": "UP", "time": 1735660800000 }`

---

## 八、TypeScript 类型定义（供前端 `src/api/types.ts`）

```typescript
// 统一响应
export interface ApiResult<T = unknown> {
  code: number;
  message: string;
  data: T;
  timestamp: number;
}

export interface Page<T> {
  list: T[];
  total: number;
  page: number;
  pageSize: number;
}

// 流派
export interface SchoolBrief { slug: string; nameZh: string; nameEn?: string }

// 哲学家
export interface PhilosopherCard {
  id: number; code: string; slug: string;
  nameZh: string; nameEn: string; originalName?: string;
  avatarUrl: string; avatarAlt?: string;
  birthDeath: string; countryRegion: string; era: string;
  oneLiner: string; schools: SchoolBrief[]; thoughtTags: string[];
  sortWeight: number;
}
export interface Quote { content: string; source?: string }
export interface SeoMeta { title: string; description: string; ogImageUrl?: string; canonical?: string }
export interface PhilosopherDetail extends PhilosopherCard {
  bio: string; works: string[]; quotes: Quote[];
  recommendedTopics: { slug: string; title: string }[];
  seo: SeoMeta; jsonLd: Record<string, unknown>;
}

// 议题
export interface TopicCard {
  id: number; code: string; slug: string;
  title: string; intro: string;
  schools: SchoolBrief[];
  recommendedPhilosophers: { slug: string; nameZh: string }[];
  seoKeywords: string[]; sortWeight: number;
}
export interface TopicDetail {
  id: number; code: string; slug: string;
  title: string; intro: string; body: string; bodyOutline: string[];
  schools: SchoolBrief[];
  recommendedPhilosophers: { id: number; slug: string; nameZh: string; avatarUrl: string; oneLiner: string }[];
  seoKeywords: string[];
  relatedTopics: { slug: string; title: string }[];
  seo: SeoMeta; jsonLd: Record<string, unknown>;
}

// 配额
export interface Quota { used: number; limit: number; remaining: number }

// 消息状态
export type MessageStatus = 'pending' | 'streaming' | 'completed' | 'failed' | 'interrupted' | 'superseded';
export type MessageRole = 'user' | 'assistant' | 'system';

export interface ChatMessage {
  id: number; role: MessageRole; content: string; status: MessageStatus;
  suggestions?: string[]; promptVersion?: string; modelName?: string;
  parentMessageId?: number; regeneratedFromId?: number; createdAt: string;
}

// 会话
export interface SessionBrief {
  sessionId: number; title: string;
  philosopher: { slug: string; nameZh: string; avatarUrl: string };
  topic?: { slug: string; title: string };
  lastMessagePreview?: string; messageCount: number;
  isPinned: boolean; pinnedAt?: string; lastActiveAt: string; status: string;
}
export interface CreateSessionResp {
  sessionId: number; title: string;
  philosopher: { id: number; slug: string; nameZh: string; avatarUrl: string };
  topic?: { id: number; slug: string; title: string };
  welcomeMessage: string; suggestions: string[]; quota: Quota;
}
export interface SessionDetail {
  session: {
    sessionId: number; title: string; mode: string;
    philosopher: { id: number; slug: string; nameZh: string; avatarUrl: string; welcomeMessage: string };
    topic?: { id: number; slug: string; title: string };
    isPinned: boolean; status: string; lastActiveAt: string;
  };
  messages: ChatMessage[];
  quota: Quota;
}

// SSE 事件
export type SseEventType = 'message_start' | 'delta' | 'suggestions' | 'message_end' | 'error' | 'done';
export interface SseMessageStart { userMessageId: number; assistantMessageId: number; sessionId: number; promptVersion: string; modelName: string }
export interface SseDelta { messageId: number; content: string }
export interface SseSuggestions { messageId: number; suggestions: string[] }
export interface SseMessageEnd { messageId: number; status: MessageStatus; latencyFirstTokenMs?: number; latencyTotalMs?: number; quota?: Quota }
export interface SseError { messageId: number; code: number; message: string; status: 'failed' }
export interface SseDone { messageId: number }

// 请求体
export interface CreateSessionReq { philosopherId: number; topicId?: number | null; mode?: 'single' }
export interface UpdateSessionReq { title?: string; isPinned?: boolean }
export interface ChatStreamReq { sessionId: number; content: string; clientMessageId: string }
export interface ChatStopReq { sessionId: number; messageId: number }
export interface ChatRegenerateReq { sessionId: number; assistantMessageId: number }

// 前端配置（动态键，宽松类型）
export type FrontendConfig = Record<string, string | number | boolean | string[] | number[]>;
```

---

## 附录 A：接口清单速查

| # | API | 方法 | 权限 | REQ |
|---|---|---|---|---|
| 1 | /config/frontend | GET | NO | REQ-040 |
| 2 | /philosophers | GET | NO | REQ-006/007 |
| 3 | /philosophers/{slug} | GET | NO | REQ-008/004 |
| 4 | /topics | GET | NO | REQ-010 |
| 5 | /topics/{slug} | GET | NO | REQ-011/004 |
| 6 | /schools | GET | NO | REQ-039 |
| 7 | /schools/{slug} | GET | NO | REQ-039 |
| 8 | /sessions | POST | USER | REQ-016/017 |
| 9 | /sessions | GET | USER | REQ-029/034 |
| 10 | /sessions/{id} | GET | USER | REQ-030 |
| 11 | /sessions/{id} | PATCH | USER | REQ-031/032 |
| 12 | /sessions/{id} | DELETE | USER | REQ-033 |
| 13 | /chat/stream | POST(SSE) | USER | REQ-021/025 |
| 14 | /chat/stop | POST | USER | REQ-026 |
| 15 | /chat/regenerate | POST | USER | REQ-027 |
| 16 | /health | GET | NO | - |

## 附录 B：sys_config 初始化 INSERT（后端 seed 参考）
> 完整键值见 architecture.md §5.4 表。后端按该表生成 `INSERT INTO sys_config(config_group,config_key,config_value,value_type,is_frontend) VALUES ...`。

---

*接口契约 v1.0 | @架构师 | 与 architecture.md v1.0 同步*
