package com.vis.incubator.modules.cms.dto;

import com.vis.incubator.modules.cms.model.FormFieldType;

public record UpdateRoleFormFieldRequest(
        String label,
        FormFieldType fieldType,
        Boolean required,
        String validationRegex,
        String selectOptionsJson,
        Integer displayOrder,
        Boolean active
) {}
