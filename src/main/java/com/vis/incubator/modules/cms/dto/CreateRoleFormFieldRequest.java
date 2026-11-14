package com.vis.incubator.modules.cms.dto;

import com.vis.incubator.modules.cms.model.FormFieldType;
import com.vis.incubator.modules.user.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CreateRoleFormFieldRequest(
        @NotNull(message = "Target role is required")
        Role targetRole,

        @NotBlank(message = "Field key is required")
        @Pattern(regexp = "^[a-zA-Z0-9_]{2,50}$", message = "Field key must be alphanumeric and 2-50 characters")
        String fieldKey,

        @NotBlank(message = "Label is required")
        String label,

        @NotNull(message = "Field type is required")
        FormFieldType fieldType,

        boolean required,

        String validationRegex,

        String selectOptionsJson,

        int displayOrder,

        Boolean active
) {}
