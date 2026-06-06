package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.TopicRelated;

import java.util.List;

public interface TopicRelatedRepository extends JpaRepository<TopicRelated, Long> {

    List<TopicRelated> findByTopicIdOrderBySortOrderAsc(Long topicId);
}
