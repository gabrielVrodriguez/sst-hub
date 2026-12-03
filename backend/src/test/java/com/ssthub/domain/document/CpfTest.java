package com.ssthub.domain.document;

import com.ssthub.domain.DomainValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CpfTest {

    @Test
    @DisplayName("a formatted CPF is normalized to its 11 digits")
    void formatted() {
        Cpf cpf = Cpf.parse("529.982.247-25");

        assertEquals("52998224725", cpf.getValue());
        assertEquals("529.982.247-25", cpf.format());
    }

    @Test
    @DisplayName("the masked form hides the first three and the last two digits")
    void masked() {
        assertEquals("***.982.247-**", Cpf.parse("52998224725").masked());
    }

    @Test
    @DisplayName("toString never exposes the full CPF (safe for logs)")
    void toStringIsMasked() {
        assertEquals("***.982.247-**", Cpf.parse("52998224725").toString());
    }

    @ParameterizedTest
    @DisplayName("valid CPFs (check digits computed independently)")
    @ValueSource(strings = {"52998224725", "11144477735", "12345678909", "98765432100", "390.533.447-05"})
    void validCpfs(String raw) {
        assertTrue(Cpf.isValid(raw), raw);
    }

    @ParameterizedTest
    @DisplayName("invalid CPFs are rejected")
    @ValueSource(strings = {
            "529.982.247-24",   // wrong second check digit
            "529.982.247-15",   // wrong first check digit
            "111.111.111-11",   // repeated digits
            "5299822472",       // 10 digits
            "529982247255",     // 12 digits
            "529.982.247-2A"})  // letter
    void invalidCpfs(String raw) {
        assertFalse(Cpf.isValid(raw), raw);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("missing CPF is invalid")
    void missing(String raw) {
        assertFalse(Cpf.isValid(raw));
    }

    @Test
    @DisplayName("parsing an invalid CPF reports the cpf field")
    void parseReportsField() {
        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> Cpf.parse("529.982.247-24"));

        assertEquals("cpf", error.getViolations().get(0).getField());
    }
}
