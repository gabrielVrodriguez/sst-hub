package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.domain.FieldViolation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The request itself is invalid (missing fields, sizes, formats, query parameters). */
public class RequestValidationException extends RuntimeException {

    private final List<FieldViolation> violations;

    public RequestValidationException(List<FieldViolation> violations) {
        super("Invalid request: " + violations);
        this.violations = Collections.unmodifiableList(new ArrayList<>(violations));
    }

    public static RequestValidationException of(String field, String message) {
        return new RequestValidationException(Collections.singletonList(new FieldViolation(field, message)));
    }

    public List<FieldViolation> getViolations() {
        return violations;
    }
}
