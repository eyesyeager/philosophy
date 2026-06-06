package top.eyescode.philosophy.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import top.eyescode.philosophy.model.SysConfig;
import top.eyescode.philosophy.repository.SysConfigRepository;

import java.time.Duration;
import java.util.*;

/**
 * ConfigService 实现（反硬编码）。读取链路：Redis -> DB -> 安全默认值（不抛异常，对应 E021）。
 * 见 architecture.md §7.1。JSON 用 Jackson 解析。
 */
@Service
public class ConfigServiceImpl implements ConfigService {

    private static final Logger log = LoggerFactory.getLogger(ConfigServiceImpl.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Duration CACHE_TTL = Duration.ofSeconds(600);
    private static final Duration FRONTEND_TTL = Duration.ofSeconds(300);
    private static final String KEY_PREFIX = "config:";
    private static final String FRONTEND_CACHE_KEY = "config:frontend:all";

    private final SysConfigRepository repository;
    private final StringRedisTemplate redis;

    public ConfigServiceImpl(SysConfigRepository repository, StringRedisTemplate redis) {
        this.repository = repository;
        this.redis = redis;
    }

    private String rawValue(String group, String key) {
        String redisKey = KEY_PREFIX + group + ":" + key;
        try {
            String cached = redis.opsForValue().get(redisKey);
            if (cached != null) {
                return cached;
            }
        } catch (Exception e) {
            log.warn("redis read config fail, fallback to db: {}", redisKey);
        }
        Optional<SysConfig> opt = repository.findByConfigGroupAndConfigKey(group, key);
        if (opt.isPresent()) {
            String val = opt.get().getConfigValue();
            try {
                redis.opsForValue().set(redisKey, val, CACHE_TTL);
            } catch (Exception ignore) {
            }
            return val;
        }
        // E021：配置缺失，返回 null 由上层用默认值降级 + 告警
        log.warn("config missing, use default: {}.{}", group, key);
        return null;
    }

    @Override
    public String getString(String group, String key, String defaultValue) {
        String v = rawValue(group, key);
        return v != null ? v : defaultValue;
    }

    @Override
    public int getInt(String group, String key, int defaultValue) {
        String v = rawValue(group, key);
        try {
            return v != null ? Integer.parseInt(v.trim()) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public long getLong(String group, String key, long defaultValue) {
        String v = rawValue(group, key);
        try {
            return v != null ? Long.parseLong(v.trim()) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public boolean getBoolean(String group, String key, boolean defaultValue) {
        String v = rawValue(group, key);
        return v != null ? Boolean.parseBoolean(v.trim()) : defaultValue;
    }

    @Override
    public List<String> getStringList(String group, String key, List<String> defaultValue) {
        String v = rawValue(group, key);
        if (v == null) return defaultValue;
        try {
            return MAPPER.readValue(v, MAPPER.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            log.warn("解析 JSON 字符串数组失败: {}.{}={}", group, key, v);
            return defaultValue;
        }
    }

    @Override
    public List<Integer> getIntList(String group, String key, List<Integer> defaultValue) {
        String v = rawValue(group, key);
        if (v == null) return defaultValue;
        try {
            return MAPPER.readValue(v, MAPPER.getTypeFactory().constructCollectionType(List.class, Integer.class));
        } catch (Exception e) {
            log.warn("解析 JSON 整数数组失败: {}.{}={}", group, key, v);
            return defaultValue;
        }
    }

    @Override
    public Map<String, Object> getFrontendConfig() {
        // 优先读聚合缓存
        try {
            String cached = redis.opsForValue().get(FRONTEND_CACHE_KEY);
            if (cached != null) {
                return MAPPER.readValue(cached, MAPPER.getTypeFactory()
                        .constructMapType(LinkedHashMap.class, String.class, Object.class));
            }
        } catch (Exception ignore) {
        }

        Map<String, Object> result = new LinkedHashMap<>();
        for (SysConfig c : repository.findByIsFrontendTrue()) {
            result.put(c.getConfigGroup() + "." + c.getConfigKey(), convertByType(c));
        }

        try {
            redis.opsForValue().set(FRONTEND_CACHE_KEY, MAPPER.writeValueAsString(result), FRONTEND_TTL);
        } catch (Exception ignore) {
        }
        return result;
    }

    @Override
    public void refresh() {
        try {
            Set<String> keys = redis.keys(KEY_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redis.delete(keys);
            }
            redis.delete(FRONTEND_CACHE_KEY);
        } catch (Exception e) {
            log.warn("config refresh fail", e);
        }
    }

    private Object convertByType(SysConfig c) {
        String type = c.getValueType();
        String val = c.getConfigValue();
        if (type == null) return val;
        return switch (type) {
            case "NUMBER" -> {
                try {
                    if (val.contains(".")) {
                        yield Double.parseDouble(val);
                    } else {
                        yield Long.parseLong(val);
                    }
                } catch (NumberFormatException e) {
                    yield val;
                }
            }
            case "BOOLEAN" -> Boolean.parseBoolean(val);
            case "JSON" -> parseJson(val);
            default -> val;
        };
    }

    /** JSON 字符串解析为对象（数组/对象/标量），失败回退原字符串。 */
    private Object parseJson(String json) {
        if (json == null) return null;
        try {
            JsonNode node = MAPPER.readTree(json);
            return MAPPER.convertValue(node, Object.class);
        } catch (Exception e) {
            log.warn("解析前端 JSON 配置失败，回退原文: {}", json);
            return json;
        }
    }
}
