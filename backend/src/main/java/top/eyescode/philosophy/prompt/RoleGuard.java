package top.eyescode.philosophy.prompt;

import org.springframework.stereotype.Component;
import top.eyescode.philosophy.config.ConfigService;

import java.util.List;
import java.util.regex.Pattern;

/**
 * 角色越界守卫（架构裁决 KD-05，对应 E012/REQ-022）。
 * 流式过程中累积文本，命中越界规则 → 中止本次流 → 重试一次（加强约束）→ 仍失败 → 兜底文案。
 * 规则来自 sys_config: chat.roleguard.patterns（JSON 数组）；兜底文案 copy.roleguard.fallback。
 * 规则每次读取走 ConfigService（Redis 缓存），支持热刷新，无需重启。
 */
@Component
public class RoleGuard {

    private static final List<String> DEFAULT_PATTERNS = List.of(
            "作为(一个)?(AI|人工智能|语言模型|大模型)",
            "我(只)?是(一个)?(AI|人工智能|语言模型|助手)",
            "我无法.*情感",
            "as an ai"
    );
    private static final String DEFAULT_FALLBACK =
            "让我换一种方式回应你——请允许我以我一贯的思考方式，继续与你探讨这个问题。";

    private final ConfigService configService;

    public RoleGuard(ConfigService configService) {
        this.configService = configService;
    }

    /** 命中任一越界模式则返回 true。 */
    public boolean detect(String accumulatedText) {
        if (accumulatedText == null || accumulatedText.isBlank()) {
            return false;
        }
        List<String> raw = configService.getStringList("chat", "roleguard.patterns", DEFAULT_PATTERNS);
        for (String p : raw) {
            try {
                if (Pattern.compile(p, Pattern.CASE_INSENSITIVE).matcher(accumulatedText).find()) {
                    return true;
                }
            } catch (Exception ignore) {
                // 单条规则编译失败不影响其余规则
            }
        }
        return false;
    }

    /** 兜底文案。 */
    public String fallbackText() {
        return configService.getString("copy", "roleguard.fallback", DEFAULT_FALLBACK);
    }
}
