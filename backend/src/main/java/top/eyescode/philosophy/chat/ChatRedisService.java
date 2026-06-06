package top.eyescode.philosophy.chat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 对话相关 Redis 键管理（architecture.md §九）。
 * - sse:stop:{sessionId}:{messageId}  中断信号 TTL 120s
 * - sse:lock:{sessionId}              单会话单流锁 TTL 90s
 * - chat:idem:{sessionId}:{clientMessageId} 幂等 TTL 300s
 * - ctx:summary:{sessionId}           上下文摘要缓存 TTL 24h
 */
@Component
public class ChatRedisService {

    private static final Logger log = LoggerFactory.getLogger(ChatRedisService.class);

    private static final Duration STOP_TTL = Duration.ofSeconds(120);
    private static final Duration LOCK_TTL = Duration.ofSeconds(90);
    private static final Duration IDEM_TTL = Duration.ofSeconds(300);
    private static final Duration SUMMARY_TTL = Duration.ofHours(24);

    private final StringRedisTemplate redis;

    public ChatRedisService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    // ---- 单流锁 ----
    public boolean acquireStreamLock(Long sessionId) {
        try {
            Boolean ok = redis.opsForValue().setIfAbsent(lockKey(sessionId), "1", LOCK_TTL);
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            log.warn("获取单流锁失败（降级放行）: sessionId={}", sessionId);
            return true; // Redis 不可用时不阻断对话
        }
    }

    public void releaseStreamLock(Long sessionId) {
        try {
            redis.delete(lockKey(sessionId));
        } catch (Exception ignore) {
        }
    }

    // ---- 中断信号 ----
    public void markStop(Long sessionId, Long messageId) {
        try {
            redis.opsForValue().set(stopKey(sessionId, messageId), "1", STOP_TTL);
        } catch (Exception e) {
            log.warn("写入中断信号失败: sessionId={}, messageId={}", sessionId, messageId);
        }
    }

    public boolean isStopped(Long sessionId, Long messageId) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(stopKey(sessionId, messageId)));
        } catch (Exception e) {
            return false;
        }
    }

    public void clearStop(Long sessionId, Long messageId) {
        try {
            redis.delete(stopKey(sessionId, messageId));
        } catch (Exception ignore) {
        }
    }

    // ---- 幂等 ----
    public boolean tryIdempotent(Long sessionId, String clientMessageId) {
        if (clientMessageId == null || clientMessageId.isBlank()) {
            return true;
        }
        try {
            Boolean ok = redis.opsForValue().setIfAbsent(idemKey(sessionId, clientMessageId), "1", IDEM_TTL);
            return Boolean.TRUE.equals(ok);
        } catch (Exception e) {
            return true;
        }
    }

    public void releaseIdempotent(Long sessionId, String clientMessageId) {
        if (clientMessageId == null || clientMessageId.isBlank()) {
            return;
        }
        try {
            redis.delete(idemKey(sessionId, clientMessageId));
        } catch (Exception ignore) {
        }
    }

    // ---- 上下文摘要缓存 ----
    public String getSummary(Long sessionId) {
        try {
            return redis.opsForValue().get(summaryKey(sessionId));
        } catch (Exception e) {
            return null;
        }
    }

    public void setSummary(Long sessionId, String summary) {
        if (summary == null) return;
        try {
            redis.opsForValue().set(summaryKey(sessionId), summary, SUMMARY_TTL);
        } catch (Exception ignore) {
        }
    }

    private String lockKey(Long sessionId) { return "sse:lock:" + sessionId; }
    private String stopKey(Long sessionId, Long messageId) { return "sse:stop:" + sessionId + ":" + messageId; }
    private String idemKey(Long sessionId, String cid) { return "chat:idem:" + sessionId + ":" + cid; }
    private String summaryKey(Long sessionId) { return "ctx:summary:" + sessionId; }
}
