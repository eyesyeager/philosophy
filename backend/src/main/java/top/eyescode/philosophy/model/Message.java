package top.eyescode.philosophy.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 消息表实体，对齐 architecture.md §5.3 message。
 * suggestions 为 JSON 列，以原始 JSON 字符串存取。
 */
@Entity
@Table(name = "message")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "philosopher_id")
    private Long philosopherId;

    @Column(name = "topic_id")
    private Long topicId;

    @Column(nullable = false, length = 16)
    private String role;

    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String content;

    @Column(nullable = false, length = 16)
    private String status = "completed";

    @Column(name = "parent_message_id")
    private Long parentMessageId;

    @Column(name = "regenerated_from_id")
    private Long regeneratedFromId;

    @Column(name = "prompt_version", length = 32)
    private String promptVersion;

    @Column(name = "model_name", length = 64)
    private String modelName;

    @Column(name = "input_tokens")
    private Integer inputTokens;

    @Column(name = "output_tokens")
    private Integer outputTokens;

    @Column(name = "latency_first_token_ms")
    private Integer latencyFirstTokenMs;

    @Column(name = "latency_total_ms")
    private Integer latencyTotalMs;

    @Column(columnDefinition = "JSON")
    private String suggestions;

    @Column(name = "error_code", length = 32)
    private String errorCode;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "is_counted_quota", nullable = false)
    private Boolean isCountedQuota = false;

    @Column(name = "client_message_id", length = 64)
    private String clientMessageId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getPhilosopherId() { return philosopherId; }
    public void setPhilosopherId(Long philosopherId) { this.philosopherId = philosopherId; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getParentMessageId() { return parentMessageId; }
    public void setParentMessageId(Long parentMessageId) { this.parentMessageId = parentMessageId; }
    public Long getRegeneratedFromId() { return regeneratedFromId; }
    public void setRegeneratedFromId(Long regeneratedFromId) { this.regeneratedFromId = regeneratedFromId; }
    public String getPromptVersion() { return promptVersion; }
    public void setPromptVersion(String promptVersion) { this.promptVersion = promptVersion; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public Integer getInputTokens() { return inputTokens; }
    public void setInputTokens(Integer inputTokens) { this.inputTokens = inputTokens; }
    public Integer getOutputTokens() { return outputTokens; }
    public void setOutputTokens(Integer outputTokens) { this.outputTokens = outputTokens; }
    public Integer getLatencyFirstTokenMs() { return latencyFirstTokenMs; }
    public void setLatencyFirstTokenMs(Integer latencyFirstTokenMs) { this.latencyFirstTokenMs = latencyFirstTokenMs; }
    public Integer getLatencyTotalMs() { return latencyTotalMs; }
    public void setLatencyTotalMs(Integer latencyTotalMs) { this.latencyTotalMs = latencyTotalMs; }
    public String getSuggestions() { return suggestions; }
    public void setSuggestions(String suggestions) { this.suggestions = suggestions; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Boolean getIsCountedQuota() { return isCountedQuota; }
    public void setIsCountedQuota(Boolean isCountedQuota) { this.isCountedQuota = isCountedQuota; }
    public String getClientMessageId() { return clientMessageId; }
    public void setClientMessageId(String clientMessageId) { this.clientMessageId = clientMessageId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
