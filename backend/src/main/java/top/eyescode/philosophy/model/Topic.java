package top.eyescode.philosophy.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 议题表实体，对齐 architecture.md §5.3 topic。
 * body_outline/seo_keywords 为 JSON 列，以原始 JSON 字符串存取。
 */
@Entity
@Table(name = "topic")
public class Topic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 128)
    private String slug;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 160)
    private String intro;

    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String body;

    @Column(name = "body_outline", nullable = false, columnDefinition = "JSON")
    private String bodyOutline;

    @Column(name = "seo_keywords", nullable = false, columnDefinition = "JSON")
    private String seoKeywords;

    @Column(name = "opening_prompt_template", nullable = false, columnDefinition = "TEXT")
    private String openingPromptTemplate;

    @Column(nullable = false, length = 16)
    private String status = "draft";

    @Column(name = "sort_weight", nullable = false)
    private Integer sortWeight = 0;

    @Column(name = "seo_title", nullable = false, length = 150)
    private String seoTitle;

    @Column(name = "seo_description", nullable = false, length = 300)
    private String seoDescription;

    @Column(name = "og_image_url", length = 500)
    private String ogImageUrl;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", insertable = false, updatable = false)
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getIntro() { return intro; }
    public void setIntro(String intro) { this.intro = intro; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getBodyOutline() { return bodyOutline; }
    public void setBodyOutline(String bodyOutline) { this.bodyOutline = bodyOutline; }
    public String getSeoKeywords() { return seoKeywords; }
    public void setSeoKeywords(String seoKeywords) { this.seoKeywords = seoKeywords; }
    public String getOpeningPromptTemplate() { return openingPromptTemplate; }
    public void setOpeningPromptTemplate(String openingPromptTemplate) { this.openingPromptTemplate = openingPromptTemplate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getSortWeight() { return sortWeight; }
    public void setSortWeight(Integer sortWeight) { this.sortWeight = sortWeight; }
    public String getSeoTitle() { return seoTitle; }
    public void setSeoTitle(String seoTitle) { this.seoTitle = seoTitle; }
    public String getSeoDescription() { return seoDescription; }
    public void setSeoDescription(String seoDescription) { this.seoDescription = seoDescription; }
    public String getOgImageUrl() { return ogImageUrl; }
    public void setOgImageUrl(String ogImageUrl) { this.ogImageUrl = ogImageUrl; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
