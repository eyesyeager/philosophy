package top.eyescode.philosophy.model;

import jakarta.persistence.*;

/** 哲学家-推荐议题关联，对齐 architecture.md §5.3 philosopher_recommended_topic。 */
@Entity
@Table(name = "philosopher_recommended_topic")
public class PhilosopherRecommendedTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "philosopher_id", nullable = false)
    private Long philosopherId;

    @Column(name = "topic_id", nullable = false)
    private Long topicId;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPhilosopherId() { return philosopherId; }
    public void setPhilosopherId(Long philosopherId) { this.philosopherId = philosopherId; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
