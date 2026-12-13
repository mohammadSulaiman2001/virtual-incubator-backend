package com.vis.incubator.modules.cms.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vis.incubator.common.exception.ConflictException;
import com.vis.incubator.common.exception.DynamicFieldValidationException;
import com.vis.incubator.common.exception.ResourceNotFoundException;
import com.vis.incubator.modules.cms.dto.CreateRoleFormFieldRequest;
import com.vis.incubator.modules.cms.dto.RoleFormFieldConfigResponse;
import com.vis.incubator.modules.cms.dto.UpdateRoleFormFieldRequest;
import com.vis.incubator.modules.cms.model.FormFieldType;
import com.vis.incubator.modules.cms.model.RoleFormFieldConfig;
import com.vis.incubator.modules.cms.model.UserSubmittedField;
import com.vis.incubator.modules.cms.repository.RoleFormFieldConfigRepository;
import com.vis.incubator.modules.cms.repository.UserSubmittedFieldRepository;
import com.vis.incubator.modules.user.model.Role;
import com.vis.incubator.modules.user.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Service
public class CmsFormService {

    private static final Logger log = LoggerFactory.getLogger(CmsFormService.class);
    private static final Pattern URL_PATTERN = Pattern.compile("^(https?://)[a-zA-Z0-9.-]+(:[0-9]+)?(/.*)?$", Pattern.CASE_INSENSITIVE);

    private final RoleFormFieldConfigRepository formFieldConfigRepository;
    private final UserSubmittedFieldRepository userSubmittedFieldRepository;
    private final ObjectMapper objectMapper;

