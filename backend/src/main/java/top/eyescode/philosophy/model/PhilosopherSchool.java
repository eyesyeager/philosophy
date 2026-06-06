package top.eyescode.philosophy.model;

import jakarta.persistence.*;

/** 哲学家-流派关联，对齐 architecture.md §5.3 philosopher_school。 */
@Entity
@Table(name = "philosopher_school")
public class PhilosopherSchool {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "philosopher_id", nullable = false)
    private Long philosopherId;

    @Column(name = "school_id", nullable = false)
    private Long schoolId;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getPhilosopherId() { return philosopherId; }
    public void setPhilosopherId(Long philosopherId) { this.philosopherId = philosopherId; }
    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }
}
