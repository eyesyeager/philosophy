package top.eyescode.philosophy.model;

import jakarta.persistence.*;

/** 议题-推荐哲学家关联（每议题恰好3位），对齐 architecture.md §5.3 topic_recommended_philosopher。 */
@Entity
@Table(name = "topic_recommended_philosopher")
public class TopicRecommendedPhilosopher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "topic_id", nullable = false)
    private Long topicId;

    @Column(name = "philosopher_id", nullable = false)
    private Long philosopherId;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public Long getPhilosopherId() { return philosopherId; }
    public void setPhilosopherId(Long philosopherId) { this.philosopherId = philosopherId; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
