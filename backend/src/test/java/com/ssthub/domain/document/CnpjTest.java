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

class CnpjTest {

    @Test
    @DisplayName("a formatted numeric CNPJ is normalized to its 14 digits")
    void numericFormatted() {
        Cnpj cnpj = Cnpj.parse("11.222.333/0001-81");

        assertEquals("11222333000181", cnpj.getValue());
        assertEquals("11.222.333/0001-81", cnpj.format());
    }

    @Test
    @DisplayName("the official alphanumeric example (Serpro/Receita) is valid, in any letter case")
    void officialAlphanumericExample() {
        Cnpj cnpj = Cnpj.parse("12.abc.345/01de-35");

        assertEquals("12ABC34501DE35", cnpj.getValue());
        assertEquals("12.ABC.345/01DE-35", cnpj.format());
    }

    @ParameterizedTest
    @DisplayName("valid CNPJs (numeric and alphanumeric, check digits computed independently)")
    @ValueSource(strings = {"11222333000181", "45723174000110", "12ABC34501DE35", "ABCDEFGHIJKL80",
            "00000000000Z49", "SST00000000140", " 45.723.174/0001-10 "})
    void validCnpjs(String raw) {
        assertTrue(Cnpj.isValid(raw), raw);
    }

    @ParameterizedTest
    @DisplayName("invalid CNPJs are rejected")
    @ValueSource(strings = {
            "11.222.333/0001-80",   // wrong second check digit
            "11.222.333/0001-91",   // wrong first check digit
            "12.ABC.345/01DE-3A",   // letter in a check digit position
            "11.111.111/1111-11",   // repeated characters
            "00000000000000",       // repeated zeros
            "1122233300018",        // 13 characters
            "112223330001811",      // 15 characters
            "11.222.333/0001-8!",   // symbol
            "12ÁBC34501DE35"})      // accented letter
    void invalidCnpjs(String raw) {
        assertFalse(Cnpj.isValid(raw), raw);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @DisplayName("missing CNPJ is invalid")
    void missing(String raw) {
        assertFalse(Cnpj.isValid(raw));
    }

    @Test
    @DisplayName("parsing an invalid CNPJ reports the cnpj field")
    void parseReportsField() {
        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> Cnpj.parse("11.222.333/0001-80"));

        assertEquals("cnpj", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("value objects with the same normalized value are equal")
    void equality() {
        assertEquals(Cnpj.parse("12.ABC.345/01DE-35"), Cnpj.parse("12abc34501de35"));
    }
}
