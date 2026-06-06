-- ============================================================
-- 耶瞳哲域 V1.0 初始化 schema（对齐 docs/architecture.md §5.3）
-- 14 张业务表 + sys_config；含 deleted_at 软删除、ext 付费扩展位、
-- philosopher/topic/message 的 ngram FULLTEXT。
-- 由 @后端 在建设阶段创建；已通过 mysql MCP 实际执行到 philosophy 库。
-- ============================================================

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
