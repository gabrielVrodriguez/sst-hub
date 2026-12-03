package com.ssthub.adapters.inbound.rest.validation;

import com.ssthub.adapters.inbound.rest.error.RequestValidationException;
import com.ssthub.domain.FieldViolation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.validation.Validation;
import javax.validation.constraints.NotBlank;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RequestValidatorTest {

    private final RequestValidator validator =
            new RequestValidator(Validation.buildDefaultValidatorFactory().getValidator());

    static class Sample {
        @NotBlank(message = "Obrigatório.")
        String name;

        @ValidCnpj
        String cnpj;

        @NotBlank(groups = OnCreate.class, message = "Obrigatório na criação.")
        @ValidCpf
        String cpf;

        Sample(String name, String cnpj, String cpf) {
            this.name = name;
            this.cnpj = cnpj;
            this.cpf = cpf;
        }
    }

    @Test
    @DisplayName("every invalid field is reported together, sorted by field name")
    void reportsAllFields() {
        RequestValidationException error = assertThrows(RequestValidationException.class,
                () -> validator.validate(new Sample("", "11.222.333/0001-80", "529.982.247-24")));

        assertEquals("cnpj,cpf,name", error.getViolations().stream().map(FieldViolation::getField).collect(Collectors.joining(",")));
    }

    @Test
    @DisplayName("custom constraints accept valid numeric and alphanumeric values and leave blanks to @NotBlank")
    void validValues() {
        assertDoesNotThrow(() -> validator.validate(new Sample("X", "12.ABC.345/01DE-35", "529.982.247-25")));
        assertDoesNotThrow(() -> validator.validate(new Sample("X", null, null)));
    }

    @Test
    @DisplayName("group constraints apply only when the group is requested")
    void groups() {
        assertDoesNotThrow(() -> validator.validate(new Sample("X", null, null)));

        RequestValidationException error = assertThrows(RequestValidationException.class,
                () -> validator.validate(new Sample("X", null, null), javax.validation.groups.Default.class, OnCreate.class));

        assertEquals("cpf", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("a missing body is reported")
    void missingBody() {
        assertThrows(RequestValidationException.class, () -> validator.validate(null));
    }
}
