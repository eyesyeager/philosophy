package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.PhilosopherSchool;

import java.util.List;

public interface PhilosopherSchoolRepository extends JpaRepository<PhilosopherSchool, Long> {

    List<PhilosopherSchool> findByPhilosopherId(Long philosopherId);

    List<PhilosopherSchool> findByPhilosopherIdIn(List<Long> philosopherIds);

    List<PhilosopherSchool> findBySchoolId(Long schoolId);
}
