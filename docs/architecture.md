# 耶瞳哲域 - 技术架构文档（Architecture）

**版本**：v1.0
**创建日期**：2026-06-02
**负责人**：@架构师
**输入依据**：`docs/prd.md` v1.0、`docs/requirements.md` v1.0、`SPEC.md`、`耶瞳用户中心接入文档.md`、`运维信息.md`、`团队协作基础框架.md` v3.0
**配套文档**：`docs/api-spec.md`（接口契约唯一基线，与本文档同步发布 v1.0）

> 本文档是「耶瞳哲域」V1.0 的技术权威基线。任何与本文档冲突的实现都视为不合规。
> 接口细节以 `docs/api-spec.md` 为准；本文档负责整体架构、技术决策、数据模型、关键机制。

---

## 〇、TL;DR（关键结论速览）

| 维度 | 结论 |
|---|---|
| 前端 | Vue3 + TS + Pinia + Vite + vite-ssg；公开页构建期预渲染，`/chat/:id` 纯 CSR + noindex |
| 后端 | Java 17 + Spring Boot 3 单体；eyesAuth-spring-boot-starter **1.1.0**；SSE 用 `SseEmitter` |
| 数据库 | MySQL 8.0（**当前库为空，需后端按本文 DDL 建表**）；14 张业务表 + `sys_config` |
| 缓存 | Redis 8.6.3：每日风控计数、上下文摘要、配置缓存、SSE 中断信号 |
| AI | 混元 OpenAI 兼容接口，默认模型 `hunyuan-turbos-latest`，后端流式转发 |
| 鉴权 | eyesUser SSO，`clientId=659812`，`appId=philosophy`，`auth-type=1`（单 token 续期） |
| 反硬编码 | 业务参数全部入 `sys_config` + `ConfigService`（Redis 缓存 + 刷新）；前端 `GET /api/v1/config/frontend` 拉取 |
| SEO | vite-ssg 预渲染 5 类公开路由 + 构建期生成 sitemap/robots + 运行时注入 JSON-LD |

---

## 一、项目概述

- **项目名称**：耶瞳哲域（AI 哲学家对话平台）
- **项目目标**：游客可浏览（SEO 承接长尾）、登录用户可与 12 位哲学家进行单人 SSE 流式对话（每日 30 次），并管理历史会话。
- **质量要求**：SSE 首字 P95 ≤2s；公开页首屏可交互 P95 ≤2s；每日上限准确率 100%；异常场景 100% 覆盖。

---

## 二、技术选型

| 层次 | 技术选择 | 选择理由 | 备选 |
|---|---|---|---|
| 前端框架 | Vue3 + TypeScript | 已锁定；组合式 API + TS 类型安全 | 无 |
| 状态管理 | Pinia | Vue3 官方推荐，轻量、TS 友好 | 无 |
| 构建 | Vite 5 + vite-ssg | 静态预渲染承接 SEO，产物纯 html/css/js | Nuxt（过重，且需 Node 运行时，违背静态部署） |
| 路由 | vue-router 4 | 与 vite-ssg 集成成熟 | 无 |
| HTTP | axios | 拦截器满足 SSO token 注入/续期/重登 | fetch（需自行封装拦截器） |
| 样式 | TailwindCSS 3.4.17 | 与 Vue3 官方指南版本对齐，原子化，主题 Token 易维护 | 无 |
| SSE 客户端 | 原生 `fetch` + `ReadableStream`（POST+SSE） | 需 POST body 传 content，原生 EventSource 不支持 POST | `@microsoft/fetch-event-source` |
| 后端框架 | Spring Boot 3 (JDK17) | 已锁定；单体服务，SSE 用 Spring MVC `SseEmitter` | 无 |
| ORM | Spring Data JPA + Hibernate | 已锁定；实体映射清晰，配合原生全文检索 | MyBatis |
| 鉴权 | eyesAuth-spring-boot-starter 1.1.0 | 官方接入，`@Permission` AOP，禁止自研认证 | 无 |
| AI SDK | OkHttp / WebClient 直连混元 OpenAI 兼容接口 | 流式转发可控，无需引入额外 LLM SDK | spring-ai（生态尚新，过重） |
| 数据库 | MySQL 8.0 | 已锁定；InnoDB + ngram 全文索引支持中文搜索 | 无 |
| 缓存 | Redis 8.6.3 + spring-boot-starter-data-redis | 已锁定；风控计数/摘要/配置缓存 | 无 |
| 对象存储 | 腾讯云 COS（cos_api-java SDK） | 已锁定；哲学家立绘/OG 图托管 | 无 |
| 部署 | 单一 Spring Boot Fat JAR + 前端静态资源（COS/Nginx） | 满足"部署尽量简单" | Docker（可选封装） |

---

## 三、系统架构

### 3.1 整体架构图

