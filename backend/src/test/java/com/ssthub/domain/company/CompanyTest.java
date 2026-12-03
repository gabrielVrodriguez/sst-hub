package com.ssthub.domain.company;

import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.FieldViolation;
import com.ssthub.domain.document.Cnpj;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompanyTest {

    private static final Cnpj CNPJ = Cnpj.parse("11.222.333/0001-81");

    @Test
    @DisplayName("registration trims names and leaves the id unassigned")
    void register() {
        Company company = Company.register("  Metalúrgica Exemplo Ltda  ", " Metal Exemplo ", CNPJ);

        assertNull(company.getId());
        assertEquals("Metalúrgica Exemplo Ltda", company.getLegalName());
        assertEquals("Metal Exemplo", company.getTradeName());
        assertEquals(CNPJ, company.getCnpj());
    }

    @Test
    @DisplayName("a blank trade name is stored as absent")
    void blankTradeName() {
        assertNull(Company.register("Metalúrgica Exemplo Ltda", "   ", CNPJ).getTradeName());
    }

    @Test
    @DisplayName("missing legal name and an oversized trade name are reported together")
    void invalidNames() {
        String tooLong = new String(new char[151]).replace('\0', 'x');

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> Company.register(" ", tooLong, CNPJ));

        assertEquals("legalName,tradeName", fields(error));
    }

    @Test
    @DisplayName("a one-character legal name is too short")
    void legalNameTooShort() {
        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> Company.register("X", null, CNPJ));

        assertTrue(error.getViolations().get(0).getMessage().contains("entre 2 e 150"));
    }

    @Test
    @DisplayName("renaming keeps the CNPJ and rejects invalid names without changing state")
    void rename() {
        Company company = Company.restore(7L, CNPJ, "Antiga Ltda", null);

        company.rename("Nova Ltda", "Nova");
        assertThrows(DomainValidationException.class, () -> company.rename("", null));

        assertEquals("Nova Ltda", company.getLegalName());
        assertEquals("Nova", company.getTradeName());
        assertEquals(CNPJ, company.getCnpj());
    }

    private static String fields(DomainValidationException error) {
        return error.getViolations().stream().map(FieldViolation::getField).collect(Collectors.joining(","));
    }
}
