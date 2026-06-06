package top.eyescode.philosophy.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import top.eyescode.philosophy.common.JsonUtil;
import top.eyescode.philosophy.common.PageResult;
import top.eyescode.philosophy.common.ResultCode;
import top.eyescode.philosophy.config.ConfigService;
import top.eyescode.philosophy.dto.CreateSessionReq;
import top.eyescode.philosophy.dto.UpdateSessionReq;
import top.eyescode.philosophy.exception.BizException;
import top.eyescode.philosophy.model.*;
import top.eyescode.philosophy.prompt.PromptService;
import top.eyescode.philosophy.repository.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 会话服务：创建、列表/搜索、详情、重命名/置顶、软删除。
 * 全部操作均校验归属当前用户（uid 由 Controller 通过 UserInfoHolder 取得后传入）。
 */
@Service
public class SessionService {

    private static final Logger log = LoggerFactory.getLogger(SessionService.class);
    private static final String PUBLISHED = "published";

    private final ChatSessionRepository sessionRepository;
    private final MessageRepository messageRepository;
    private final PhilosopherRepository philosopherRepository;
    private final TopicRepository topicRepository;
    private final PromptService promptService;
    private final QuotaService quotaService;
    private final ConfigService configService;

    public SessionService(ChatSessionRepository sessionRepository,
                          MessageRepository messageRepository,
                          PhilosopherRepository philosopherRepository,
                          TopicRepository topicRepository,
                          PromptService promptService,
                          QuotaService quotaService,
                          ConfigService configService) {
        this.sessionRepository = sessionRepository;
        this.messageRepository = messageRepository;
        this.philosopherRepository = philosopherRepository;
        this.topicRepository = topicRepository;
        this.promptService = promptService;
        this.quotaService = quotaService;
        this.configService = configService;
    }

    /**
     * 校验归属并返回会话；不存在 40402，非本人 40301。
     */
    public ChatSession requireOwnedSession(Long sessionId, Long uid) {
        ChatSession session = sessionRepository.findByIdAndDeletedAtIsNull(sessionId)
                .orElseThrow(() -> new BizException(ResultCode.SESSION_NOT_FOUND));
        if (!Objects.equals(session.getUserId(), uid)) {
            throw new BizException(ResultCode.FORBIDDEN);
        }
        return session;
    }

    // ============ 创建会话 ============

