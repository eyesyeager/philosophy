package top.eyescode.philosophy.prompt;

/**
 * Prompt 版本化服务骨架（架构裁决 KD-02）。
 * 运行时按 philosopher.prompt_version（或 sys_config prompt.default_version 兜底）
 * 从 prompt_version 表取激活版本，组装 system prompt；每条 assistant 消息快照 prompt_version。
 *
 * 实现阶段需补充：
 *  - 议题 opening：用 topic.opening_prompt_template 注入 {topic} {philosopher} 变量
 *  - 上下文：最近 N 轮原文 + session.context_summary
 */
public interface PromptService {

    /**
     * 组装系统提示词。
     * @param philosopherId 哲学家 id
     * @param topicId       可空，议题对话时注入议题语境
     * @return 组装后的 system prompt 文本
     */
    String buildSystemPrompt(Long philosopherId, Long topicId);

    /**
     * 当前生效的 prompt 版本号（用于消息快照）。
     */
    String currentPromptVersion(Long philosopherId);

    /**
     * 生成欢迎语（哲学家 persona / 议题语境）。
     */
    String buildWelcomeMessage(Long philosopherId, Long topicId);
}
