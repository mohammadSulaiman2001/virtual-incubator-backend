package com.vis.incubator.modules.cms.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "email_templates",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_template_key_lang", columnNames = {"template_key", "language_code"})
        }
)
public class EmailTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "template_key", nullable = false, length = 80)
    private String templateKey;

    @Column(name = "language_code", nullable = false, length = 10)
    private String languageCode;

    @Column(name = "subject", nullable = false, length = 255)
    private String subject;

    @Column(name = "body_content", nullable = false, length = 4000)
    private String bodyContent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public EmailTemplate() {
    }

    public EmailTemplate(String templateKey, String languageCode, String subject, String bodyContent) {
        this.templateKey = templateKey;
        this.languageCode = languageCode;
        this.subject = subject;
        this.bodyContent = bodyContent;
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

    public String getTemplateKey() {
        return templateKey;
    }

    public void setTemplateKey(String templateKey) {
        this.templateKey = templateKey;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getBodyContent() {
        return bodyContent;
    }

    public void setBodyContent(String bodyContent) {
        this.bodyContent = bodyContent;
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
