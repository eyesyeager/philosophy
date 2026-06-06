package top.eyescode.philosophy.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 重新回答请求，对齐 api-spec §5.3。
 */
public class ChatRegenerateReq {

    @NotNull(message = "会话不能为空")
    private Long sessionId;

    @NotNull(message = "消息不能为空")
    private Long assistantMessageId;

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getAssistantMessageId() { return assistantMessageId; }
    public void setAssistantMessageId(Long assistantMessageId) { this.assistantMessageId = assistantMessageId; }
}
