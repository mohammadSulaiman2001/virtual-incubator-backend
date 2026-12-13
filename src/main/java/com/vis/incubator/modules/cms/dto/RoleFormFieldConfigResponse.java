package com.vis.incubator.modules.cms.dto;

import com.vis.incubator.modules.cms.model.FormFieldType;
import com.vis.incubator.modules.cms.model.RoleFormFieldConfig;
import com.vis.incubator.modules.user.model.Role;

public record RoleFormFieldConfigResponse(
        Long id,
        Role targetRole,
        String fieldKey,
        String label,
        FormFieldType fieldType,
        boolean required,
        String validationRegex,
        String selectOptionsJson,
        int displayOrder,
        boolean active
) {
    public static RoleFormFieldConfigResponse fromEntity(RoleFormFieldConfig entity) {
        return new RoleFormFieldConfigResponse(
                entity.getId(),
                entity.getTargetRole(),
                entity.getFieldKey(),
                entity.getLabel(),
                entity.getFieldType(),
                entity.isRequired(),
                entity.getValidationRegex(),
                entity.getSelectOptionsJson(),
                entity.getDisplayOrder(),
                entity.isActive()
        );
    }
}