    public CmsFormService(RoleFormFieldConfigRepository formFieldConfigRepository,
                          UserSubmittedFieldRepository userSubmittedFieldRepository,
                          ObjectMapper objectMapper) {
        this.formFieldConfigRepository = formFieldConfigRepository;
        this.userSubmittedFieldRepository = userSubmittedFieldRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<RoleFormFieldConfigResponse> getPublicFormFields(Role role) {
        return formFieldConfigRepository.findByTargetRoleAndActiveTrueOrderByDisplayOrderAsc(role)
                .stream()
                .map(RoleFormFieldConfigResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleFormFieldConfigResponse> getAllFormFields(Role role) {
        return formFieldConfigRepository.findByTargetRoleOrderByDisplayOrderAsc(role)
                .stream()
                .map(RoleFormFieldConfigResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public RoleFormFieldConfigResponse getFormFieldById(Long id) {
        RoleFormFieldConfig config = formFieldConfigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Form field config not found with id: " + id));
        return RoleFormFieldConfigResponse.fromEntity(config);
    }

    @Transactional
    public RoleFormFieldConfigResponse createFormField(CreateRoleFormFieldRequest request) {
        if (formFieldConfigRepository.existsByTargetRoleAndFieldKey(request.targetRole(), request.fieldKey())) {
            throw new ConflictException("Field key '" + request.fieldKey() + "' already exists for role " + request.targetRole());
        }

        // Validate regex syntax if provided
        if (request.validationRegex() != null && !request.validationRegex().isBlank()) {
            try {
                Pattern.compile(request.validationRegex());
            } catch (PatternSyntaxException e) {
                throw new DynamicFieldValidationException("Invalid regular expression pattern: " + e.getMessage());
            }
        }

        boolean activeStatus = request.active() == null || request.active();
        RoleFormFieldConfig config = new RoleFormFieldConfig(
                request.targetRole(),
                request.fieldKey().trim(),
                request.label().trim(),
                request.fieldType(),
                request.required(),
                request.validationRegex() != null ? request.validationRegex().trim() : null,
                request.selectOptionsJson() != null ? request.selectOptionsJson().trim() : null,
                request.displayOrder(),
                activeStatus
        );

        RoleFormFieldConfig saved = formFieldConfigRepository.save(config);
        log.info("Created new CMS form field config: {} for role {}", saved.getFieldKey(), saved.getTargetRole());
        return RoleFormFieldConfigResponse.fromEntity(saved);
    }

    @Transactional
    public RoleFormFieldConfigResponse updateFormField(Long id, UpdateRoleFormFieldRequest request) {
        RoleFormFieldConfig config = formFieldConfigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Form field config not found with id: " + id));

        if (request.label() != null && !request.label().isBlank()) {
            config.setLabel(request.label().trim());
        }
        if (request.fieldType() != null) {
            config.setFieldType(request.fieldType());
        }
        if (request.required() != null) {
            config.setRequired(request.required());
        }
        if (request.validationRegex() != null) {
            if (!request.validationRegex().isBlank()) {
                try {
                    Pattern.compile(request.validationRegex());
                } catch (PatternSyntaxException e) {
                    throw new DynamicFieldValidationException("Invalid regular expression pattern: " + e.getMessage());
                }
                config.setValidationRegex(request.validationRegex().trim());
            } else {
                config.setValidationRegex(null);
            }
        }
        if (request.selectOptionsJson() != null) {
            config.setSelectOptionsJson(request.selectOptionsJson().trim());
        }
        if (request.displayOrder() != null) {
            config.setDisplayOrder(request.displayOrder());
        }
        if (request.active() != null) {
            config.setActive(request.active());
        }

        RoleFormFieldConfig updated = formFieldConfigRepository.save(config);
        log.info("Updated CMS form field config id: {}", id);
        return RoleFormFieldConfigResponse.fromEntity(updated);
    }

    @Transactional
    public RoleFormFieldConfigResponse toggleFieldActive(Long id) {
        RoleFormFieldConfig config = formFieldConfigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Form field config not found with id: " + id));
        config.setActive(!config.isActive());
        RoleFormFieldConfig updated = formFieldConfigRepository.save(config);
        log.info("Toggled CMS form field config id {} active status to {}", id, updated.isActive());
        return RoleFormFieldConfigResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteFormField(Long id) {
        RoleFormFieldConfig config = formFieldConfigRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Form field config not found with id: " + id));
        formFieldConfigRepository.delete(config);
        log.info("Deleted CMS form field config id: {}", id);
    }

    @Transactional
    public List<UserSubmittedField> validateAndSaveSubmittedFields(User user, Map<String, String> dynamicFields) {
        return upsertSubmittedFields(user, dynamicFields, true);
    }

    @Transactional
    public List<UserSubmittedField> upsertSubmittedFields(User user, Map<String, String> dynamicFields, boolean validateRequired) {
        if (!validateRequired && (dynamicFields == null || dynamicFields.isEmpty())) {
            return Collections.emptyList();
        }

        Map<String, String> safeInputs = (dynamicFields != null) ? dynamicFields : Collections.emptyMap();

        List<RoleFormFieldConfig> configs = formFieldConfigRepository
                .findByTargetRoleAndActiveTrueOrderByDisplayOrderAsc(user.getRole());

        Map<String, RoleFormFieldConfig> configMap = new HashMap<>();
        for (RoleFormFieldConfig c : configs) {
            configMap.put(c.getFieldKey(), c);
        }

        List<UserSubmittedField> existingFields = (user.getId() != null)
                ? userSubmittedFieldRepository.findByUserId(user.getId())
                : Collections.emptyList();

        Map<String, UserSubmittedField> existingMap = new HashMap<>();
        for (UserSubmittedField f : existingFields) {
            existingMap.put(f.getFieldKey(), f);
        }

        Map<String, String> errors = new HashMap<>();
        List<UserSubmittedField> toSave = new ArrayList<>();

        if (validateRequired) {
            for (RoleFormFieldConfig config : configs) {
                if (config.isRequired()) {
                    String val = safeInputs.get(config.getFieldKey());
                    boolean provided = (val != null && !val.trim().isEmpty());
                    boolean alreadySaved = (existingMap.containsKey(config.getFieldKey())
                            && existingMap.get(config.getFieldKey()).getFieldValue() != null
                            && !existingMap.get(config.getFieldKey()).getFieldValue().isBlank());
                    if (!provided && !alreadySaved) {
                        errors.put(config.getFieldKey(), "Field '" + config.getLabel() + "' is required");
                    }
                }
            }
        }

        for (Map.Entry<String, String> entry : safeInputs.entrySet()) {
            String key = entry.getKey();
            String rawVal = entry.getValue();
            String trimmedVal = (rawVal != null) ? rawVal.trim() : null;

            RoleFormFieldConfig config = configMap.get(key);
            if (config != null) {
                if (trimmedVal != null && !trimmedVal.isEmpty()) {
                    validateFieldType(config, trimmedVal, errors);

                    if (config.getValidationRegex() != null && !config.getValidationRegex().isBlank()) {
                        try {
                            if (!Pattern.matches(config.getValidationRegex(), trimmedVal)) {
                                errors.put(config.getFieldKey(), "Field '" + config.getLabel() + "' does not match required format");
                            }
                        } catch (PatternSyntaxException e) {
                            log.warn("Invalid regex stored for config {}: {}", config.getId(), e.getMessage());
                        }
                    }
                } else if (config.isRequired() && validateRequired) {
                    errors.put(config.getFieldKey(), "Field '" + config.getLabel() + "' is required");
                }
            }

            UserSubmittedField field = existingMap.get(key);
            if (field != null) {
                field.setFieldValue(trimmedVal);
                if (config != null) {
                    field.setFieldConfig(config);
                }
                toSave.add(field);
            } else {
                UserSubmittedField newField = new UserSubmittedField(user, config, key, trimmedVal);
                toSave.add(newField);
            }
        }

        if (!errors.isEmpty()) {
            throw new DynamicFieldValidationException("Validation failed for one or more role dynamic fields", errors);
        }

        return userSubmittedFieldRepository.saveAll(toSave);
    }

    private void validateFieldType(RoleFormFieldConfig config, String value, Map<String, String> errors) {
        FormFieldType type = config.getFieldType();
        switch (type) {
            case NUMBER -> {
                try {
                    Double.parseDouble(value);
                } catch (NumberFormatException e) {
                    errors.put(config.getFieldKey(), "Field '" + config.getLabel() + "' must be a valid number");
                }
            }
            case URL, FILE_URL -> {
                if (!URL_PATTERN.matcher(value).matches() && !value.startsWith("/api/files/") && !value.startsWith("/")) {
                    errors.put(config.getFieldKey(), "Field '" + config.getLabel() + "' must be a valid URL starting with http://, https://, or /");
                }
            }
            case SELECT -> {
                if (config.getSelectOptionsJson() != null && !config.getSelectOptionsJson().isBlank()) {
                    List<String> allowedOptions = parseSelectOptions(config.getSelectOptionsJson());
                    if (!allowedOptions.isEmpty() && !allowedOptions.contains(value)) {
                        errors.put(config.getFieldKey(), "Field '" + config.getLabel() + "' must be one of: " + allowedOptions);
                    }
                }
            }
            case TEXT -> {
                // Standard text length safety check
                if (value.length() > 2000) {
                    errors.put(config.getFieldKey(), "Field '" + config.getLabel() + "' exceeds maximum length of 2000 characters");
                }
            }
        }
    }

    private List<String> parseSelectOptions(String jsonOrCsv) {
        try {
            if (jsonOrCsv.trim().startsWith("[")) {
                return objectMapper.readValue(jsonOrCsv, new TypeReference<List<String>>() {});
            }
            return Arrays.stream(jsonOrCsv.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
        } catch (Exception e) {
            log.warn("Could not parse select options '{}': {}", jsonOrCsv, e.getMessage());
            return Collections.emptyList();
        }
    }
}
