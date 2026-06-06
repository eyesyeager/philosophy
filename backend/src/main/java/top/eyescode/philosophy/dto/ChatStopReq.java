package top.eyescode.philosophy.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 中断生成请求，对齐 api-spec §5.2。
 */
public class ChatStopReq {

    @NotNull(message = "会话不能为空")
    private Long sessionId;

    @NotNull(message = "消息不能为空")
    private Long messageId;

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getMessageId() { return messageId; }
    public void setMessageId(Long messageId) { this.messageId = messageId; }
}
