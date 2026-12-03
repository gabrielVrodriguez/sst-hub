package com.ssthub.adapters.inbound.rest.validation;

import com.ssthub.adapters.inbound.rest.error.RequestValidationException;
import com.ssthub.domain.FieldViolation;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.validation.ConstraintViolation;
import javax.validation.Validator;
import javax.validation.groups.Default;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Validates request DTOs explicitly with Bean Validation and reports every invalid field.
 *
 * <p>Explicit rather than {@code @Valid}: RESTEasy would raise its own exception type, handled by a
 * built-in mapper that takes precedence, and the error format would leave our control.
 */
@ApplicationScoped
public class RequestValidator {

    private Validator validator;

    /** Used by CDI. */
    protected RequestValidator() {
    }

    @Inject
    public RequestValidator(Validator validator) {
        this.validator = validator;
    }

    public void validate(Object request, Class<?>... groups) {
        if (request == null) {
            throw RequestValidationException.of("body", "O corpo da requisição é obrigatório.");
        }
        Class<?>[] effectiveGroups = groups.length == 0 ? new Class<?>[]{Default.class} : groups;
        Set<ConstraintViolation<Object>> violations = validator.validate(request, effectiveGroups);
        if (violations.isEmpty()) {
            return;
        }
        List<FieldViolation> fields = new ArrayList<>();
        for (ConstraintViolation<Object> violation : violations) {
            fields.add(new FieldViolation(violation.getPropertyPath().toString(), violation.getMessage()));
        }
        fields.sort(Comparator.comparing(FieldViolation::getField).thenComparing(FieldViolation::getMessage));
        throw new RequestValidationException(fields);
    }
}