    @Transactional
    public Map<String, Object> createSession(Long uid, CreateSessionReq req) {
        Philosopher phi = philosopherRepository.findByIdAndDeletedAtIsNull(req.getPhilosopherId())
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "哲学家不存在"));
        if (!PUBLISHED.equals(phi.getStatus())) {
            throw new BizException(ResultCode.CONTENT_OFFLINE, "该哲学家暂不可对话");
        }

        Topic topic = null;
        if (req.getTopicId() != null) {
            topic = topicRepository.findByIdAndDeletedAtIsNull(req.getTopicId())
                    .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "议题不存在"));
            if (!PUBLISHED.equals(topic.getStatus())) {
                throw new BizException(ResultCode.CONTENT_OFFLINE, "该议题暂不可访问");
            }
        }

        // 标题：议题对话用议题名，否则用哲学家名（首条用户消息发出后可再更新）
        String title = topic != null ? topic.getTitle() : ("与" + phi.getNameZh() + "的对话");
        int titleMax = configService.getInt("chat", "session.title.max_chars", 40);
        if (title.length() > titleMax) {
            title = title.substring(0, titleMax);
        }

        ChatSession session = new ChatSession();
        session.setUserId(uid);
        session.setMode("single");
        session.setPhilosopherId(phi.getId());
        session.setTopicId(topic != null ? topic.getId() : null);
        session.setTitle(title);
        session.setStatus("active");
        session.setLastActiveAt(LocalDateTime.now());
        session = sessionRepository.save(session);

        String welcome = promptService.buildWelcomeMessage(phi.getId(), topic != null ? topic.getId() : null);
        List<String> suggestions = defaultSuggestions(phi, topic);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sessionId", session.getId());
        data.put("title", session.getTitle());
        data.put("philosopher", philosopherBrief(phi, true));
        data.put("topic", topic != null ? topicBrief(topic, true) : null);
        data.put("welcomeMessage", welcome);
        data.put("suggestions", suggestions);
        data.put("quota", quotaMap(quotaService.current(uid)));
        return data;
    }

    private List<String> defaultSuggestions(Philosopher phi, Topic topic) {
        // 默认追问：从 thought_tags 派生，保证 2-3 条（首屏建议；正式追问由对话完成后模型生成）
        int min = configService.getInt("chat", "suggestions.count_min", 2);
        int max = configService.getInt("chat", "suggestions.count_max", 3);
        List<String> tags = JsonUtil.toStringList(phi.getThoughtTags());
        List<String> result = new ArrayList<>();
        if (topic != null) {
            result.add("关于「" + topic.getTitle() + "」，你怎么看？");
        }
        for (String tag : tags) {
            if (result.size() >= max) break;
            result.add("能和我谈谈「" + tag + "」吗？");
        }
        while (result.size() < min) {
            result.add("我该如何开始思考这个问题？");
        }
        return result.subList(0, Math.min(result.size(), max));
    }

    // ============ 列表 / 搜索 ============

    @Transactional(readOnly = true)
    public PageResult<Map<String, Object>> listSessions(Long uid, String keyword, Boolean includeDeleted,
                                                        Integer page, Integer pageSize) {
        int p = (page == null || page < 1) ? 1 : page;
        int ps = (pageSize == null || pageSize <= 0) ? 20 : Math.min(pageSize, 50);
        String kw = keyword == null ? null : keyword.trim();
        // 契约 includeDeleted 默认 false：仅返回未软删；true：包含已软删（status=deleted/deleted_at 非空）记录。
        boolean withDeleted = Boolean.TRUE.equals(includeDeleted);

        Page<ChatSession> result;
        if (kw != null && !kw.isEmpty()) {
            result = withDeleted
                    ? sessionRepository.searchByUserIncludeDeleted(uid, kw, PageRequest.of(p - 1, ps))
                    : sessionRepository.searchByUser(uid, kw, PageRequest.of(p - 1, ps));
        } else {
            Sort sort = Sort.by(Sort.Order.desc("isPinned"), Sort.Order.desc("pinnedAt"),
                    Sort.Order.desc("lastActiveAt"));
            result = withDeleted
                    ? sessionRepository.findAllByUserIncludeDeleted(uid, PageRequest.of(p - 1, ps, sort))
                    : sessionRepository.findActiveByUser(uid, PageRequest.of(p - 1, ps, sort));
        }

        List<Map<String, Object>> list = result.getContent().stream()
                .map(this::sessionBrief).collect(Collectors.toList());
        return new PageResult<>(list, result.getTotalElements(), p, ps);
    }

    // ============ 详情 ============

    @Transactional(readOnly = true)
    public Map<String, Object> sessionDetail(Long uid, Long sessionId) {
        ChatSession session = requireOwnedSession(sessionId, uid);
        Philosopher phi = philosopherRepository.findByIdAndDeletedAtIsNull(session.getPhilosopherId()).orElse(null);
        Topic topic = session.getTopicId() == null ? null
                : topicRepository.findByIdAndDeletedAtIsNull(session.getTopicId()).orElse(null);

        Map<String, Object> sessionObj = new LinkedHashMap<>();
        sessionObj.put("sessionId", session.getId());
        sessionObj.put("title", session.getTitle());
        sessionObj.put("mode", session.getMode());
        Map<String, Object> phiObj = phi == null ? null : philosopherBrief(phi, true);
        if (phiObj != null) {
            phiObj.put("welcomeMessage", phi.getWelcomeMessage());
        }
        sessionObj.put("philosopher", phiObj);
        sessionObj.put("topic", topic != null ? topicBrief(topic, true) : null);
        sessionObj.put("isPinned", session.getIsPinned());
        sessionObj.put("status", session.getStatus());
        sessionObj.put("lastActiveAt", session.getLastActiveAt());

        List<Map<String, Object>> messages = messageRepository
                .findBySessionIdAndDeletedAtIsNullOrderByCreatedAtAsc(sessionId)
                .stream().map(this::messageBrief).collect(Collectors.toList());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("session", sessionObj);
        data.put("messages", messages);
        data.put("quota", quotaMap(quotaService.current(uid)));
        return data;
    }

    // ============ 更新（重命名/置顶） ============

    @Transactional
    public Map<String, Object> updateSession(Long uid, Long sessionId, UpdateSessionReq req) {
        ChatSession session = requireOwnedSession(sessionId, uid);

        if (req.getTitle() != null) {
            String title = req.getTitle().trim();
            int max = configService.getInt("chat", "session.title.max_chars", 40);
            if (title.isEmpty() || title.length() > max) {
                throw new BizException(ResultCode.PARAM_INVALID, "标题需为 1-" + max + " 字");
            }
            session.setTitle(title);
        }
        if (req.getIsPinned() != null) {
            session.setIsPinned(req.getIsPinned());
            session.setPinnedAt(req.getIsPinned() ? LocalDateTime.now() : null);
        }
        session = sessionRepository.save(session);
        return sessionBrief(session);
    }

    // ============ 删除（软删除） ============

    @Transactional
    public Map<String, Object> deleteSession(Long uid, Long sessionId) {
        ChatSession session = requireOwnedSession(sessionId, uid);
        LocalDateTime now = LocalDateTime.now();
        session.setStatus("deleted");
        session.setDeletedAt(now);
        sessionRepository.save(session);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sessionId", session.getId());
        data.put("deletedAt", now);
        return data;
    }

    // ============ 组装 ============

    private Map<String, Object> sessionBrief(ChatSession s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("sessionId", s.getId());
        m.put("title", s.getTitle());
        Philosopher phi = philosopherRepository.findByIdAndDeletedAtIsNull(s.getPhilosopherId()).orElse(null);
        m.put("philosopher", phi == null ? null : philosopherBrief(phi, false));
        if (s.getTopicId() != null) {
            Topic t = topicRepository.findByIdAndDeletedAtIsNull(s.getTopicId()).orElse(null);
            m.put("topic", t == null ? null : topicBrief(t, false));
        } else {
            m.put("topic", null);
        }
        m.put("lastMessagePreview", s.getLastMessagePreview());
        m.put("messageCount", s.getMessageCount());
        m.put("isPinned", s.getIsPinned());
        m.put("pinnedAt", s.getPinnedAt());
        m.put("lastActiveAt", s.getLastActiveAt());
        m.put("status", s.getStatus());
        return m;
    }

    private Map<String, Object> messageBrief(Message msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", msg.getId());
        m.put("role", msg.getRole());
        m.put("content", msg.getContent());
        m.put("status", msg.getStatus());
        if ("assistant".equals(msg.getRole())) {
            m.put("suggestions", JsonUtil.toStringList(msg.getSuggestions()));
            m.put("promptVersion", msg.getPromptVersion());
            m.put("modelName", msg.getModelName());
        }
        m.put("parentMessageId", msg.getParentMessageId());
        m.put("regeneratedFromId", msg.getRegeneratedFromId());
        m.put("createdAt", msg.getCreatedAt());
        return m;
    }

    private Map<String, Object> philosopherBrief(Philosopher phi, boolean withId) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (withId) {
            m.put("id", phi.getId());
        }
        m.put("slug", phi.getSlug());
        m.put("nameZh", phi.getNameZh());
        m.put("avatarUrl", phi.getAvatarUrl());
        return m;
    }

    private Map<String, Object> topicBrief(Topic t, boolean withId) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (withId) {
            m.put("id", t.getId());
        }
        m.put("slug", t.getSlug());
        m.put("title", t.getTitle());
        return m;
    }

    private Map<String, Object> quotaMap(QuotaInfo q) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("used", q.getUsed());
        m.put("limit", q.getLimit());
        m.put("remaining", q.getRemaining());
        return m;
    }
}
