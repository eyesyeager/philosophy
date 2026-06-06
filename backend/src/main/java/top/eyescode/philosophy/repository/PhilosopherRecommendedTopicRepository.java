package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.PhilosopherRecommendedTopic;

import java.util.List;

public interface PhilosopherRecommendedTopicRepository extends JpaRepository<PhilosopherRecommendedTopic, Long> {

    List<PhilosopherRecommendedTopic> findByPhilosopherIdOrderBySortOrderAsc(Long philosopherId);
}
