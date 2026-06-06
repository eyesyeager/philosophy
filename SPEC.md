# 耶瞳哲域 SPEC - 需求规格简化版

**版本**：V1.0  
**创建日期**：2026-06-02  
**审核状态**：☑草稿 □待审核 □已通过  
**完整 PRD**：`docs/prd.md`  
**功能清单**：`docs/requirements.md`

---

## 1. 产品定位
耶瞳哲域是一款 AI 哲学家对话平台。用户可浏览哲学家与议题，并在登录后与指定哲学家进行单人 SSE 流式对话，获得可追问、可复盘、风格鲜明的哲学思辨体验。

## 2. 已确认技术与业务决策
- 前端：Vite + Vue3 SPA + vite-ssg；公开页构建期预渲染。
- 对话页：纯 CSR，`noindex`。
- 模型：混元默认系列模型，具体模型名由配置决定。
- 存储：MySQL 存哲学家、议题、会话、消息等数据。
- Redis：每日 30 次风控、上下文摘要缓存。
- 权限：接入 eyesUser SSO；`clientId=659812`，`appId=philosophy`。
- 游客：只能浏览首页、哲学家详情、议题详情；不可对话。
- 登录用户：每日 30 次对话上限。

## 3. V1.0 范围
### 必做
1. 首页、哲学家列表/详情、议题列表/详情。
2. 恰好 48 位哲学家。
3. 24 个议题。
4. eyesUser 登录、token 保存/清理/续期、鉴权错误重登。
5. 单哲学家对话：创建会话、SSE 流式回答、追问气泡、中断、重新回答。
6. 会话管理：列表、继续、重命名、置顶、软删除、搜索。
7. SEO：sitemap、robots、canonical、JSON-LD、公开页预渲染。
8. `sys_config`：每日上限、上下文轮次、输入上限、文案、枚举、模型、Prompt 版本。

### 二期仅预留
双哲学家辩论、笔记/收藏、今日金句、分享卡片。

### 明确不做
支付/会员、原生 App、用户社交、UGC 自定义哲学家、管理后台。

## 4. 哲学家清单
| ID | 中文名 | slug | 流派 |
|---|---|---|---|
| PHI-001 | 苏格拉底 | socrates | 古希腊哲学、伦理学、辩证法 |
| PHI-002 | 柏拉图 | plato | 理念论、政治哲学 |
| PHI-003 | 亚里士多德 | aristotle | 目的论、德性伦理学、逻辑学 |
| PHI-004 | 康德 | immanuel-kant | 德国古典、先验哲学、义务论 |
| PHI-005 | 黑格尔 | georg-wilhelm-friedrich-hegel | 绝对唯心主义、辩证法 |
| PHI-006 | 尼采 | friedrich-nietzsche | 生命哲学、现代性批判 |
| PHI-007 | 萨特 | jean-paul-sartre | 存在主义、现象学 |
| PHI-008 | 加缪 | albert-camus | 荒诞哲学、人道主义 |
| PHI-009 | 维特根斯坦 | ludwig-wittgenstein | 分析哲学、语言哲学 |
| PHI-010 | 孔子 | confucius | 儒家、伦理政治哲学 |
| PHI-011 | 老子 | laozi | 道家、形上哲学 |
| PHI-012 | 王阳明 | wang-yangming | 心学、儒家、实践哲学 |
| PHI-013 | 赫拉克利特 | heraclitus | 前苏格拉底、万物流变 |
| PHI-014 | 巴门尼德 | parmenides | 前苏格拉底、存在论 |
| PHI-015 | 伊壁鸠鲁 | epicurus | 希腊化、快乐主义 |
| PHI-016 | 塞涅卡 | seneca | 斯多葛学派、内心自由 |
| PHI-017 | 马可·奥勒留 | marcus-aurelius | 斯多葛学派、帝王哲学 |
| PHI-018 | 奥古斯丁 | augustine-of-hippo | 教父哲学、原罪与恩典 |
| PHI-019 | 托马斯·阿奎那 | thomas-aquinas | 经院哲学、理性与信仰 |
| PHI-020 | 笛卡尔 | rene-descartes | 唯理论、我思故我在 |
| PHI-021 | 斯宾诺莎 | baruch-spinoza | 唯理论、泛神论 |
| PHI-022 | 莱布尼茨 | gottfried-wilhelm-leibniz | 唯理论、单子论 |
| PHI-023 | 培根 | francis-bacon | 经验论、归纳法 |
| PHI-024 | 洛克 | john-locke | 经验论、自由主义 |
| PHI-025 | 休谟 | david-hume | 经验论、怀疑论 |
| PHI-026 | 霍布斯 | thomas-hobbes | 政治哲学、社会契约 |
| PHI-027 | 卢梭 | jean-jacques-rousseau | 社会契约、文明批判 |
| PHI-028 | 边沁 | jeremy-bentham | 功利主义、法律改革 |
| PHI-029 | 密尔 | john-stuart-mill | 功利主义、自由论 |
| PHI-030 | 胡塞尔 | edmund-husserl | 现象学、意向性 |
| PHI-031 | 海德格尔 | martin-heidegger | 现象学、存在论 |
| PHI-032 | 波伏娃 | simone-de-beauvoir | 存在主义、女性主义 |
| PHI-033 | 福柯 | michel-foucault | 后现代、权力分析 |
| PHI-034 | 德里达 | jacques-derrida | 解构主义、延异 |
| PHI-035 | 杜威 | john-dewey | 实用主义、教育哲学 |
| PHI-036 | 波普尔 | karl-popper | 科学哲学、开放社会 |
| PHI-037 | 庄子 | zhuangzi | 道家、逍遥齐物 |
| PHI-038 | 墨子 | mozi | 墨家、兼爱非攻 |
| PHI-039 | 荀子 | xunzi | 儒家、性恶论 |
| PHI-040 | 韩非子 | han-feizi | 法家、法术势 |
| PHI-041 | 孙子 | sun-tzu | 兵家、战略哲学 |
| PHI-042 | 朱熹 | zhu-xi | 理学、格物穷理 |
| PHI-043 | 慧能 | huineng | 禅宗、顿悟 |
| PHI-044 | 鲁迅 | lu-xun | 近现代、国民性批判 |
| PHI-045 | 西田几多郎 | kitaro-nishida | 京都学派、绝对无 |
| PHI-046 | 商羯罗 | adi-shankara | 印度哲学、吠檀多不二论 |
| PHI-047 | 佛陀 | buddha | 佛教哲学、四圣谛 |
| PHI-048 | 阿维森纳 | avicenna | 伊斯兰哲学、存在本质 |