```
┌──────────────────────────────────────────────────────────────────────────┐
│  浏览器                                                                     │
│  ┌──────────────────────────┐   ┌────────────────────────────────────────┐ │
│  │ 公开页（vite-ssg 预渲染）  │   │ 受限页 /chat/:id（CSR + noindex）       │ │
│  │ / /philosophers /topics   │   │ Pinia(chat/session/user) + SSE 客户端   │ │
│  │ /topics/:slug /schools    │   │                                        │ │
│  └────────────┬─────────────┘   └────────────────┬───────────────────────┘ │
│               │     axios(request.ts 拦截器：注入/续期/重登 authorization)   │
└───────────────┼──────────────────────────────────┼─────────────────────────┘
                │ HTTPS REST                        │ HTTPS POST+SSE
┌───────────────┼──────────────────────────────────┼─────────────────────────┐
│  Spring Boot 3 单体服务（philosophy-backend）                               │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │ Controller 层：Philosopher/Topic/Session/Chat(SSE)/Config/Health      │  │
│  │   @Permission(NO/USER) ← eyesAuth-starter AOP 校验 token              │  │
│  ├─────────────────────────────────────────────────────────────────────┤  │
│  │ Service 层：内容服务 / 会话服务 / 对话编排(ChatOrchestrator) /         │  │
│  │            QuotaService(风控) / ConfigService(反硬编码) /              │  │
│  │            PromptService(版本化) / HunyuanClient(流式转发)             │  │
│  ├─────────────────────────────────────────────────────────────────────┤  │
│  │ Repository(JPA) │ GlobalExceptionHandler(EyesAuthException→200xx)     │  │
│  └──────┬──────────────────────┬───────────────────┬────────────────────┘  │
│         │                      │                   │                        │
└─────────┼──────────────────────┼───────────────────┼────────────────────────┘
          │ JDBC                 │                   │ Thrift 校验
   ┌──────▼──────┐      ┌────────▼────────┐    ┌─────▼──────┐   ┌──────────────┐
   │ MySQL 8.0   │      │ Redis 8.6.3     │    │ eyesUser   │   │ 混元 OpenAI  │
   │ 14 表+config│      │ 风控/摘要/配置  │    │ SSO(Thrift)│   │ 兼容流式接口  │
   └─────────────┘      └─────────────────┘    └────────────┘   └──────────────┘
                                                  腾讯云 COS（立绘/OG 图）
```

### 3.2 模块职责边界

| 模块 | 职责 | 关键类 |
|---|---|---|
| 内容服务 | 哲学家/议题/流派的列表、筛选、详情、JSON-LD 组装 | `PhilosopherService` `TopicService` `SchoolService` |
| 会话服务 | 会话 CRUD、置顶、重命名、软删除、搜索、列表排序 | `SessionService` |
| 对话编排 | 输入校验→风控→建消息→拼上下文→调混元→流式回写→落库→生成追问 | `ChatOrchestrator` |
| 风控服务 | 每日 30 次计数（Redis）、达限拦截、跨日重置 | `QuotaService` |
| 配置服务 | `sys_config` 读取、Redis 缓存、刷新、前端配置下发、缺失降级 | `ConfigService` |
| Prompt 服务 | persona+system_prompt+prompt_version 组装、版本追踪 | `PromptService` |
| AI 适配 | 混元 OpenAI 兼容流式转发、超时、角色越界过滤/重试 | `HunyuanClient` `RoleGuard` |
| 鉴权 | `@Permission` AOP + `UserInfoHolder.getUid()`；不自研 | eyesAuth-starter |

### 3.3 数据流（哲学家对话主链路）

```
前端 POST /api/v1/chat/stream {sessionId,content,clientMessageId}
  → @Permission(USER) 校验 token，取 uid
  → SessionService 校验会话归属(E014)/存在(E013)
  → ChatOrchestrator:
      1. 输入校验：非空、≤chat.input.max_chars(E005/E006)
      2. QuotaService.tryConsume(uid)：Redis INCR，≥daily_limit 则拒(E004)
      3. 持久化 user message (status=completed, is_counted_quota=true)
      4. 组装上下文：最近 chat.context.recent_rounds 轮 + context_summary
      5. PromptService 取 system_prompt + prompt_version
      6. HunyuanClient.streamChat() → 逐 token 经 SseEmitter 下发 delta
      7. RoleGuard 检测角色越界(E012)：命中→重试一次→仍失败→兜底文案
      8. 完成：落库 assistant message(completed)，统计 latency_first_token_ms
      9. 生成 2~3 条追问 → suggestions 事件
      10. 更新 session(message_count/last_active_at/last_message_preview)
      11. 异步：超出 recent_rounds 时刷新 context_summary 缓存
  → done 事件 / error 事件(E008/E009)
```

---

## 四、目录结构

```
philosophy/
├── backend/                                   # Spring Boot 3 单体
│   ├── pom.xml
│   ├── src/main/java/top/eyescode/philosophy/
│   │   ├── PhilosophyApplication.java
│   │   ├── controller/      # Health/Config/Philosopher/Topic/Session/Chat
│   │   ├── service/         # 业务服务 + impl
│   │   ├── repository/      # JPA Repository
│   │   ├── model/           # @Entity 实体
│   │   ├── dto/             # 请求/响应 DTO
│   │   ├── config/          # Web/Redis/Cors/Hunyuan/Cos 配置 + ConfigService
│   │   ├── prompt/          # PromptService / RoleGuard
│   │   ├── common/          # Result / ResultCode / 分页
│   │   └── exception/       # BizException / GlobalExceptionHandler
│   └── src/main/resources/
│       ├── application.yml             # 仅基础设施引用 env
│       └── application-example.yml     # 占位模板（提交仓库）
│
├── frontend/                                  # Vite + Vue3 + TS
│   ├── package.json  vite.config.ts  tsconfig.json  tailwind.config.js
│   ├── index.html
│   └── src/
│       ├── main.ts                     # createApp / ViteSSG 入口
│       ├── App.vue
│       ├── api/            # philosopher/topic/session/chat/config + types.ts
│       ├── components/     # 公共组件占位
│       ├── views/          # Home/Philosophers/PhilosopherDetail/Topics/TopicDetail/Schools/Chat/Me/NotFound
│       ├── stores/         # user/config/session/chat (Pinia)
│       ├── router/         # index.ts 全部路由占位 + noindex meta
│       ├── composables/    # useSSE / useAuth
│       ├── utils/          # request.ts(SSO 拦截器) / sse.ts / auth.ts
│       └── styles/         # tailwind.css + tokens.css
│
├── docs/
│   ├── prd.md  requirements.md  architecture.md(本文)  api-spec.md
│
├── .env.example
└── README.md
```

