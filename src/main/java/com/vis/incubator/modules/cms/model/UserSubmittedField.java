package com.vis.incubator.modules.cms.model;

import com.vis.incubator.modules.user.model.User;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "user_submitted_fields",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_user_field_key", columnNames = {"user_id", "field_key"})
        }
)
public class UserSubmittedField {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "field_config_id", nullable = true)
    private RoleFormFieldConfig fieldConfig;

    @Column(name = "field_key", nullable = false, length = 80)
    private String fieldKey;

    @Column(name = "field_value", length = 2000)
    private String fieldValue;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    public UserSubmittedField() {
    }

    public UserSubmittedField(User user, RoleFormFieldConfig fieldConfig, String fieldKey, String fieldValue) {
        this.user = user;
        this.fieldConfig = fieldConfig;
        this.fieldKey = fieldKey;
        this.fieldValue = fieldValue;
    }

    @PrePersist
    public void prePersist() {
        if (this.submittedAt == null) {
            this.submittedAt = Instant.now();
        }
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public RoleFormFieldConfig getFieldConfig() {
        return fieldConfig;
    }

    public void setFieldConfig(RoleFormFieldConfig fieldConfig) {
        this.fieldConfig = fieldConfig;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public void setFieldKey(String fieldKey) {
        this.fieldKey = fieldKey;
    }

    public String getFieldValue() {
        return fieldValue;
    }

    public void setFieldValue(String fieldValue) {
        this.fieldValue = fieldValue;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }
}
