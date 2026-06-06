package top.eyescode.philosophy.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 哲学家表实体，对齐 architecture.md §5.3 philosopher。
 * works/thought_tags/ext 为 JSON 列，以原始 JSON 字符串存取，由 Service 用 Jackson 解析。
 */
@Entity
@Table(name = "philosopher")
public class Philosopher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String code;

    @Column(nullable = false, length = 128)
    private String slug;

    @Column(name = "name_zh", nullable = false, length = 100)
    private String nameZh;

    @Column(name = "name_en", nullable = false, length = 150)
    private String nameEn;

    @Column(name = "original_name", length = 150)
    private String originalName;

    @Column(name = "avatar_url", nullable = false, length = 500)
    private String avatarUrl;

    @Column(name = "avatar_alt", length = 80)
    private String avatarAlt;

    @Column(name = "birth_death", nullable = false, length = 50)
    private String birthDeath;

    @Column(name = "country_region", nullable = false, length = 80)
    private String countryRegion;

    @Column(nullable = false, length = 50)
    private String era;

    @Column(name = "one_liner", nullable = false, length = 60)
    private String oneLiner;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String bio;

    @Column(nullable = false, columnDefinition = "JSON")
    private String works;

    @Column(name = "thought_tags", nullable = false, columnDefinition = "JSON")
    private String thoughtTags;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String persona;

    @Column(name = "system_prompt", nullable = false, columnDefinition = "TEXT")
    private String systemPrompt;

    @Column(name = "prompt_version", nullable = false, length = 32)
    private String promptVersion;

    @Column(name = "welcome_message", nullable = false, columnDefinition = "TEXT")
    private String welcomeMessage;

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

    @Column(columnDefinition = "JSON")
    private String ext;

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
    public String getNameZh() { return nameZh; }
    public void setNameZh(String nameZh) { this.nameZh = nameZh; }
    public String getNameEn() { return nameEn; }
    public void setNameEn(String nameEn) { this.nameEn = nameEn; }
    public String getOriginalName() { return originalName; }
    public void setOriginalName(String originalName) { this.originalName = originalName; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public String getAvatarAlt() { return avatarAlt; }
    public void setAvatarAlt(String avatarAlt) { this.avatarAlt = avatarAlt; }
    public String getBirthDeath() { return birthDeath; }
    public void setBirthDeath(String birthDeath) { this.birthDeath = birthDeath; }
    public String getCountryRegion() { return countryRegion; }
    public void setCountryRegion(String countryRegion) { this.countryRegion = countryRegion; }
    public String getEra() { return era; }
    public void setEra(String era) { this.era = era; }
    public String getOneLiner() { return oneLiner; }
    public void setOneLiner(String oneLiner) { this.oneLiner = oneLiner; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public String getWorks() { return works; }
    public void setWorks(String works) { this.works = works; }
    public String getThoughtTags() { return thoughtTags; }
    public void setThoughtTags(String thoughtTags) { this.thoughtTags = thoughtTags; }
    public String getPersona() { return persona; }
    public void setPersona(String persona) { this.persona = persona; }
    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }
    public String getPromptVersion() { return promptVersion; }
    public void setPromptVersion(String promptVersion) { this.promptVersion = promptVersion; }
    public String getWelcomeMessage() { return welcomeMessage; }
    public void setWelcomeMessage(String welcomeMessage) { this.welcomeMessage = welcomeMessage; }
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
    public String getExt() { return ext; }
    public void setExt(String ext) { this.ext = ext; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
