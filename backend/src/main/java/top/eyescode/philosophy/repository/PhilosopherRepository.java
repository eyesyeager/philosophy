package top.eyescode.philosophy.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import top.eyescode.philosophy.model.Philosopher;

import java.util.List;
import java.util.Optional;

public interface PhilosopherRepository extends JpaRepository<Philosopher, Long> {

    Optional<Philosopher> findBySlugAndStatusAndDeletedAtIsNull(String slug, String status);

    Optional<Philosopher> findByIdAndDeletedAtIsNull(Long id);

    List<Philosopher> findByStatusAndDeletedAtIsNullOrderBySortWeightDesc(String status);

    /**
     * 列表查询：仅 published；可选 schoolSlug / era / region / keyword 过滤。
     * keyword 用 name_zh/name_en/original_name/one_liner LIKE（中文短词稳定，避免 ngram 噪声）。
     * 排序由调用方通过 Pageable 传入（recommended=sort_weight desc, era=birth_death asc）。
     */
    @Query("""
            SELECT p FROM Philosopher p
            WHERE p.status = 'published' AND p.deletedAt IS NULL
              AND (:schoolId IS NULL OR EXISTS (
                    SELECT 1 FROM PhilosopherSchool ps WHERE ps.philosopherId = p.id AND ps.schoolId = :schoolId))
              AND (:era IS NULL OR p.era = :era)
              AND (:region IS NULL OR p.countryRegion LIKE CONCAT('%', :region, '%'))
              AND (:keyword IS NULL OR p.nameZh LIKE CONCAT('%', :keyword, '%')
                    OR p.nameEn LIKE CONCAT('%', :keyword, '%')
                    OR p.originalName LIKE CONCAT('%', :keyword, '%')
                    OR p.oneLiner LIKE CONCAT('%', :keyword, '%'))
            """)
    Page<Philosopher> search(@Param("schoolId") Long schoolId,
                             @Param("era") String era,
                             @Param("region") String region,
                             @Param("keyword") String keyword,
                             Pageable pageable);

    List<Philosopher> findByIdInAndStatusAndDeletedAtIsNull(List<Long> ids, String status);
}
