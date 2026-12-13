package com.vis.incubator.modules.cms.model;

import com.vis.incubator.modules.user.model.Role;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(
        name = "role_form_field_configs",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_role_field_key", columnNames = {"target_role", "field_key"})
        }
)
public class RoleFormFieldConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_role", nullable = false, length = 30)
    private Role targetRole;

    @Column(name = "field_key", nullable = false, length = 80)
    private String fieldKey;

    @Column(name = "label", nullable = false, length = 150)
    private String label;

    @Enumerated(EnumType.STRING)
    @Column(name = "field_type", nullable = false, length = 30)
    private FormFieldType fieldType;

    @Column(name = "is_required", nullable = false)
    private boolean required = false;

    @Column(name = "validation_regex", length = 500)
    private String validationRegex;

    @Column(name = "select_options_json", length = 2000)
    private String selectOptionsJson;

    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public RoleFormFieldConfig() {
    }

    public RoleFormFieldConfig(Role targetRole, String fieldKey, String label, FormFieldType fieldType,
                               boolean required, String validationRegex, String selectOptionsJson,
                               int displayOrder, boolean active) {
        this.targetRole = targetRole;
        this.fieldKey = fieldKey;
        this.label = label;
        this.fieldType = fieldType;
        this.required = required;
        this.validationRegex = validationRegex;
        this.selectOptionsJson = selectOptionsJson;
        this.displayOrder = displayOrder;
        this.active = active;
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

    public Role getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(Role targetRole) {
        this.targetRole = targetRole;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public void setFieldKey(String fieldKey) {
        this.fieldKey = fieldKey;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public FormFieldType getFieldType() {
        return fieldType;
    }

    public void setFieldType(FormFieldType fieldType) {
        this.fieldType = fieldType;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public String getValidationRegex() {
        return validationRegex;
    }

    public void setValidationRegex(String validationRegex) {
        this.validationRegex = validationRegex;
    }

    public String getSelectOptionsJson() {
        return selectOptionsJson;
    }

    public void setSelectOptionsJson(String selectOptionsJson) {
        this.selectOptionsJson = selectOptionsJson;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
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
