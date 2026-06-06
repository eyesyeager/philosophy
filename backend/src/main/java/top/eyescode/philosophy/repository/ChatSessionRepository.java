package top.eyescode.philosophy.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import top.eyescode.philosophy.model.ChatSession;

import java.util.Optional;

public interface ChatSessionRepository extends JpaRepository<ChatSession, Long> {

    Optional<ChatSession> findByIdAndDeletedAtIsNull(Long id);

    /**
     * 会话列表：本人 active 会话；排序 is_pinned desc, pinned_at desc, last_active_at desc（由 Pageable 传入）。
     * 对应 includeDeleted=false（默认）：仅返回未软删（status='active' 且 deleted_at IS NULL）。
     */
    @Query("""
            SELECT s FROM ChatSession s
            WHERE s.userId = :userId AND s.status = 'active' AND s.deletedAt IS NULL
            """)
    Page<ChatSession> findActiveByUser(@Param("userId") Long userId, Pageable pageable);

    /**
     * 会话列表（包含已软删）：对应 includeDeleted=true。
     * 返回本人全部会话（含 status='deleted'/deleted_at 非空 的软删记录），不过滤软删标记。
     */
    @Query("""
            SELECT s FROM ChatSession s
            WHERE s.userId = :userId
            """)
    Page<ChatSession> findAllByUserIncludeDeleted(@Param("userId") Long userId, Pageable pageable);

    /**
     * 会话搜索：标题 LIKE 或会话内消息内容 FULLTEXT（ngram）匹配。仅本人 active 会话。
     * 用原生 SQL 以使用 message 表的 FULLTEXT 索引；按排序字段倒序。
     */
    @Query(value = """
            SELECT DISTINCT s.* FROM session s
            WHERE s.user_id = :userId AND s.status = 'active' AND s.deleted_at IS NULL
              AND ( s.title LIKE CONCAT('%', :keyword, '%')
                    OR EXISTS (
                        SELECT 1 FROM message m
                        WHERE m.session_id = s.id AND m.deleted_at IS NULL
                          AND m.content LIKE CONCAT('%', :keyword, '%')
                    )
              )
            ORDER BY s.is_pinned DESC, s.pinned_at DESC, s.last_active_at DESC
            """,
            countQuery = """
            SELECT COUNT(DISTINCT s.id) FROM session s
            WHERE s.user_id = :userId AND s.status = 'active' AND s.deleted_at IS NULL
              AND ( s.title LIKE CONCAT('%', :keyword, '%')
                    OR EXISTS (
                        SELECT 1 FROM message m
                        WHERE m.session_id = s.id AND m.deleted_at IS NULL
                          AND m.content LIKE CONCAT('%', :keyword, '%')
                    )
              )
            """,
            nativeQuery = true)
    Page<ChatSession> searchByUser(@Param("userId") Long userId,
                                  @Param("keyword") String keyword,
                                  Pageable pageable);

    /**
     * 会话搜索（包含已软删）：对应 includeDeleted=true。
     * 与 searchByUser 一致，但不过滤 status/deleted_at；消息子查询仍仅匹配未删消息（保持内容检索语义）。
     */
    @Query(value = """
            SELECT DISTINCT s.* FROM session s
            WHERE s.user_id = :userId
              AND ( s.title LIKE CONCAT('%', :keyword, '%')
                    OR EXISTS (
                        SELECT 1 FROM message m
                        WHERE m.session_id = s.id AND m.deleted_at IS NULL
                          AND m.content LIKE CONCAT('%', :keyword, '%')
                    )
              )
            ORDER BY s.is_pinned DESC, s.pinned_at DESC, s.last_active_at DESC
            """,
            countQuery = """
            SELECT COUNT(DISTINCT s.id) FROM session s
            WHERE s.user_id = :userId
              AND ( s.title LIKE CONCAT('%', :keyword, '%')
                    OR EXISTS (
                        SELECT 1 FROM message m
                        WHERE m.session_id = s.id AND m.deleted_at IS NULL
                          AND m.content LIKE CONCAT('%', :keyword, '%')
                    )
              )
            """,
            nativeQuery = true)
    Page<ChatSession> searchByUserIncludeDeleted(@Param("userId") Long userId,
                                                 @Param("keyword") String keyword,
                                                 Pageable pageable);
}
