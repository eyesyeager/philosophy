package top.eyescode.philosophy.model;

import jakarta.persistence.*;

/** 议题-流派关联，对齐 architecture.md §5.3 topic_school。 */
@Entity
@Table(name = "topic_school")
public class TopicSchool {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "topic_id", nullable = false)
    private Long topicId;

    @Column(name = "school_id", nullable = false)
    private Long schoolId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }
}
