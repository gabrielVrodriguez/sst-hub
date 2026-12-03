package com.ssthub.adapters.inbound.rest.validation;

import javax.validation.Constraint;
import javax.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Bean Validation constraint for request fields carrying a CPF. Delegates to the domain rule.
 * Blank values are accepted here; presence is checked by {@code @NotBlank}.
 */
@Documented
@Constraint(validatedBy = ValidCpf.Validator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidCpf {

    String message() default "CPF inválido.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements javax.validation.ConstraintValidator<ValidCpf, String> {

        @Override
        public boolean isValid(String value, javax.validation.ConstraintValidatorContext context) {
            return value == null || value.trim().isEmpty() || com.ssthub.domain.document.Cpf.isValid(value);
        }
    }
}
