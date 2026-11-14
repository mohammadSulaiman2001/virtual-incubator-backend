package com.vis.incubator.modules.cms.model;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Entity representing bilingual (en and ar) Global Footer configurations.
 * Stores company brief, support links, contact details (email, phone, address, social links), and copyright.
 */
@Entity
@Table(
        name = "footer_configs",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_footer_config_lang", columnNames = {"language_code"})
        }
)
public class FooterConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "language_code", nullable = false, length = 10)
    private String languageCode;

    @Lob
    @Column(name = "config_json", columnDefinition = "longtext", nullable = false)
    private String configJson;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "updated_by", length = 120)
    private String updatedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public FooterConfig() {
    }

    public FooterConfig(String languageCode, String configJson, boolean active, String updatedBy) {
        this.languageCode = languageCode;
        this.configJson = configJson;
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

    public String getConfigJson() {
        return configJson;
    }

    public void setConfigJson(String configJson) {
        this.configJson = configJson;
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

