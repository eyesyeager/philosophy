package top.eyescode.philosophy.model;

import jakarta.persistence.*;

/** 相关议题（自关联），对齐 architecture.md §5.3 topic_related。 */
@Entity
@Table(name = "topic_related")
public class TopicRelated {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "topic_id", nullable = false)
    private Long topicId;

    @Column(name = "related_topic_id", nullable = false)
    private Long relatedTopicId;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public Long getRelatedTopicId() { return relatedTopicId; }
    public void setRelatedTopicId(Long relatedTopicId) { this.relatedTopicId = relatedTopicId; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
