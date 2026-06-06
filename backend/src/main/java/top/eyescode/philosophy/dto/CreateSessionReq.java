package top.eyescode.philosophy.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 创建会话请求，对齐 api-spec §4.1。
 */
public class CreateSessionReq {

    @NotNull(message = "哲学家不能为空")
    private Long philosopherId;

    /** 可空：议题对话时传入。 */
    private Long topicId;

    /** V1.0 固定 single；缺省按 single 处理。 */
    private String mode;

    public Long getPhilosopherId() { return philosopherId; }
    public void setPhilosopherId(Long philosopherId) { this.philosopherId = philosopherId; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
}
