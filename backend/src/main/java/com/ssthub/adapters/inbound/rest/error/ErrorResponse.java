package com.ssthub.adapters.inbound.rest.error;

import java.util.ArrayList;
import java.util.List;

/**
 * Error body shared by every endpoint (api-conventions): a stable {@code code}, a human-readable
 * {@code message} and, for validation and conflict errors, the invalid fields.
 */
public class ErrorResponse {

    public static final String VALIDATION_ERROR = "VALIDATION_ERROR";
    public static final String MALFORMED_REQUEST = "MALFORMED_REQUEST";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String CONFLICT = "CONFLICT";
    public static final String INVALID_STATE_TRANSITION = "INVALID_STATE_TRANSITION";
    public static final String CONCURRENT_MODIFICATION = "CONCURRENT_MODIFICATION";
    public static final String CLINIC_REFERENCE_NOT_FOUND = "CLINIC_REFERENCE_NOT_FOUND";
    public static final String CLINIC_UNAVAILABLE = "CLINIC_UNAVAILABLE";
    public static final String CLINIC_INVALID_RESPONSE = "CLINIC_INVALID_RESPONSE";
    public static final String INTERNAL_ERROR = "INTERNAL_ERROR";

    private String code;
    private String message;
    private List<FieldError> fieldErrors = new ArrayList<>();

    public ErrorResponse() {
    }

    public ErrorResponse(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public ErrorResponse withFieldError(String field, String fieldMessage) {
        fieldErrors.add(new FieldError(field, fieldMessage));
        return this;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<FieldError> getFieldErrors() {
        return fieldErrors;
    }

    public void setFieldErrors(List<FieldError> fieldErrors) {
        this.fieldErrors = fieldErrors;
    }

    public static class FieldError {

        private String field;
        private String message;

        public FieldError() {
        }

        public FieldError(String field, String message) {
            this.field = field;
            this.message = message;
        }

        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
