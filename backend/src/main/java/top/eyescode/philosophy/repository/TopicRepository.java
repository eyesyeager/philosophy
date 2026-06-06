package top.eyescode.philosophy.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import top.eyescode.philosophy.model.Topic;

import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {

    Optional<Topic> findBySlugAndStatusAndDeletedAtIsNull(String slug, String status);

    Optional<Topic> findByIdAndDeletedAtIsNull(Long id);

    @Query("""
            SELECT t FROM Topic t
            WHERE t.status = 'published' AND t.deletedAt IS NULL
              AND (:schoolId IS NULL OR EXISTS (
                    SELECT 1 FROM TopicSchool ts WHERE ts.topicId = t.id AND ts.schoolId = :schoolId))
              AND (:keyword IS NULL OR t.title LIKE CONCAT('%', :keyword, '%')
                    OR t.intro LIKE CONCAT('%', :keyword, '%'))
            """)
    Page<Topic> search(@Param("schoolId") Long schoolId,
                       @Param("keyword") String keyword,
                       Pageable pageable);

    List<Topic> findByIdInAndStatusAndDeletedAtIsNull(List<Long> ids, String status);
}
