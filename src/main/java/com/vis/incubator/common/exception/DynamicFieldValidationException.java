package com.vis.incubator.common.exception;

import org.springframework.http.HttpStatus;

import java.util.Collections;
import java.util.Map;

public class DynamicFieldValidationException extends AppException {
    private final Map<String, String> fieldErrors;

    public DynamicFieldValidationException(String message, Map<String, String> fieldErrors) {
        super(message, HttpStatus.BAD_REQUEST);
        this.fieldErrors = fieldErrors != null ? Collections.unmodifiableMap(fieldErrors) : Collections.emptyMap();
    }

    public DynamicFieldValidationException(String message) {
        this(message, Collections.emptyMap());
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
