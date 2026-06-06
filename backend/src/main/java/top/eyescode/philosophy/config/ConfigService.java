package top.eyescode.philosophy.config;

import java.util.List;
import java.util.Map;

/**
 * 反硬编码核心：所有业务可变参数通过本服务从 sys_config 读取（带 Redis 缓存）。
 * 严禁在业务代码中硬编码魔法值（数字/字符串/枚举），一律走本接口。
 * 读取链路见 architecture.md §7.1。
 */
public interface ConfigService {

    String getString(String group, String key, String defaultValue);

    int getInt(String group, String key, int defaultValue);

    long getLong(String group, String key, long defaultValue);

    boolean getBoolean(String group, String key, boolean defaultValue);

    /** 读取 JSON 数组类配置（如 enum.message.status） */
    List<String> getStringList(String group, String key, List<String> defaultValue);

    List<Integer> getIntList(String group, String key, List<Integer> defaultValue);

    /** 下发前端：is_frontend=1 的全部配置，键为 "group.key" */
    Map<String, Object> getFrontendConfig();

    /** 刷新缓存：删除 Redis 中对应 key（或全部），下次读触发回源，无需重启 */
    void refresh();
}
