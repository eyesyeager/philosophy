package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.TopicRecommendedPhilosopher;

import java.util.List;

public interface TopicRecommendedPhilosopherRepository extends JpaRepository<TopicRecommendedPhilosopher, Long> {

    List<TopicRecommendedPhilosopher> findByTopicIdOrderBySortOrderAsc(Long topicId);
}
