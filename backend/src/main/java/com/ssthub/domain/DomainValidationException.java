package com.ssthub.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A business invariant was violated; carries every invalid field so callers can report them together. */
public class DomainValidationException extends RuntimeException {

    private final List<FieldViolation> violations;

    public DomainValidationException(List<FieldViolation> violations) {
        super(summary(violations));
        this.violations = Collections.unmodifiableList(new ArrayList<>(violations));
    }

    public static DomainValidationException of(String field, String message) {
        return new DomainValidationException(Collections.singletonList(new FieldViolation(field, message)));
    }

    public List<FieldViolation> getViolations() {
        return violations;
    }

    private static String summary(List<FieldViolation> violations) {
        if (violations == null || violations.isEmpty()) {
            throw new IllegalArgumentException("at least one violation is required");
        }
        return "Invalid fields: " + violations;
    }
}
