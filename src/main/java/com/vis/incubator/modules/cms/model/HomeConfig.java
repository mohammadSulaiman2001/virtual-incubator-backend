package com.vis.incubator.modules.cms.model;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Entity representing CMS-driven Home Page configuration stored in MySQL native JSON column.
 * Supports bilingual layouts (en and ar) with lazy loading strategies.
 */
@Entity
@Table(
        name = "home_configs",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_home_config_lang", columnNames = {"language_code"})
        }
)
public class HomeConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "language_code", nullable = false, length = 10)
    private String languageCode;

    @Column(name = "layout_version", nullable = false, length = 50)
    private String layoutVersion;

    @Lob
    @Column(name = "layout_json", columnDefinition = "longtext", nullable = false)
    private String layoutJson;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public HomeConfig() {
    }

    public HomeConfig(String languageCode, String layoutVersion, String layoutJson, boolean active, String updatedBy) {
        this.languageCode = languageCode;
        this.layoutVersion = layoutVersion;
        this.layoutJson = layoutJson;
        this.active = active;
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

    public String getLanguageCode() {
        return languageCode;
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode;
    }

    public String getLayoutVersion() {
        return layoutVersion;
    }

    public void setLayoutVersion(String layoutVersion) {
        this.layoutVersion = layoutVersion;
    }

    public String getLayoutJson() {
        return layoutJson;
    }

    public void setLayoutJson(String layoutJson) {
        this.layoutJson = layoutJson;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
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