---

## 五、数据模型

### 5.1 现有 schema 核对结果（强制动作产出）

> 使用 mysql MCP（`SHOW TABLES` / `information_schema.TABLES` / `get_schema_info`）对 `philosophy` 库实测：

| 核对项 | 实测结果 |
|---|---|
| `SHOW TABLES` | 仅返回表头 `Tables_in_philosophy`，**无任何表行** |
| `SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA=DATABASE()` | **`0`** |
| `get_schema_info`（整库） | `No results returned` |

**结论**：`philosophy` 库当前**完全为空，不存在任何表**（与任务初始假设"已存在若干表"不符，以实测为准）。
因此**全部 14 张业务表 + `sys_config` 均需新建**。本文 §5.3 给出完整、可直接执行的建表 DDL，作为后端执行阶段权威基线。

> ⚠️ 协作纪律：本步骤**不执行任何建表/写数据**（遵守"不破坏性修改数据"）。建表动作由 @后端 在建设阶段执行（推荐 Flyway 迁移脚本 `V1__init_schema.sql`，内容即 §5.3）。

### 5.2 实体映射表（JPA Entity ↔ 表 ↔ PRD 字段）

| 表 | JPA 实体 | 对应 PRD | 关系 | 关键索引 |
|---|---|---|---|---|
| `school` | `School` | §5.5 | 被 philosopher/topic 多对多引用 | uk(slug), idx(status,sort_weight) |
| `philosopher` | `Philosopher` | §5.1 | 主体 | uk(code), uk(slug), idx(status,sort_weight), FULLTEXT(name_zh,name_en,original_name) |
| `philosopher_quote` | `PhilosopherQuote` | §5.1 quotes | N:1 philosopher | idx(philosopher_id,sort_order) |
| `philosopher_school` | `PhilosopherSchool` | §5.1 school_ids | N:M 关联表 | uk(philosopher_id,school_id) |
| `philosopher_recommended_topic` | `PhilosopherRecommendedTopic` | §5.1 recommended_topic_ids | N:M | uk(philosopher_id,topic_id) |
| `topic` | `Topic` | §5.2 | 主体 | uk(code), uk(slug), idx(status,sort_weight), FULLTEXT(title,intro) |
| `topic_school` | `TopicSchool` | §5.2 school_ids | N:M | uk(topic_id,school_id) |
| `topic_related` | `TopicRelated` | §5.2 related_topic_ids | 自关联 | uk(topic_id,related_topic_id) |
| `topic_recommended_philosopher` | `TopicRecommendedPhilosopher` | §5.2 recommended_philosopher_ids（恰好3位） | N:M | uk(topic_id,philosopher_id) |
| `session` | `ChatSession` | §5.3 | 用户会话 | idx(user_id,is_pinned,pinned_at,last_active_at), idx(user_id,status) |
| `session_participant` | `SessionParticipant` | 二期 debate 预留 | N:1 session | uk(session_id,philosopher_id) |
| `message` | `Message` | §5.4 | N:1 session | idx(session_id,created_at), FULLTEXT(content) |
| `daily_usage` | `DailyUsage` | §4 风控落库镜像 | 按 user+date | uk(user_id,usage_date) |
| `prompt_version` | `PromptVersion` | §5.1 prompt 版本化 | N:1 philosopher | uk(philosopher_id,version) |
| `sys_config` | `SysConfig` | §七 | 配置中心 | uk(config_group,config_key) |

> 说明：`session` 在 Java 中实体名为 `ChatSession`（避免与保留概念混淆），表名仍为 `session`，通过 `@Table(name="session")` 映射。

### 5.3 建表 DDL（后端执行阶段使用）