每位哲学家必须具备：中文名、英文名/原名、slug、生卒年、国别、流派、一句话简介、200–500 字详细简介、代表著作≥1、思想标签3–8、经典语录≥3、推荐议题3–5、persona、system_prompt、prompt_version、SEO 字段。

## 5. 议题清单
V1.0 固定 24 个议题：自由意志是否存在、什么是美好生活、死亡的意义是什么、技术是否让人异化、个人与集体如何平衡、知识的边界在哪里、什么是正义、人生意义从何而来、道德来自理性还是情感、爱情是什么、痛苦是否有价值、AI 能真正理解人类吗、人应当如何面对孤独、欲望越少越自由吗、语言如何塑造世界、传统在现代还有价值吗、教育的目的是什么、历史有进步方向吗、人为什么需要共同体、何为真实的自我、国家与法律为何有正当性、艺术为什么打动人、无为是否等于躺平、人能否摆脱他人的目光。

每个议题必须具备：标题、slug、一句话引子、正文结构、正式正文≥600字、关联流派、推荐哲学家恰好3位、SEO 关键词、opening_prompt_template。

## 6. 核心数据对象
### philosopher
必含：id、code、slug、name_zh、name_en、original_name、avatar_url、birth_death、country_region、era、school_ids、one_liner、bio、works、thought_tags、quotes、recommended_topic_ids、persona、system_prompt、prompt_version、welcome_message、status、sort_weight、seo_title、seo_description、ext、created_at、updated_at、deleted_at。

### topic
必含：id、code、slug、title、intro、body、body_outline、school_ids、recommended_philosopher_ids、seo_keywords、related_topic_ids、opening_prompt_template、status、sort_weight、seo_title、seo_description、created_at、updated_at、deleted_at。

### session
必含：id、user_id、mode、philosopher_id、secondary_philosopher_id（二期预留）、topic_id、title、summary、context_summary、last_message_preview、message_count、user_message_count、is_pinned、pinned_at、status、last_active_at、ext、created_at、updated_at、deleted_at。

### message
必含：id、session_id、user_id、philosopher_id、role、content、status、parent_message_id、regenerated_from_id、topic_id、prompt_version、model_name、latency_first_token_ms、latency_total_ms、suggestions、error_code、error_message、is_counted_quota、created_at、updated_at、deleted_at。

### school
必含：id、code、slug、name_zh、name_en、description、era、region、philosopher_count、topic_count、sort_weight、status、seo_title、seo_description、created_at、updated_at、deleted_at。

