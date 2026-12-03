package com.ssthub.domain;

import java.util.Objects;

/** One invalid field and a human-readable reason (shown to users, so written in pt-BR). */
public final class FieldViolation {

    private final String field;
    private final String message;

    public FieldViolation(String field, String message) {
        this.field = Objects.requireNonNull(field, "field");
        this.message = Objects.requireNonNull(message, "message");
    }

    public String getField() {
        return field;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FieldViolation)) {
            return false;
        }
        FieldViolation that = (FieldViolation) other;
        return field.equals(that.field) && message.equals(that.message);
    }

    @Override
    public int hashCode() {
        return Objects.hash(field, message);
    }

    @Override
    public String toString() {
        return field + ": " + message;
    }
}
