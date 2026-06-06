package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import top.eyescode.philosophy.model.DailyUsage;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyUsageRepository extends JpaRepository<DailyUsage, Long> {

    Optional<DailyUsage> findByUserIdAndUsageDate(Long userId, LocalDate usageDate);

    /** 镜像 +1（UPSERT），用于审计对账。 */
    @Modifying
    @Query(value = """
            INSERT INTO daily_usage (user_id, usage_date, used_count)
            VALUES (:userId, :usageDate, 1)
            ON DUPLICATE KEY UPDATE used_count = used_count + 1
            """, nativeQuery = true)
    void incrementMirror(@Param("userId") Long userId, @Param("usageDate") LocalDate usageDate);

    /** 镜像 -1（回滚，不小于 0）。 */
    @Modifying
    @Query(value = """
            UPDATE daily_usage SET used_count = GREATEST(used_count - 1, 0)
            WHERE user_id = :userId AND usage_date = :usageDate
            """, nativeQuery = true)
    void decrementMirror(@Param("userId") Long userId, @Param("usageDate") LocalDate usageDate);
}