```sql
-- ============ 0. 系统配置（反硬编码核心） ============
CREATE TABLE `sys_config` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `config_group` VARCHAR(64) NOT NULL COMMENT '分组：chat/auth/seo/copy/enum/prompt',
  `config_key` VARCHAR(128) NOT NULL COMMENT '配置键',
  `config_value` TEXT NOT NULL COMMENT '配置值（支持 JSON）',
  `value_type` VARCHAR(16) NOT NULL DEFAULT 'STRING' COMMENT 'STRING/NUMBER/BOOLEAN/JSON',
  `description` VARCHAR(255) DEFAULT NULL,
  `is_frontend` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否下发前端',
  `sort_order` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_group_key` (`config_group`,`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统配置表';

-- ============ 1. 流派 ============
CREATE TABLE `school` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `code` VARCHAR(64) NOT NULL,
  `slug` VARCHAR(128) NOT NULL,
  `name_zh` VARCHAR(100) NOT NULL,
  `name_en` VARCHAR(150) NOT NULL,
  `description` VARCHAR(500) NOT NULL COMMENT '100-300字',
  `era` VARCHAR(50) DEFAULT NULL,
  `region` VARCHAR(50) DEFAULT NULL,
  `philosopher_count` INT NOT NULL DEFAULT 0,
  `topic_count` INT NOT NULL DEFAULT 0,
  `sort_weight` INT NOT NULL DEFAULT 0,
  `status` VARCHAR(16) NOT NULL DEFAULT 'published' COMMENT 'draft/published/offline',
  `seo_title` VARCHAR(150) DEFAULT NULL,
  `seo_description` VARCHAR(300) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  UNIQUE KEY `uk_school_code` (`code`),
  UNIQUE KEY `uk_school_slug` (`slug`),
  KEY `idx_school_status_sort` (`status`,`sort_weight`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='流派表';

-- ============ 2. 哲学家 ============
CREATE TABLE `philosopher` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `code` VARCHAR(32) NOT NULL COMMENT 'PHI-001',
  `slug` VARCHAR(128) NOT NULL,
  `name_zh` VARCHAR(100) NOT NULL,
  `name_en` VARCHAR(150) NOT NULL,
  `original_name` VARCHAR(150) DEFAULT NULL,
  `avatar_url` VARCHAR(500) NOT NULL,
  `avatar_alt` VARCHAR(80) DEFAULT NULL,
  `birth_death` VARCHAR(50) NOT NULL,
  `country_region` VARCHAR(80) NOT NULL,
  `era` VARCHAR(50) NOT NULL,
  `one_liner` VARCHAR(60) NOT NULL COMMENT '一句话简介≤30字（放宽到60字符）',
  `bio` TEXT NOT NULL COMMENT '200-500字',
  `works` JSON NOT NULL COMMENT '作品数组≥1',
  `thought_tags` JSON NOT NULL COMMENT '标签3-8',
  `persona` TEXT NOT NULL,
  `system_prompt` TEXT NOT NULL,
  `prompt_version` VARCHAR(32) NOT NULL,
  `welcome_message` TEXT NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'draft',
  `sort_weight` INT NOT NULL DEFAULT 0,
  `seo_title` VARCHAR(150) NOT NULL,
  `seo_description` VARCHAR(300) NOT NULL,
  `og_image_url` VARCHAR(500) DEFAULT NULL,
  `ext` JSON DEFAULT NULL COMMENT '预留付费等扩展',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  UNIQUE KEY `uk_phi_code` (`code`),
  UNIQUE KEY `uk_phi_slug` (`slug`),
  KEY `idx_phi_status_sort` (`status`,`sort_weight`),
  FULLTEXT KEY `ft_phi_name` (`name_zh`,`name_en`,`original_name`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='哲学家表';

-- ============ 3. 哲学家语录 ============
CREATE TABLE `philosopher_quote` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `philosopher_id` BIGINT NOT NULL,
  `content` VARCHAR(500) NOT NULL,
  `source` VARCHAR(150) DEFAULT NULL,
  `sort_order` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY `idx_quote_phi` (`philosopher_id`,`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='哲学家语录';

-- ============ 4. 哲学家-流派 ============
CREATE TABLE `philosopher_school` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `philosopher_id` BIGINT NOT NULL,
  `school_id` BIGINT NOT NULL,
  UNIQUE KEY `uk_phi_school` (`philosopher_id`,`school_id`),
  KEY `idx_ps_school` (`school_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='哲学家流派关联';

-- ============ 5. 哲学家-推荐议题 ============
CREATE TABLE `philosopher_recommended_topic` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `philosopher_id` BIGINT NOT NULL,
  `topic_id` BIGINT NOT NULL,
  `sort_order` INT NOT NULL DEFAULT 0,
  UNIQUE KEY `uk_phi_topic` (`philosopher_id`,`topic_id`),
  KEY `idx_prt_topic` (`topic_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='哲学家推荐议题';

-- ============ 6. 议题 ============
CREATE TABLE `topic` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `code` VARCHAR(32) NOT NULL COMMENT 'TOPIC-001',
  `slug` VARCHAR(128) NOT NULL,
  `title` VARCHAR(120) NOT NULL COMMENT '4-40字',
  `intro` VARCHAR(160) NOT NULL COMMENT '一句话引子≤80字',
  `body` MEDIUMTEXT NOT NULL COMMENT '正文≥600字',
  `body_outline` JSON NOT NULL COMMENT '结构≥5段',
  `seo_keywords` JSON NOT NULL COMMENT '关键词3-10',
  `opening_prompt_template` TEXT NOT NULL COMMENT '含 topic/philosopher 变量',
  `status` VARCHAR(16) NOT NULL DEFAULT 'draft',
  `sort_weight` INT NOT NULL DEFAULT 0,
  `seo_title` VARCHAR(150) NOT NULL,
  `seo_description` VARCHAR(300) NOT NULL,
  `og_image_url` VARCHAR(500) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  UNIQUE KEY `uk_topic_code` (`code`),
  UNIQUE KEY `uk_topic_slug` (`slug`),
  KEY `idx_topic_status_sort` (`status`,`sort_weight`),
  FULLTEXT KEY `ft_topic` (`title`,`intro`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='议题表';

-- ============ 7. 议题-流派 ============
CREATE TABLE `topic_school` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `topic_id` BIGINT NOT NULL,
  `school_id` BIGINT NOT NULL,
  UNIQUE KEY `uk_topic_school` (`topic_id`,`school_id`),
  KEY `idx_ts_school` (`school_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='议题流派关联';

-- ============ 8. 相关议题 ============
CREATE TABLE `topic_related` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `topic_id` BIGINT NOT NULL,
  `related_topic_id` BIGINT NOT NULL,
  `sort_order` INT NOT NULL DEFAULT 0,
  UNIQUE KEY `uk_topic_related` (`topic_id`,`related_topic_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='相关议题';

-- ============ 9. 议题-推荐哲学家（恰好3位） ============
CREATE TABLE `topic_recommended_philosopher` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `topic_id` BIGINT NOT NULL,
  `philosopher_id` BIGINT NOT NULL,
  `sort_order` INT NOT NULL DEFAULT 0,
  UNIQUE KEY `uk_topic_phi` (`topic_id`,`philosopher_id`),
  KEY `idx_trp_phi` (`philosopher_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='议题推荐哲学家';

-- ============ 10. 会话 ============
CREATE TABLE `session` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT 'eyesUser uid',
  `mode` VARCHAR(16) NOT NULL DEFAULT 'single' COMMENT 'single/debate(二期)',
  `philosopher_id` BIGINT NOT NULL,
  `secondary_philosopher_id` BIGINT DEFAULT NULL COMMENT '二期预留',
  `topic_id` BIGINT DEFAULT NULL,
  `title` VARCHAR(60) NOT NULL COMMENT '1-40字',
  `summary` TEXT DEFAULT NULL,
  `context_summary` TEXT DEFAULT NULL COMMENT '超出最近N轮的压缩摘要',
  `last_message_preview` VARCHAR(200) DEFAULT NULL,
  `message_count` INT NOT NULL DEFAULT 0,
  `user_message_count` INT NOT NULL DEFAULT 0,
  `is_pinned` TINYINT(1) NOT NULL DEFAULT 0,
  `pinned_at` DATETIME DEFAULT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'active' COMMENT 'active/deleted/archived',
  `last_active_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ext` JSON DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  KEY `idx_sess_user_list` (`user_id`,`status`,`is_pinned`,`pinned_at`,`last_active_at`),
  KEY `idx_sess_user_active` (`user_id`,`last_active_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话表';

-- ============ 11. 会话参与者（二期 debate 预留） ============
CREATE TABLE `session_participant` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `session_id` BIGINT NOT NULL,
  `philosopher_id` BIGINT NOT NULL,
  `role_in_session` VARCHAR(16) NOT NULL DEFAULT 'primary',
  `sort_order` INT NOT NULL DEFAULT 0,
  UNIQUE KEY `uk_sess_phi` (`session_id`,`philosopher_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话参与者(二期)';

-- ============ 12. 消息 ============
CREATE TABLE `message` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `session_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  `philosopher_id` BIGINT DEFAULT NULL COMMENT 'assistant 必填',
  `topic_id` BIGINT DEFAULT NULL,
  `role` VARCHAR(16) NOT NULL COMMENT 'user/assistant/system',
  `content` MEDIUMTEXT NOT NULL,
  `status` VARCHAR(16) NOT NULL DEFAULT 'completed' COMMENT 'pending/streaming/completed/failed/interrupted/superseded',
  `parent_message_id` BIGINT DEFAULT NULL,
  `regenerated_from_id` BIGINT DEFAULT NULL,
  `prompt_version` VARCHAR(32) DEFAULT NULL,
  `model_name` VARCHAR(64) DEFAULT NULL,
  `input_tokens` INT DEFAULT NULL,
  `output_tokens` INT DEFAULT NULL,
  `latency_first_token_ms` INT DEFAULT NULL,
  `latency_total_ms` INT DEFAULT NULL,
  `suggestions` JSON DEFAULT NULL COMMENT '2-3条追问',
  `error_code` VARCHAR(32) DEFAULT NULL,
  `error_message` VARCHAR(500) DEFAULT NULL,
  `is_counted_quota` TINYINT(1) NOT NULL DEFAULT 0,
  `client_message_id` VARCHAR(64) DEFAULT NULL COMMENT '前端幂等键',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted_at` DATETIME DEFAULT NULL,
  KEY `idx_msg_session` (`session_id`,`created_at`),
  KEY `idx_msg_client` (`session_id`,`client_message_id`),
  FULLTEXT KEY `ft_msg_content` (`content`) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息表';

-- ============ 13. 每日用量（风控落库镜像） ============
CREATE TABLE `daily_usage` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL,
  `usage_date` DATE NOT NULL COMMENT 'Asia/Shanghai 自然日',
  `used_count` INT NOT NULL DEFAULT 0,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_user_date` (`user_id`,`usage_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日用量';

-- ============ 14. Prompt 版本 ============
CREATE TABLE `prompt_version` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `philosopher_id` BIGINT NOT NULL,
  `version` VARCHAR(32) NOT NULL COMMENT '如 2026-06-02',
  `persona` TEXT NOT NULL,
  `system_prompt` TEXT NOT NULL,
  `welcome_message` TEXT DEFAULT NULL,
  `is_active` TINYINT(1) NOT NULL DEFAULT 1,
  `note` VARCHAR(255) DEFAULT NULL,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY `uk_phi_version` (`philosopher_id`,`version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Prompt版本表';
```

> **全文检索说明**：中文搜索使用 InnoDB `FULLTEXT ... WITH PARSER ngram`（MySQL 8.0 内置 ngram 分词器，默认 `ngram_token_size=2`）。哲学家搜索走 `name_*` 全文索引 + slug/流派 LIKE 补充；会话搜索 §九.4 详述。

### 5.4 sys_config 初始化数据（后端 seed）

> 见 `docs/api-spec.md` 附录 B 提供完整 INSERT 脚本；本文列出键与默认值映射（PRD §七）。`is_frontend=1` 的键会通过 `GET /api/v1/config/frontend` 下发。

| group | key | value | type | frontend |
|---|---|---|---|---|
| chat | daily_limit.per_user | 30 | NUMBER | 1 |
| chat | daily_limit.timezone | Asia/Shanghai | STRING | 0 |
| chat | context.recent_rounds | 5 | NUMBER | 0 |
| chat | input.max_chars | 500 | NUMBER | 1 |
| chat | sse.first_token_sla_ms | 2000 | NUMBER | 0 |
| chat | sse.model_timeout_ms | 30000 | NUMBER | 0 |
| chat | suggestions.count_min | 2 | NUMBER | 1 |
| chat | suggestions.count_max | 3 | NUMBER | 1 |
| chat | session.title.max_chars | 40 | NUMBER | 1 |
| chat | session.title.default_user_msg_chars | 20 | NUMBER | 0 |
| chat | session.soft_delete_retention_days | 30 | NUMBER | 0 |
| chat | model.default_provider | hunyuan | STRING | 0 |
| chat | model.default_name | hunyuan-turbos-latest | STRING | 0 |
| prompt | default_version | 2026-06-02 | STRING | 0 |
| auth | client_id | 659812 | STRING | 1 |
| auth | app_id | philosophy | STRING | 0 |
| auth | sso_url | https://user.eyescode.top | STRING | 1 |
| auth | header_name | authorization | STRING | 1 |
| auth | error_codes.relogin | [20000,20001,20002,20003,20004,20005] | JSON | 1 |
| seo | site_name | 耶瞳哲域 | STRING | 1 |
| seo | robots.disallow | ["/chat/*","/me","/api/*"] | JSON | 0 |
| copy | guest.chat_blocked | 登录后即可与哲学家对话 | STRING | 1 |
| copy | limit.reached | 今日对话次数已用完，请明天再来继续思考。 | STRING | 1 |
| enum | session.mode | ["single","debate"] | JSON | 1 |
| enum | message.status | ["pending","streaming","completed","failed","interrupted","superseded"] | JSON | 1 |
| enum | content.status | ["draft","published","offline"] | JSON | 1 |

---

## 六、ER 关系图

```
school 1───* philosopher_school *───1 philosopher 1───* philosopher_quote
                                              │
                                              *───* topic_recommended_philosopher *───* topic
school 1───* topic_school *───1 topic 1───* topic_related (self)
philosopher *───* philosopher_recommended_topic *───* topic

philosopher 1───* prompt_version
philosopher 1───* session 1───* message
session 1───* session_participant (二期)
user(eyesUser uid) 1───* session
user 1───* daily_usage (按自然日)
sys_config (独立配置中心)
```

---

## 七、反硬编码机制（ConfigService 设计）

### 7.1 后端读取链路
```
ConfigService.getString/getInt/getBool/getJson(group, key, default)
  ├─ 1. 查本地 Caffeine（可选，进程内 30s）
  ├─ 2. 查 Redis  config:{group}:{key}（TTL 600s）
  ├─ 3. miss → 查 sys_config 表 → 回填 Redis
  └─ 4. DB 也无 → 返回代码内安全默认值 + WARN 日志（E021，不抛异常）
```
- **刷新**：管理侧（V1.0 无后台，预留 `POST /api/v1/admin/config/refresh`，仅 ADMIN）或运维直接改表后调刷新 → 删除 Redis key，下次读触发回源，**无需重启**。
- **禁止**：Java 代码中出现魔法数字/字符串（如 `30`、`500`、`"hunyuan"`），一律走 `ConfigService`。
- **允许写 application.yml**：仅 datasource/redis/eyes-auth/cos/server.port 等基础设施。

### 7.2 前端拉取策略（裁决）
- **时机**：应用启动时（`main.ts` 中 `ConfigStore.load()`，public 路由也加载），`GET /api/v1/config/frontend` 一次性拉取 `is_frontend=1` 的键，写入 Pinia `configStore`。
- **缓存**：sessionStorage 缓存，TTL 5 分钟；过期或对话页进入时后台静默刷新。
- **禁止**：前端代码写死文案、枚举、上限、SSO URL；全部读 `configStore`。
- **降级**：拉取失败时使用前端内置 `DEFAULT_CONFIG`（与后端默认值一致），保证可用（E021）。

---

## 八、关键技术决策（决策/备选/理由/风险）

### KD-01 SSE 实现：POST + SseEmitter（非 EventSource）
- **决策**：对话采用 `POST /api/v1/chat/stream`，后端返回 `text/event-stream`，前端用 `fetch` 读 `ReadableStream` 解析 SSE。
- **备选**：原生 `EventSource`（仅 GET，无法传 body/header token）。
- **理由**：需 POST body 传 `content`，且 token 走 Header（PRD 禁止入 URL）；`fetch`+stream 可携带 `authorization` Header。
- **风险**：需手写 SSE 解析与重连。应对：封装 `utils/sse.ts` + `composables/useSSE`。

### KD-02 Prompt 版本化
- **决策**：`prompt_version` 表存每位哲学家的多版本 persona/system_prompt；`philosopher` 表冗余当前激活版本字段便于读取；每条 assistant `message.prompt_version` 记录生成时版本。运行时由 `PromptService` 按 `philosopher.prompt_version`（或 `prompt.default_version` 兜底）取激活版本组装。
- **备选**：仅在 philosopher 表存单版本（无法回溯/灰度）。
- **理由**：满足 REQ-041 可追溯；支持后续 A/B 与回滚。
- **风险**：版本与消息一致性。应对：消息落库时快照写入 `prompt_version` 字段。

### KD-03 风控计数：Redis 为准 + MySQL 镜像
- **决策**：`QuotaService` 用 Redis 原子 `INCR` 计数，key 见 §九.1；`daily_usage` 表异步镜像用于审计/对账。达限判断只看 Redis。
- **备选**：纯 MySQL 计数（高并发竞争、性能差）。
- **理由**：准确率 100% + 高性能；跨日通过 key 自带日期 + TTL 自动重置。
- **风险**：Redis 不可用。应对：降级查 `daily_usage` 表 + 告警；计数失败时保守拒绝（宁可少放不可超发）。

### KD-04 混元流式转发与超时
- **决策**：`HunyuanClient` 用 WebClient/OkHttp 调 `https://api.hunyuan.cloud.tencent.com/v1/chat/completions`（`stream:true`），逐 chunk 解析 `data:` 行转发为 SSE `delta`。超时读 `chat.sse.model_timeout_ms`（默认 30s）；首字超 `first_token_sla_ms` 仅前端保持 loading（E007），不报错。
- **理由**：OpenAI 兼容协议直连，零额外 SDK 依赖。
- **风险**：限流/失败（E009）。应对：失败标记 `message.status=failed`，发 `error` 事件，不写入上下文。

### KD-05 角色越界兜底（RoleGuard）
- **决策**：流式过程中累积文本，命中越界正则（"作为(一个)?AI/人工智能/语言模型/我无法"等，规则存 `sys_config` `chat.roleguard.patterns`）→ 立即中止本次流，**重试一次**（system prompt 追加强约束）；仍命中 → 输出兜底文案 `copy.roleguard.fallback`，消息 `status=completed` 但标记 `ext.roleguard=true`。
- **备选**：仅事后整段替换（用户已看到越界内容，体验差）。
- **理由**：满足 REQ-022/E012，尽量在首字前/早期拦截。
- **风险**：误杀正常内容。应对：规则可配置 + 仅在句首/明显模式触发。

### KD-06 上下文摘要
- **决策**：携带最近 `chat.context.recent_rounds`（默认5）轮原文；更早历史由后端调模型生成 `context_summary` 存 session 表 + Redis 缓存（§九.2）。新消息使 round 超阈值时异步刷新摘要。
- **风险**：摘要丢失主线（R006）。应对：摘要 prompt 强调保留用户核心立场与议题。

### KD-07 会话搜索与标题
- **会话标题**：创建时默认取"首条用户消息前 `default_user_msg_chars`(20) 字"或议题标题；可重命名(1-40字)。
- **搜索**：标题用 `LIKE`；消息内容用 `message` 表 `FULLTEXT(content) ngram` `MATCH...AGAINST`，按 session 聚合去重，仅限当前 user 的 active 会话。详见 api-spec `GET /api/v1/sessions?keyword=`。
- **风险**：ngram 短词噪声。应对：keyword<2 字时降级 LIKE。

### KD-08 SEO 与 vite-ssg
- **决策**：
  - **预渲染路由**（构建期 ssg）：`/`、`/philosophers`、`/philosophers/:slug`、`/topics`、`/topics/:slug`、`/schools`、`/schools/:slug`。动态 slug 在 `vite.config.ts` 的 `ssgOptions.includedRoutes` 中通过构建期调用 `GET /api/v1/philosophers?status=published` 等接口枚举生成。
  - **CSR + noindex**：`/chat/:sessionId`、`/me` 设 `meta.noindex=true`，运行时注入 `<meta name="robots" content="noindex">`。
  - **JSON-LD**：哲学家详情注入 `schema.org/Person`，议题详情注入 `Article`，由 SSG 在 `onSSRAppRendered`/head 注入（数据来源同 §下）。
  - **sitemap/robots 生成时机**：构建期（ssg 完成后）由后置脚本 `scripts/gen-seo.ts` 拉取 published 内容生成 `sitemap.xml`、`robots.xml`；内容上下架后通过**重新构建发布**刷新（V1.0 无增量；二期可加运行时 `/sitemap.xml` 动态接口）。robots 的 disallow 来自 `seo.robots.disallow` 配置。
- **预渲染数据来源（裁决）**：构建期通过 HTTP 调用**已部署的后端**（`VITE_API_DOMAIN`）拉取 published 哲学家/议题/流派；后端须在前端构建前先行可用。CI 顺序：后端发布 → 前端构建(拉数据预渲染) → 前端发布。
- **风险**：构建期后端不可用导致 SSG 失败（E022）。应对：`includedRoutes` 失败时回退仅渲染静态路由 + 告警，不阻断（动态详情页降级为 CSR）。

### KD-09 token 续期（auth-type=1）
- **决策**：`eyes-auth.auth-type=1`，每次受保护请求响应头回写新 `authorization`；前端 `request.ts` 响应拦截器回写 localStorage。SSE 响应同样需在首个响应头透传续期 token，前端 `useSSE` 解析响应头回写。

---

## 九、Redis Key 设计

| 用途 | Key 模式 | 类型 | TTL | 说明 |
|---|---|---|---|---|
| 每日风控计数 | `quota:daily:{uid}:{yyyyMMdd}` | String(int) | 到当日 24:00(Asia/Shanghai)+少量缓冲，约 ≤ 36h | `INCR`；日期按时区生成，自动跨日重置 |
| 上下文摘要缓存 | `ctx:summary:{sessionId}` | String | 24h（活跃刷新） | 缓存 session.context_summary，减少 DB 读 |
| 配置缓存 | `config:{group}:{key}` | String | 600s | ConfigService 二级缓存 |
| 前端配置聚合 | `config:frontend:all` | String(JSON) | 300s | `/config/frontend` 聚合结果缓存 |
| SSE 中断信号 | `sse:stop:{sessionId}:{messageId}` | String | 120s | `/chat/stop` 写入，编排循环轮询中止流 |
| 流式占用锁 | `sse:lock:{sessionId}` | String(SET NX) | 90s | 防同会话并发流式，保证一会话单流 |
| 重答幂等 | `chat:idem:{sessionId}:{clientMessageId}` | String | 300s | clientMessageId 幂等，防重复发送 |

> **跨日重置精确实现**：key 内嵌 `yyyyMMdd`（按 `chat.daily_limit.timezone`），自然跨日即换 key；TTL 设为"距离次日零点的剩余秒数 + 3600"兜底，避免长期堆积。

---

## 十、混元流式转发设计

```
ChatOrchestrator
  → HunyuanClient.streamChat(messages, model, callback)
       POST https://api.hunyuan.cloud.tencent.com/v1/chat/completions
       Header: Authorization: Bearer ${HUNYUAN_API_KEY}
       Body: {model, messages:[{role:system,...},{role:user/assistant,...}], stream:true}
       逐行读取 "data: {json}\n\n"
         - 解析 choices[0].delta.content → callback.onDelta(text)
         - "data: [DONE]" → callback.onComplete()
       异常/超时 → callback.onError(code,msg)
  → SseEmitter.send(event)  // message_start / delta / suggestions / message_end / done / error
```
- **model**：`ConfigService.getString("chat","model.default_name")` = `hunyuan-turbos-latest`。
- **追问生成**：assistant 完成后，用一次性（非流式）小请求让模型产出 2~3 条追问（数量读 `chat.suggestions.count_min/max`），失败则降级用 topic/persona 模板生成。

---

## 十一、关键决策汇总（PM 点名裁决项的明确结论）

| # | PM 待裁决项 | 架构师结论 |
|---|---|---|
| 1 | SSE 协议结构 | POST+SseEmitter；事件 `message_start/delta/suggestions/message_end/done/error`，字段见 api-spec §SSE；首字 SLA 2s（仅前端 loading，不报错）；中断走 `sse:stop` key + `/chat/stop`；重答 `/chat/regenerate` 复用同协议 |
| 2 | Prompt 版本化 | `prompt_version` 表多版本 + `philosopher.prompt_version` 指向激活版 + `message.prompt_version` 快照（KD-02） |
| 3 | Redis 风控/摘要 key | 见 §九；计数 `quota:daily:{uid}:{date}`，摘要 `ctx:summary:{sessionId}` |
| 4 | 角色越界兜底 | RoleGuard：可配规则 → 重试1次 → 兜底文案（KD-05） |
| 5 | 会话标题与消息搜索 | 标题默认首条用户消息前20字/议题名；搜索 = 标题 LIKE + 消息 ngram FULLTEXT（KD-07） |
| 6 | vite-ssg 数据来源/sitemap 时机 | 构建期 HTTP 调已部署后端拉 published 数据；sitemap/robots 构建期生成；CI 顺序：后端先发（KD-08） |

---

## 十二、给各角色的对接索引

| 角色 | 必读 | 关注点 |
|---|---|---|
| @UI | architecture §3.2 模块、api-spec 数据结构 | 对话气泡状态机(streaming/completed/failed/interrupted/superseded)、空状态、响应式 ≥360px |
| @前端 | api-spec 全文 + TS 类型 + §7.2/§8 KD-01/KD-08/KD-09 | request.ts 拦截器、useSSE、vite-ssg includedRoutes、config 拉取 |
| @后端 | architecture §5 DDL + §7~§10 + api-spec | 建表(Flyway)、ConfigService、QuotaService、HunyuanClient、RoleGuard、@Permission |
| @测试 | api-spec 错误码 + PRD §九异常 + REQ-ID | 158 用例、SSO 20000~20005、SSE 中断/重答、每日上限跨日 |

---

*架构设计师 v3.0 | 对齐《团队协作基础框架 v3.0》| 配套 api-spec.md v1.0*
