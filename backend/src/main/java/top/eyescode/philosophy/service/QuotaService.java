package top.eyescode.philosophy.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import top.eyescode.philosophy.config.ConfigService;
import top.eyescode.philosophy.repository.DailyUsageRepository;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * 每日风控服务（KD-03）。Redis 原子 INCR 为准，daily_usage 表镜像审计。
 * - key: quota:daily:{uid}:{yyyyMMdd}（时区 chat.daily_limit.timezone）。
 * - TTL: 距次日零点剩余秒数 + 3600 兜底，自然跨日换 key 自动重置。
 * - 上限: chat.daily_limit.per_user。
 * - Redis 不可用: 保守降级（拒绝），宁可少放不可超发；查 daily_usage 兜底读 used。
 */
@Service
public class QuotaService {

    private static final Logger log = LoggerFactory.getLogger(QuotaService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final String KEY_PREFIX = "quota:daily:";

    private final StringRedisTemplate redis;
    private final ConfigService configService;
    private final DailyUsageRepository dailyUsageRepository;

    public QuotaService(StringRedisTemplate redis, ConfigService configService,
                        DailyUsageRepository dailyUsageRepository) {
        this.redis = redis;
        this.configService = configService;
        this.dailyUsageRepository = dailyUsageRepository;
    }

    private ZoneId zone() {
        return ZoneId.of(configService.getString("chat", "daily_limit.timezone", "Asia/Shanghai"));
    }

    private int dailyLimit() {
        return configService.getInt("chat", "daily_limit.per_user", 30);
    }

    private LocalDate today() {
        return LocalDate.now(zone());
    }

    private String key(Long uid) {
        return KEY_PREFIX + uid + ":" + today().format(DATE_FMT);
    }

    /** 距次日零点的秒数 + 3600 兜底。 */
    private long ttlSeconds() {
        ZoneId z = zone();
        LocalDateTime now = LocalDateTime.now(z);
        LocalDateTime nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay();
        return Duration.between(now, nextMidnight).getSeconds() + 3600;
    }

    /** 查询当前配额（不消耗）。 */
    public QuotaInfo current(Long uid) {
        int limit = dailyLimit();
        int used = readUsed(uid);
        return new QuotaInfo(used, limit);
    }

    private int readUsed(Long uid) {
        try {
            String v = redis.opsForValue().get(key(uid));
            if (v != null) {
                return Integer.parseInt(v);
            }
        } catch (Exception e) {
            log.warn("Redis 读取配额失败，降级查 daily_usage: uid={}", uid);
            return dailyUsageRepository.findByUserIdAndUsageDate(uid, today())
                    .map(d -> d.getUsedCount()).orElse(0);
        }
        return 0;
    }

    /**
     * 尝试消耗一次配额（原子 INCR）。成功返回 true 并更新镜像；达限返回 false 并回滚本次 INCR。
     * Redis 不可用时保守拒绝（返回 false）。
     */
    public boolean tryConsume(Long uid) {
        int limit = dailyLimit();
        String k = key(uid);
        Long val;
        try {
            val = redis.opsForValue().increment(k);
            if (val != null && val == 1L) {
                redis.expire(k, Duration.ofSeconds(ttlSeconds()));
            }
        } catch (Exception e) {
            log.warn("Redis INCR 配额失败，保守拒绝本次请求: uid={}", uid, e);
            return false;
        }
        if (val == null) {
            return false;
        }
        if (val > limit) {
            // 超限，回滚并拒绝
            try {
                redis.opsForValue().decrement(k);
            } catch (Exception ignore) {
            }
            return false;
        }
        // 镜像审计（失败不影响主流程）
        try {
            dailyUsageRepository.incrementMirror(uid, today());
        } catch (Exception e) {
            log.warn("daily_usage 镜像 +1 失败: uid={}", uid);
        }
        return true;
    }

    /**
     * 回滚一次配额（模型 failed 非用户中断时调用）。
     */
    public void rollback(Long uid) {
        String k = key(uid);
        try {
            Long v = redis.opsForValue().get(k) == null ? null : redis.opsForValue().decrement(k);
            if (v != null && v < 0) {
                redis.opsForValue().set(k, "0");
            }
        } catch (Exception e) {
            log.warn("Redis 回滚配额失败: uid={}", uid, e);
        }
        try {
            dailyUsageRepository.decrementMirror(uid, today());
        } catch (Exception e) {
            log.warn("daily_usage 镜像 -1 失败: uid={}", uid);
        }
    }
}
