package top.eyescode.philosophy.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import top.eyescode.philosophy.ai.ChatMsg;
import top.eyescode.philosophy.ai.HunyuanClient;
import top.eyescode.philosophy.ai.StreamCallback;
import top.eyescode.philosophy.common.JsonUtil;
import top.eyescode.philosophy.common.ResultCode;
import top.eyescode.philosophy.config.ConfigService;
import top.eyescode.philosophy.exception.BizException;
import top.eyescode.philosophy.model.ChatSession;
import top.eyescode.philosophy.model.Message;
import top.eyescode.philosophy.prompt.PromptService;
import top.eyescode.philosophy.prompt.RoleGuard;
import top.eyescode.philosophy.repository.ChatSessionRepository;
import top.eyescode.philosophy.repository.MessageRepository;
import top.eyescode.philosophy.service.QuotaInfo;
import top.eyescode.philosophy.service.QuotaService;
import top.eyescode.philosophy.service.SessionService;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 对话编排（architecture.md §3.3 / §10）。负责输入校验→风控→建消息→拼上下文→
 * 调混元流式回写→RoleGuard 兜底→落库→生成追问，全部通过 SseEmitter 输出 api-spec §六事件。
 */
@Service
public class ChatOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(ChatOrchestrator.class);

    private final ChatSessionRepository sessionRepository;
    private final MessageRepository messageRepository;
    private final SessionService sessionService;
    private final QuotaService quotaService;
    private final ConfigService configService;
    private final PromptService promptService;
    private final RoleGuard roleGuard;
    private final HunyuanClient hunyuanClient;
    private final ChatRedisService chatRedis;
    private final Executor chatExecutor;

    public ChatOrchestrator(ChatSessionRepository sessionRepository,
                            MessageRepository messageRepository,
                            SessionService sessionService,
                            QuotaService quotaService,
                            ConfigService configService,
                            PromptService promptService,
                            RoleGuard roleGuard,
                            HunyuanClient hunyuanClient,
                            ChatRedisService chatRedis,
                            @org.springframework.beans.factory.annotation.Qualifier("chatExecutor") Executor chatExecutor) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.sessionService = sessionService;
        this.quotaService = quotaService;
        this.configService = configService;
        this.promptService = promptService;
        this.roleGuard = roleGuard;
        this.hunyuanClient = hunyuanClient;
        this.chatRedis = chatRedis;
        this.chatExecutor = chatExecutor;
    }

    // ============ 前置校验（失败抛 BizException，由 Controller 走普通 JSON 返回，不进 SSE） ============

    /**
     * 首次发送的前置校验。顺序：会话存在/归属 → content 非空/超长 → 配额未达上限。
     * 返回校验通过后的会话。
     */
    public ChatSession validateStream(Long uid, Long sessionId, String content) {
        ChatSession session = sessionService.requireOwnedSession(sessionId, uid);
        validateContent(content);
        return session;
    }

    private void validateContent(String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new BizException(ResultCode.INPUT_EMPTY);
        }
        int max = configService.getInt("chat", "input.max_chars", 500);
        if (content.trim().length() > max) {
            throw new BizException(ResultCode.INPUT_TOO_LONG, "最多输入 " + max + " 字");
        }
    }

    private void checkQuotaNotExceeded(Long uid) {
        QuotaInfo q = quotaService.current(uid);
        if (q.getRemaining() <= 0) {
            throw new BizException(ResultCode.QUOTA_EXCEEDED,
                    configService.getString("copy", "limit.reached", "今日对话次数已用完，请明天再来继续思考。"));
        }
    }

    // ============ 首次发送 ============

    /**
     * 处理一次流式发送：落 user 消息 + 配额扣减 + 异步编排回写。返回已注册的 SseSender。
     * 注意：配额检查与 INCR 在此同步完成（保证达限拦截），失败抛 BizException。
     */
    @Transactional
    public StreamContext prepareSend(Long uid, ChatSession session, String content, String clientMessageId) {
        checkQuotaNotExceeded(uid);

        // 幂等：同 clientMessageId 在 TTL 内只处理一次
        Message existedUser = clientMessageId == null ? null
                : messageRepository.findFirstBySessionIdAndClientMessageIdAndRole(session.getId(), clientMessageId, "user");
        boolean firstTime = chatRedis.tryIdempotent(session.getId(), clientMessageId);
        if (!firstTime && existedUser != null) {
            // 重复提交：不重复计数，直接复用已存在的 user message 进行回答
            log.info("幂等命中，复用已存在 user 消息: sessionId={}, cid={}", session.getId(), clientMessageId);
        }

        // 配额 INCR（落 user message 前执行，保证达限拦截）
        boolean consumed = quotaService.tryConsume(uid);
        if (!consumed) {
            chatRedis.releaseIdempotent(session.getId(), clientMessageId);
            throw new BizException(ResultCode.QUOTA_EXCEEDED,
                    configService.getString("copy", "limit.reached", "今日对话次数已用完，请明天再来继续思考。"));
        }

        // 落 user 消息（completed）
        Message userMsg = new Message();
        userMsg.setSessionId(session.getId());
        userMsg.setUserId(uid);
        userMsg.setTopicId(session.getTopicId());
        userMsg.setRole("user");
        userMsg.setContent(content.trim());
        userMsg.setStatus("completed");
        userMsg.setIsCountedQuota(true);
        userMsg.setClientMessageId(clientMessageId);
        userMsg = messageRepository.save(userMsg);

        // 落 assistant 占位消息（pending → streaming）
        String promptVersion = promptService.currentPromptVersion(session.getPhilosopherId());
        String modelName = configService.getString("chat", "model.default_name", "hunyuan-turbos-latest");

        Message assistantMsg = new Message();
        assistantMsg.setSessionId(session.getId());
        assistantMsg.setUserId(uid);
        assistantMsg.setPhilosopherId(session.getPhilosopherId());
        assistantMsg.setTopicId(session.getTopicId());
        assistantMsg.setRole("assistant");
        assistantMsg.setContent("");
        assistantMsg.setStatus("pending");
        assistantMsg.setParentMessageId(userMsg.getId());
        assistantMsg.setPromptVersion(promptVersion);
        assistantMsg.setModelName(modelName);
        assistantMsg.setIsCountedQuota(true);
        assistantMsg = messageRepository.save(assistantMsg);

        // 更新会话标题（若仍为默认且首条用户消息）与活跃时间
        updateSessionAfterUserMessage(session, content.trim());

        return new StreamContext(uid, session, userMsg, assistantMsg, modelName, promptVersion);
    }

    private void updateSessionAfterUserMessage(ChatSession session, String content) {
        session.setLastActiveAt(LocalDateTime.now());
        session.setUserMessageCount(session.getUserMessageCount() + 1);
        session.setMessageCount(session.getMessageCount() + 1);
        // 首条用户消息：若标题为系统默认（topic 名或 "与X的对话"），用消息前 N 字
        if (session.getUserMessageCount() == 1 && session.getTopicId() == null) {
            int n = configService.getInt("chat", "session.title.default_user_msg_chars", 20);
            String t = content.length() > n ? content.substring(0, n) : content;
            session.setTitle(t);
        }
        session.setLastMessagePreview(content.length() > 100 ? content.substring(0, 100) : content);
        sessionRepository.save(session);
    }

    // ============ 异步执行流式回写 ============

    public void runStreaming(StreamContext ctx, SseSender sender) {
        chatExecutor.execute(() -> doStream(ctx, sender));
    }

    private void doStream(StreamContext ctx, SseSender sender) {
        Long sessionId = ctx.session.getId();
        Long assistantId = ctx.assistantMsg.getId();
        long startTs = System.currentTimeMillis();

        // 单流锁
        boolean lock = chatRedis.acquireStreamLock(sessionId);
        if (!lock) {
            log.info("会话已有进行中的流，拒绝并发: sessionId={}", sessionId);
            sendError(sender, assistantId, ResultCode.SYSTEM_ERROR.getCode(), "当前会话已有进行中的回答，请稍候");
            sendDone(sender, assistantId);
            sender.complete();
            return;
        }

        try {
            // message_start
            Map<String, Object> startData = new LinkedHashMap<>();
            startData.put("userMessageId", ctx.userMsg.getId());
            startData.put("assistantMessageId", assistantId);
            startData.put("sessionId", sessionId);
            startData.put("promptVersion", ctx.promptVersion);
            startData.put("modelName", ctx.modelName);
            sender.send("message_start", startData);

            // 标记 streaming
            updateMessageStatus(assistantId, "streaming");

            long timeoutMs = configService.getLong("chat", "sse.model_timeout_ms", 30000);
            List<ChatMsg> baseMessages = buildContext(ctx.session, ctx.userMsg.getContent());

            StreamResult result = streamOnce(ctx, sender, baseMessages, timeoutMs, false);

            // 角色越界：重试一次（加强约束）
            if (result.roleGuardHit && !result.stopped && !result.failed) {
                log.info("角色越界命中，重试一次: sessionId={}, assistantId={}", sessionId, assistantId);
                List<ChatMsg> retryMessages = new ArrayList<>(baseMessages);
                retryMessages.add(new ChatMsg("system",
                        "注意：上一次回答出现了跳出角色的迹象。请严格保持哲学家本人的身份与口吻，" +
                                "绝不提及 AI/语言模型/程序，用第一人称重新回答用户的问题。"));
                // 重置已发送内容（前端累加，越界内容已发出，这里发送兜底覆盖说明）
                result = streamOnce(ctx, sender, retryMessages, timeoutMs, true);
                if (result.roleGuardHit) {
                    // 仍越界 → 兜底文案
                    String fallback = roleGuard.fallbackText();
                    sender.send("delta", deltaData(assistantId, "\n" + fallback));
                    result.accumulated.append("\n").append(fallback);
                    result.roleGuardFallback = true;
                }
            }

            if (result.stopped) {
                // 用户中断：保留 partial，标记 interrupted，计入配额（已消耗资源）
                finishInterrupted(ctx, sender, result.accumulated.toString(), startTs, result.firstTokenMs);
                return;
            }

            if (result.failed) {
                // 模型失败/超时：标记 failed，回滚配额，不计入上下文
                finishFailed(ctx, sender, result.errorCode, result.errorMessage);
                return;
            }

            // 正常完成
            finishCompleted(ctx, sender, result, startTs);

        } catch (Exception e) {
            log.error("流式编排异常: sessionId={}, assistantId={}", sessionId, assistantId, e);
            finishFailed(ctx, sender, ResultCode.SYSTEM_ERROR.getCode(), "系统繁忙，请稍后重试");
        } finally {
            chatRedis.releaseStreamLock(sessionId);
            sender.complete();
        }
    }

    /** 执行一次流式调用，累积文本并下发 delta；返回结果（含越界/中断/失败标记）。 */
    private StreamResult streamOnce(StreamContext ctx, SseSender sender, List<ChatMsg> messages,
                                    long timeoutMs, boolean isRetry) {
        StreamResult r = new StreamResult();
        Long assistantId = ctx.assistantMsg.getId();
        long callStart = System.currentTimeMillis();
        AtomicReference<Long> firstTokenAt = new AtomicReference<>(null);

        hunyuanClient.streamChat(ctx.modelName, messages, timeoutMs, new StreamCallback() {
            @Override
            public void onDelta(String delta) {
                if (firstTokenAt.get() == null) {
                    firstTokenAt.set(System.currentTimeMillis());
                    r.firstTokenMs = (int) (firstTokenAt.get() - callStart);
                }
                r.accumulated.append(delta);
                // 角色越界检测（早期拦截）：命中则中止本次流，交由上层重试/兜底
                if (!isRetry && roleGuard.detect(r.accumulated.toString())) {
                    r.roleGuardHit = true;
                    return; // shouldStop 将返回 true 终止读取
                }
                sender.send("delta", deltaData(assistantId, delta));
            }

            @Override
            public void onComplete() {
                r.completed = true;
            }

            @Override
            public void onError(int code, String message) {
                r.failed = true;
                r.errorCode = code;
                r.errorMessage = message;
            }

            @Override
            public boolean shouldStop() {
                if (r.roleGuardHit) {
                    return true;
                }
                // 客户端断开 / 用户中断
                if (sender.isClosed()) {
                    r.stopped = true;
                    return true;
                }
                if (chatRedis.isStopped(ctx.session.getId(), assistantId)) {
                    r.stopped = true;
                    return true;
                }
                return false;
            }
        });
        return r;
    }

    // ============ 结束态处理 ============

    @Transactional
    public void finishCompleted(StreamContext ctx, SseSender sender, StreamResult result, long startTs) {
        Long assistantId = ctx.assistantMsg.getId();
        String content = result.accumulated.toString();

        // 生成 2-3 条追问
        List<String> suggestions = generateSuggestions(ctx, content);
        sender.send("suggestions", suggestionData(assistantId, suggestions));

        int totalMs = (int) (System.currentTimeMillis() - startTs);
        Message msg = messageRepository.findById(assistantId).orElse(null);
        if (msg != null) {
            msg.setContent(content);
            msg.setStatus("completed");
            msg.setSuggestions(JsonUtil.toJson(suggestions));
            msg.setLatencyFirstTokenMs(result.firstTokenMs);
            msg.setLatencyTotalMs(totalMs);
            messageRepository.save(msg);
        }

        // 更新会话消息计数 / 预览
        updateSessionAfterAssistant(ctx.session.getId(), content, false);

        // message_end
        QuotaInfo quota = quotaService.current(ctx.uid);
        Map<String, Object> endData = new LinkedHashMap<>();
        endData.put("messageId", assistantId);
        endData.put("status", "completed");
        endData.put("latencyFirstTokenMs", result.firstTokenMs);
        endData.put("latencyTotalMs", totalMs);
        endData.put("quota", quotaMap(quota));
        if (result.roleGuardFallback) {
            Map<String, Object> ext = new LinkedHashMap<>();
            ext.put("roleguard", true);
            endData.put("ext", ext);
        }
        sender.send("message_end", endData);
        sendDone(sender, assistantId);

        // 异步刷新上下文摘要
        maybeRefreshSummary(ctx.session.getId());
    }

    @Transactional
    public void finishInterrupted(StreamContext ctx, SseSender sender, String partial, long startTs, Integer firstTokenMs) {
        Long assistantId = ctx.assistantMsg.getId();
        Message msg = messageRepository.findById(assistantId).orElse(null);
        if (msg != null) {
            msg.setContent(partial);
            msg.setStatus("interrupted");
            msg.setLatencyFirstTokenMs(firstTokenMs);
            msg.setLatencyTotalMs((int) (System.currentTimeMillis() - startTs));
            messageRepository.save(msg);
        }
        updateSessionAfterAssistant(ctx.session.getId(), partial, false);
        chatRedis.clearStop(ctx.session.getId(), assistantId);

        Map<String, Object> endData = new LinkedHashMap<>();
        endData.put("messageId", assistantId);
        endData.put("status", "interrupted");
        endData.put("quota", quotaMap(quotaService.current(ctx.uid)));
        sender.send("message_end", endData);
        sendDone(sender, assistantId);
    }

    @Transactional
    public void finishFailed(StreamContext ctx, SseSender sender, int code, String message) {
        Long assistantId = ctx.assistantMsg.getId();
        Message msg = messageRepository.findById(assistantId).orElse(null);
        if (msg != null) {
            msg.setStatus("failed");
            msg.setErrorCode(String.valueOf(code));
            msg.setErrorMessage(message);
            msg.setIsCountedQuota(false);
            messageRepository.save(msg);
        }
        // 回滚配额（失败非用户中断）
        quotaService.rollback(ctx.uid);

        sendError(sender, assistantId, code,
                configService.getString("copy", "model.failed", "哲学家正在沉思，请稍后重试"));
        sendDone(sender, assistantId);
    }

    private void updateSessionAfterAssistant(Long sessionId, String content, boolean isRegenerate) {
        ChatSession session = sessionRepository.findByIdAndDeletedAtIsNull(sessionId).orElse(null);
        if (session == null) return;
        session.setLastActiveAt(LocalDateTime.now());
        if (!isRegenerate) {
            session.setMessageCount(session.getMessageCount() + 1);
        }
        String preview = content == null ? "" : content;
        session.setLastMessagePreview(preview.length() > 100 ? preview.substring(0, 100) : preview);
        sessionRepository.save(session);
    }

    // ============ 上下文 / 摘要 / 追问 ============

    private List<ChatMsg> buildContext(ChatSession session, String currentUserContent) {
        List<ChatMsg> messages = new ArrayList<>();
        // system prompt
        messages.add(new ChatMsg("system", promptService.buildSystemPrompt(session.getPhilosopherId(), session.getTopicId())));

        // 上下文摘要（更早历史）
        String summary = chatRedis.getSummary(session.getId());
        if (summary == null && session.getContextSummary() != null) {
            summary = session.getContextSummary();
        }
        if (summary != null && !summary.isBlank()) {
            messages.add(new ChatMsg("system", "【此前对话摘要】" + summary));
        }

        // 最近 N 轮原文（completed）
        int rounds = configService.getInt("chat", "context.recent_rounds", 5);
        int limit = rounds * 2; // user+assistant
        List<Message> recent = messageRepository.findRecentCompleted(session.getId(), limit);
        Collections.reverse(recent); // 转为时间正序
        for (Message m : recent) {
            messages.add(new ChatMsg(m.getRole(), m.getContent()));
        }

        // 当前用户消息（findRecentCompleted 已含刚落库的 user，故仅当未包含时补充）
        boolean lastIsCurrent = !recent.isEmpty()
                && "user".equals(recent.get(recent.size() - 1).getRole())
                && currentUserContent.equals(recent.get(recent.size() - 1).getContent());
        if (!lastIsCurrent) {
            messages.add(new ChatMsg("user", currentUserContent));
        }
        return messages;
    }

    private List<String> generateSuggestions(StreamContext ctx, String assistantContent) {
        int min = configService.getInt("chat", "suggestions.count_min", 2);
        int max = configService.getInt("chat", "suggestions.count_max", 3);
        String prompt = "基于以下哲学家的回答，生成 " + min + "-" + max +
                " 个用户可能继续追问的、简短（不超过20字）的问题，每行一个，不要编号、不要多余说明：\n\n" + assistantContent;
        List<ChatMsg> req = new ArrayList<>();
        req.add(new ChatMsg("system", "你是一个善于引导哲学思考的助手，只输出追问问题列表。"));
        req.add(new ChatMsg("user", prompt));
        String raw = hunyuanClient.chatOnce(ctx.modelName, req);
        List<String> result = new ArrayList<>();
        if (raw != null) {
            for (String line : raw.split("\\r?\\n")) {
                String s = line.replaceAll("^[\\d\\.、\\-\\s]+", "").trim();
                if (!s.isEmpty() && s.length() <= 40) {
                    result.add(s);
                }
                if (result.size() >= max) break;
            }
        }
        // 降级：不足时用通用追问补齐
        String[] fallback = {"能再展开说说吗？", "这在现实中如何应用？", "有没有相反的观点？"};
        int i = 0;
        while (result.size() < min && i < fallback.length) {
            if (!result.contains(fallback[i])) {
                result.add(fallback[i]);
            }
            i++;
        }
        return result.subList(0, Math.min(result.size(), max));
    }

    private void maybeRefreshSummary(Long sessionId) {
        try {
            int rounds = configService.getInt("chat", "context.recent_rounds", 5);
            List<Message> all = messageRepository.findBySessionIdAndDeletedAtIsNullOrderByCreatedAtAsc(sessionId);
            long completed = all.stream().filter(m -> "completed".equals(m.getStatus())).count();
            if (completed <= rounds * 2L) {
                return; // 未超出最近 N 轮，无需摘要
            }
            chatExecutor.execute(() -> refreshSummary(sessionId, all, rounds));
        } catch (Exception e) {
            log.warn("摘要刷新调度失败: sessionId={}", sessionId);
        }
    }

    @Transactional
    public void refreshSummary(Long sessionId, List<Message> all, int rounds) {
        try {
            String modelName = configService.getString("chat", "model.default_name", "hunyuan-turbos-latest");
            // 取较早的、超出最近 N 轮的部分做摘要
            int keep = rounds * 2;
            List<Message> older = all.subList(0, Math.max(0, all.size() - keep));
            if (older.isEmpty()) return;
            StringBuilder sb = new StringBuilder();
            for (Message m : older) {
                if (!"completed".equals(m.getStatus())) continue;
                sb.append(m.getRole()).append(": ").append(m.getContent()).append("\n");
            }
            List<ChatMsg> req = new ArrayList<>();
            req.add(new ChatMsg("system", "请将以下对话压缩为不超过200字的摘要，保留用户的核心立场、关注的议题与已达成的要点。"));
            req.add(new ChatMsg("user", sb.toString()));
            String summary = hunyuanClient.chatOnce(modelName, req);
            if (summary != null && !summary.isBlank()) {
                chatRedis.setSummary(sessionId, summary);
                ChatSession session = sessionRepository.findByIdAndDeletedAtIsNull(sessionId).orElse(null);
                if (session != null) {
                    session.setContextSummary(summary);
                    sessionRepository.save(session);
                }
            }
        } catch (Exception e) {
            log.warn("刷新上下文摘要失败: sessionId={}", sessionId, e);
        }
    }

    // ============ 重答 ============

    /**
     * 重答前置校验：仅允许最后一条 assistant 消息；返回原 user message 内容。
     */
    @Transactional
    public StreamContext prepareRegenerate(Long uid, ChatSession session, Long assistantMessageId) {
        Message last = messageRepository.findLastAssistant(session.getId());
        if (last == null || !Objects.equals(last.getId(), assistantMessageId)) {
            throw new BizException(ResultCode.PARAM_INVALID, "只能对最后一条回答重新生成");
        }
        Message originUser = last.getParentMessageId() == null ? null
                : messageRepository.findById(last.getParentMessageId()).orElse(null);
        if (originUser == null) {
            throw new BizException(ResultCode.PARAM_INVALID, "未找到对应的提问");
        }

        // 配额：重答是否计入（默认计入）
        boolean countQuota = configService.getBoolean("chat", "regenerate.count_quota", true);
        if (countQuota) {
            checkQuotaNotExceeded(uid);
            boolean consumed = quotaService.tryConsume(uid);
            if (!consumed) {
                throw new BizException(ResultCode.QUOTA_EXCEEDED,
                        configService.getString("copy", "limit.reached", "今日对话次数已用完，请明天再来继续思考。"));
            }
        }

        // 旧 assistant 标记 superseded
        last.setStatus("superseded");
        messageRepository.save(last);

        // 新 assistant（关联原 user，regenerated_from_id = 旧 assistant id）
        String promptVersion = promptService.currentPromptVersion(session.getPhilosopherId());
        String modelName = configService.getString("chat", "model.default_name", "hunyuan-turbos-latest");
        Message assistantMsg = new Message();
        assistantMsg.setSessionId(session.getId());
        assistantMsg.setUserId(uid);
        assistantMsg.setPhilosopherId(session.getPhilosopherId());
        assistantMsg.setTopicId(session.getTopicId());
        assistantMsg.setRole("assistant");
        assistantMsg.setContent("");
        assistantMsg.setStatus("pending");
        assistantMsg.setParentMessageId(originUser.getId());
        assistantMsg.setRegeneratedFromId(assistantMessageId);
        assistantMsg.setPromptVersion(promptVersion);
        assistantMsg.setModelName(modelName);
        assistantMsg.setIsCountedQuota(countQuota);
        assistantMsg = messageRepository.save(assistantMsg);

        session.setLastActiveAt(LocalDateTime.now());
        sessionRepository.save(session);

        return new StreamContext(uid, session, originUser, assistantMsg, modelName, promptVersion);
    }

    // ============ 发送辅助 ============

    private Map<String, Object> deltaData(Long messageId, String content) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("messageId", messageId);
        m.put("content", content);
        return m;
    }

    private Map<String, Object> suggestionData(Long messageId, List<String> suggestions) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("messageId", messageId);
        m.put("suggestions", suggestions);
        return m;
    }

    private void sendError(SseSender sender, Long messageId, int code, String message) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("messageId", messageId);
        m.put("code", code);
        m.put("message", message);
        m.put("status", "failed");
        sender.send("error", m);
    }

    private void sendDone(SseSender sender, Long messageId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("messageId", messageId);
        sender.send("done", m);
    }

    private Map<String, Object> quotaMap(QuotaInfo q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("used", q.getUsed());
        m.put("limit", q.getLimit());
        m.put("remaining", q.getRemaining());
        return m;
    }

    @Transactional
    public void updateMessageStatus(Long messageId, String status) {
        messageRepository.findById(messageId).ifPresent(m -> {
            m.setStatus(status);
            messageRepository.save(m);
        });
    }

    // ============ 内部数据结构 ============

    /** 一次流式编排所需上下文。 */
    public static final class StreamContext {
        public final Long uid;
        public final ChatSession session;
        public final Message userMsg;
        public final Message assistantMsg;
        public final String modelName;
        public final String promptVersion;

        public StreamContext(Long uid, ChatSession session, Message userMsg, Message assistantMsg,
                             String modelName, String promptVersion) {
            this.uid = uid;
            this.session = session;
            this.userMsg = userMsg;
            this.assistantMsg = assistantMsg;
            this.modelName = modelName;
            this.promptVersion = promptVersion;
        }
    }

    /** 单次流式调用结果。 */
    private static final class StreamResult {
        final StringBuilder accumulated = new StringBuilder();
        boolean completed = false;
        boolean failed = false;
        boolean stopped = false;
        boolean roleGuardHit = false;
        boolean roleGuardFallback = false;
        int errorCode;
        String errorMessage;
        Integer firstTokenMs;
    }
}
