package top.eyescode.philosophy.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 流式对话请求，对齐 api-spec §5.1。
 * content 的空/超长校验在 Service 层按 sys_config 进行（返回 40003/40002）。
 */
public class ChatStreamReq {

    @NotNull(message = "会话不能为空")
    private Long sessionId;

    private String content;

    /** 前端生成的幂等键。 */
    private String clientMessageId;

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getClientMessageId() { return clientMessageId; }
    public void setClientMessageId(String clientMessageId) { this.clientMessageId = clientMessageId; }
}
