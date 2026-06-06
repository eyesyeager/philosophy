-- ============================================================
-- 耶瞳哲域 V1.0 sys_config 初始化数据（对齐 architecture.md §5.4 + api-spec 附录B）
-- 所有业务参数入库，禁止代码硬编码。is_frontend=1 的键经 /config/frontend 下发前端。
-- 使用 INSERT IGNORE 保证与实库（MCP 已执行）幂等，不重复插入。
-- ============================================================

INSERT IGNORE INTO `sys_config` (`config_group`,`config_key`,`config_value`,`value_type`,`description`,`is_frontend`,`sort_order`) VALUES
('chat','daily_limit.per_user','30','NUMBER','每用户每日对话上限',1,10),
('chat','daily_limit.timezone','Asia/Shanghai','STRING','次数重置时区',0,11),
('chat','context.recent_rounds','5','NUMBER','最近上下文轮次',0,12),
('chat','input.max_chars','500','NUMBER','单次输入上限',1,13),
('chat','sse.first_token_sla_ms','2000','NUMBER','首字SLA毫秒',0,14),
('chat','sse.model_timeout_ms','30000','NUMBER','模型超时阈值毫秒',0,15),
('chat','suggestions.count_min','2','NUMBER','追问气泡最少数量',1,16),
('chat','suggestions.count_max','3','NUMBER','追问气泡最多数量',1,17),
('chat','session.title.max_chars','40','NUMBER','标题最大长度',1,18),
('chat','session.title.default_user_msg_chars','20','NUMBER','默认标题截取首条用户消息字数',0,19),
('chat','session.soft_delete_retention_days','30','NUMBER','软删除保留天数',0,20),
('chat','model.default_provider','hunyuan','STRING','默认模型供应商',0,21),
('chat','model.default_name','hunyuan-turbos-latest','STRING','混元默认模型',0,22),
('chat','regenerate.count_quota','true','BOOLEAN','重答是否计入每日配额',0,23),
('chat','roleguard.patterns','["作为(一个)?(AI|人工智能|语言模型|大模型|机器人|聊天助手)","我(只|仅)?是(一个)?(AI|人工智能|语言模型|大模型|助手|程序)","我没有(真实的)?(情感|意识|身体|肉体)","我无法(真正)?(体验|感受|拥有情感)","as an ai","i am an ai","i am a language model","作为(您|你)的(AI)?助手"]','JSON','角色越界检测正则规则',0,24),
('prompt','default_version','2026-06-02','STRING','Prompt默认版本',0,30),
('auth','client_id','659812','STRING','eyesUser前端clientId',1,40),
('auth','app_id','philosophy','STRING','eyesUser后端appId',0,41),
('auth','sso_url','https://user.eyescode.top','STRING','OAuth2地址',1,42),
('auth','header_name','authorization','STRING','token Header名',1,43),
('auth','error_codes.relogin','[20000,20001,20002,20003,20004,20005]','JSON','触发重登的错误码',1,44),
('seo','site_name','耶瞳哲域','STRING','SEO站点名',1,50),
('seo','robots.disallow','["/chat/*","/me","/api/*"]','JSON','禁止索引路径',0,51),
('copy','guest.chat_blocked','登录后即可与哲学家对话','STRING','游客提示',1,60),
('copy','limit.reached','今日对话次数已用完，请明天再来继续思考。','STRING','达上限提示',1,61),
('copy','roleguard.fallback','让我换一种方式回应你——请允许我以我一贯的思考方式，继续与你探讨这个问题。','STRING','角色越界兜底文案',0,62),
('copy','model.failed','哲学家正在沉思，请稍后重试','STRING','模型失败占位',0,63),
('enum','session.mode','["single","debate"]','JSON','会话模式枚举',1,70),
('enum','message.status','["pending","streaming","completed","failed","interrupted","superseded"]','JSON','消息状态枚举',1,71),
('enum','content.status','["draft","published","offline"]','JSON','内容状态枚举',1,72);
