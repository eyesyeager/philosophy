package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.TopicSchool;

import java.util.List;

public interface TopicSchoolRepository extends JpaRepository<TopicSchool, Long> {

    List<TopicSchool> findByTopicId(Long topicId);

    List<TopicSchool> findByTopicIdIn(List<Long> topicIds);

    List<TopicSchool> findBySchoolId(Long schoolId);
}
