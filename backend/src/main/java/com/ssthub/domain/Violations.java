package com.ssthub.domain;

import java.util.ArrayList;
import java.util.List;

/** Collects field violations while validating an object and throws them all at once. */
public final class Violations {

    private final List<FieldViolation> violations = new ArrayList<>();

    public Violations add(String field, String message) {
        violations.add(new FieldViolation(field, message));
        return this;
    }

    /** Requires a non-blank text whose trimmed length is within bounds; returns the trimmed value. */
    public String requireText(String field, String value, int minLength, int maxLength, String label) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            add(field, label + " é obrigatório.");
        } else if (trimmed.length() < minLength || trimmed.length() > maxLength) {
            add(field, label + " deve ter entre " + minLength + " e " + maxLength + " caracteres.");
        }
        return trimmed;
    }

    /** Optional text: blank becomes {@code null}; otherwise trimmed and limited to maxLength. */
    public String optionalText(String field, String value, int maxLength, String label) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            add(field, label + " deve ter no máximo " + maxLength + " caracteres.");
        }
        return trimmed;
    }

    public boolean isEmpty() {
        return violations.isEmpty();
    }

    public void throwIfAny() {
        if (!violations.isEmpty()) {
            throw new DomainValidationException(violations);
        }
    }
}
