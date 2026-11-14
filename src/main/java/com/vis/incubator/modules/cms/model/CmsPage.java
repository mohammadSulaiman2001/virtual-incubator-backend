package com.vis.incubator.modules.cms.model;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Entity representing CMS-driven static support pages (FAQ, Privacy Policy, Terms of Service).
 * Stores bilingual rich text HTML/Markdown or JSON arrays for FAQ items.
 */
@Entity
@Table(
        name = "cms_pages",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_cms_page_slug_lang", columnNames = {"slug", "language_code"})
        }
)
public class CmsPage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slug", nullable = false, length = 100)
    private String slug;

    @Column(name = "language_code", nullable = false, length = 10)
    private String languageCode;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Lob
    @Column(name = "content_json", columnDefinition = "longtext", nullable = false)
    private String contentJson;

    @Column(name = "is_published", nullable = false)
    private boolean isPublished = true;

    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public CmsPage() {
    }

    public CmsPage(String slug, String languageCode, String title, String contentJson, boolean isPublished, String updatedBy) {
        this.slug = slug;
        this.languageCode = languageCode;
        this.title = title;
        this.contentJson = contentJson;
        this.isPublished = isPublished;
        this.updatedBy = updatedBy;
    }

    @PrePersist
    public void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = Instant.now();
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContentJson() {
        return contentJson;
    }

    public void setContentJson(String contentJson) {
        this.contentJson = contentJson;
    }

    public boolean isPublished() {
        return isPublished;
    }

    public void setPublished(boolean published) {
        isPublished = published;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}

