package com.ssthub.adapters.inbound.rest;

import com.ssthub.adapters.inbound.rest.error.RequestValidationException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.domain.FieldViolation;

import java.util.ArrayList;
import java.util.List;

/**
 * Parses numeric query parameters received as strings. With typed parameters, JAX-RS answers 404
 * when conversion fails; parsing here keeps the 400 VALIDATION_ERROR convention.
 */
final class QueryParams {

    private QueryParams() {
    }

    static PageRequest page(String page, String size) {
        List<FieldViolation> violations = new ArrayList<>();
        Integer pageNumber = parseInt("page", page, 0, violations);
        Integer pageSize = parseInt("size", size, PageRequest.DEFAULT_SIZE, violations);
        if (pageNumber != null && pageNumber < 0) {
            violations.add(new FieldViolation("page", "A página deve ser maior ou igual a 0."));
        }
        if (pageSize != null && (pageSize < 1 || pageSize > PageRequest.MAX_SIZE)) {
            violations.add(new FieldViolation("size", "O tamanho da página deve estar entre 1 e " + PageRequest.MAX_SIZE + "."));
        }
        if (!violations.isEmpty()) {
            throw new RequestValidationException(violations);
        }
        return new PageRequest(pageNumber, pageSize);
    }

    /** Optional positive identifier (e.g. a company filter). */
    static Long optionalId(String field, String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            long id = Long.parseLong(value.trim());
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // reported below
        }
        throw RequestValidationException.of(field, "Identificador inválido.");
    }

    /** Optional enum value by its code (e.g. {@code RESULT_PENDING}); unknown codes are validation errors. */
    static <E extends Enum<E>> E optionalEnum(String field, String value, Class<E> type) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.trim());
        } catch (IllegalArgumentException e) {
            throw RequestValidationException.of(field, "Valor inválido.");
        }
    }

    private static Integer parseInt(String field, String value, int defaultValue, List<FieldViolation> violations) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            violations.add(new FieldViolation(field, "Deve ser um número inteiro."));
            return null;
        }
    }
}
