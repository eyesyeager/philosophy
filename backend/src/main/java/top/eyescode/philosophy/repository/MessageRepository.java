package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import top.eyescode.philosophy.model.Message;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    /** 会话全部消息（按时间正序），过滤软删除；用于会话详情。 */
    List<Message> findBySessionIdAndDeletedAtIsNullOrderByCreatedAtAsc(Long sessionId);

    /**
     * 最近 N 轮上下文：取该会话最新的若干条已完成消息（user/assistant，completed 状态），按时间倒序。
     * 调用方反转后用于拼接上下文。failed/superseded/interrupted 不进入上下文。
     */
    @Query(value = """
            SELECT m.* FROM message m
            WHERE m.session_id = :sessionId AND m.deleted_at IS NULL
              AND m.role IN ('user','assistant')
              AND m.status = 'completed'
            ORDER BY m.created_at DESC, m.id DESC
            LIMIT :limit
            """, nativeQuery = true)
    List<Message> findRecentCompleted(@Param("sessionId") Long sessionId, @Param("limit") int limit);

    /** 该会话最后一条 assistant 消息（用于重答校验）。 */
    @Query(value = """
            SELECT m.* FROM message m
            WHERE m.session_id = :sessionId AND m.deleted_at IS NULL AND m.role = 'assistant'
            ORDER BY m.created_at DESC, m.id DESC
            LIMIT 1
            """, nativeQuery = true)
    Message findLastAssistant(@Param("sessionId") Long sessionId);

    /** 幂等：同 session + clientMessageId 的 user 消息是否已存在。 */
    Message findFirstBySessionIdAndClientMessageIdAndRole(Long sessionId, String clientMessageId, String role);
}