## 7. 核心流程
### 7.1 登录
游客触发对话能力 → 跳转 `https://user.eyescode.top/OAuth2?clientId=659812&redirectUrl=当前页` → 回跳携带 `authorization` → 前端写 localStorage → `history.replaceState` 清理 URL → 后续请求 Header 携带 `authorization`。响应 Header 若有新 `authorization`，必须回写。code 20000~20005 清 token 并重登。

### 7.2 哲学家对话
哲学家详情 → 登录校验 → `POST /api/v1/sessions` 创建 `mode=single` 会话 → 进入 `/chat/{sessionId}` → 展示欢迎语和 3 个建议追问 → 用户输入≤500字 → 建立 SSE → assistant 流式输出 → 完成后保存消息并生成 2–3 个追问。

### 7.3 议题对话
议题详情 → 选择 3 位推荐哲学家之一 → 登录校验 → 创建带 `topicId` 的 session → 注入议题 opening context → 进入对话页。

### 7.4 会话管理
登录用户查看会话列表 → 置顶优先、更新时间倒序 → 可继续、重命名（1–40字）、置顶/取消、软删除（写 `deleted_at`）、搜索标题与消息内容。

## 8. 配置项
必须进入 `sys_config`，禁止写死：
- `chat.daily_limit.per_user=30`
- `chat.daily_limit.timezone=Asia/Shanghai`
- `chat.context.recent_rounds=5`
- `chat.input.max_chars=500`
- `chat.sse.first_token_sla_ms=2000`
- `chat.sse.model_timeout_ms=30000`
- `chat.suggestions.count_min=2`
- `chat.suggestions.count_max=3`
- `chat.session.title.max_chars=40`
- `chat.session.title.default_user_msg_chars=20`
- `chat.session.soft_delete_retention_days=30`
- `chat.model.default_provider=hunyuan`
- `chat.model.default_name`
- `prompt.default_version=2026-06-02`
- `auth.client_id=659812`
- `auth.app_id=philosophy`
- `auth.sso_url=https://user.eyescode.top`
- `auth.header_name=authorization`
- `auth.error_codes.relogin=[20000,20001,20002,20003,20004,20005]`
- `seo.robots.disallow=[/chat/*,/me,/api/*]`
- 业务文案、枚举、内容状态、消息状态。

## 9. 接口概要
| API | 方法 | 权限 | 用途 |
|---|---|---|---|
| `/api/v1/philosophers` | GET | NO | 哲学家列表 |
| `/api/v1/philosophers/{slug}` | GET | NO | 哲学家详情 |
| `/api/v1/topics` | GET | NO | 议题列表 |
| `/api/v1/topics/{slug}` | GET | NO | 议题详情 |
| `/api/v1/sessions` | POST | USER | 创建会话 |
| `/api/v1/sessions` | GET | USER | 会话列表/搜索 |
| `/api/v1/sessions/{id}` | GET | USER | 会话详情与消息 |
| `/api/v1/sessions/{id}` | PATCH | USER | 重命名/置顶 |
| `/api/v1/sessions/{id}` | DELETE | USER | 软删除 |
| `/api/v1/chat/stream` | POST 或 GET+SSE | USER | 流式对话 |
| `/api/v1/chat/stop` | POST | USER | 中断生成 |
| `/api/v1/chat/regenerate` | POST | USER | 重新回答 |
| `/api/v1/config/public` | GET | NO | 公开配置 |

## 10. 异常场景
必须覆盖：未登录访问受限、token 失效 20000~20005、每日上限、输入超长/空输入、模型首字慢、模型超时、模型失败、SSE 网络中断、用户主动中断、角色越界、会话不存在、会话不归属当前用户、哲学家/议题下架、空数据、搜索无结果、重命名非法、配置缺失、localStorage 不可用、网络断开。

## 11. 量化验收
- 48 位哲学家全部字段完整。
- 24 个议题全部字段完整，正式正文≥600字。
- 游客不可对话，登录用户可对话。
- 登录用户每日 30 次上限准确生效。
- SSE 首字 P95≤2s。
- 从首页到首次完整回答≤3分钟。
- 对话输入≤500字。
- 最近 5 轮上下文，超出摘要。
- 会话管理全部功能可用。
- 测试用例不少于 158 条：正常 92，异常 66。

## 12. 架构师下一步需裁决
1. SSE 具体协议、事件字段、重连和幂等策略。
2. Prompt 模板、Prompt 版本化表结构与消息追踪方式。
3. MySQL schema、索引、全文搜索方案。
4. Redis key 设计：每日限额、上下文摘要缓存、锁与过期策略。
5. 混元模型 OpenAI 兼容流式转发封装。
6. vite-ssg 预渲染数据注入、sitemap 构建时机与内容上下架刷新策略。
