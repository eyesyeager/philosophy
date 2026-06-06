package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.School;

import java.util.List;
import java.util.Optional;

public interface SchoolRepository extends JpaRepository<School, Long> {

    Optional<School> findBySlugAndDeletedAtIsNull(String slug);

    Optional<School> findBySlugAndStatusAndDeletedAtIsNull(String slug, String status);

    List<School> findByStatusAndDeletedAtIsNullOrderBySortWeightDesc(String status);

    List<School> findByIdInAndDeletedAtIsNull(List<Long> ids);
}
