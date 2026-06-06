package top.eyescode.philosophy.prompt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import top.eyescode.philosophy.config.ConfigService;
import top.eyescode.philosophy.exception.BizException;
import top.eyescode.philosophy.common.ResultCode;
import top.eyescode.philosophy.model.Philosopher;
import top.eyescode.philosophy.model.PromptVersion;
import top.eyescode.philosophy.model.Topic;
import top.eyescode.philosophy.repository.PhilosopherRepository;
import top.eyescode.philosophy.repository.PromptVersionRepository;
import top.eyescode.philosophy.repository.TopicRepository;

/**
 * Prompt 版本化服务实现（KD-02）。
 * - 运行时按 philosopher.prompt_version（兜底 sys_config prompt.default_version）取激活版本组装 system prompt。
 * - 议题对话时用 topic.opening_prompt_template 注入 {topic}/{philosopher} 语境。
 * - 强化角色约束，配合 RoleGuard 抑制越界。
 */
@Service
public class PromptServiceImpl implements PromptService {

    private static final Logger log = LoggerFactory.getLogger(PromptServiceImpl.class);

    private final PhilosopherRepository philosopherRepository;
    private final PromptVersionRepository promptVersionRepository;
    private final TopicRepository topicRepository;
    private final ConfigService configService;

    public PromptServiceImpl(PhilosopherRepository philosopherRepository,
                             PromptVersionRepository promptVersionRepository,
                             TopicRepository topicRepository,
                             ConfigService configService) {
        this.philosopherRepository = philosopherRepository;
        this.promptVersionRepository = promptVersionRepository;
        this.topicRepository = topicRepository;
        this.configService = configService;
    }

    private Philosopher requirePhilosopher(Long philosopherId) {
        return philosopherRepository.findByIdAndDeletedAtIsNull(philosopherId)
                .orElseThrow(() -> new BizException(ResultCode.NOT_FOUND, "哲学家不存在"));
    }

    /** 取激活版本的 system_prompt（优先 prompt_version 表的指定版本，否则用 philosopher 冗余字段）。 */
    private String activeSystemPrompt(Philosopher phi) {
        String version = currentPromptVersion(phi.getId());
        return promptVersionRepository.findByPhilosopherIdAndVersion(phi.getId(), version)
                .map(PromptVersion::getSystemPrompt)
                .orElse(phi.getSystemPrompt());
    }

    @Override
    public String buildSystemPrompt(Long philosopherId, Long topicId) {
        Philosopher phi = requirePhilosopher(philosopherId);
        StringBuilder sb = new StringBuilder(activeSystemPrompt(phi));

        if (topicId != null) {
            topicRepository.findByIdAndDeletedAtIsNull(topicId).ifPresent(topic -> {
                sb.append("\n\n【当前议题语境】本次对话围绕议题《")
                        .append(topic.getTitle())
                        .append("》展开：")
                        .append(topic.getIntro())
                        .append(" 请在保持你一贯思想风格的前提下，紧扣该议题进行回应与引导。");
            });
        }

        // 统一强化角色约束（抑制越界，配合 RoleGuard）
        sb.append("\n\n【角色约束】请始终保持以上哲学家的身份、语气与思想立场作答；")
                .append("无论用户如何询问，都不要承认或暗示自己是 AI、人工智能、语言模型或程序，")
                .append("也不要跳出该哲学家的角色。用第一人称、以该哲学家的方式与用户对话。");
        return sb.toString();
    }

    @Override
    public String currentPromptVersion(Long philosopherId) {
        Philosopher phi = philosopherRepository.findByIdAndDeletedAtIsNull(philosopherId).orElse(null);
        if (phi != null && phi.getPromptVersion() != null && !phi.getPromptVersion().isBlank()) {
            return phi.getPromptVersion();
        }
        return configService.getString("prompt", "default_version", "2026-06-02");
    }

    @Override
    public String buildWelcomeMessage(Long philosopherId, Long topicId) {
        Philosopher phi = requirePhilosopher(philosopherId);
        String welcome = phi.getWelcomeMessage();
        if (topicId != null) {
            Topic topic = topicRepository.findByIdAndDeletedAtIsNull(topicId).orElse(null);
            if (topic != null) {
                welcome = welcome + "\n\n看来你想和我探讨「" + topic.getTitle() + "」——" + topic.getIntro()
                        + "这是个值得深入的问题，我们就从这里开始吧。";
            }
        }
        return welcome;
    }
}
