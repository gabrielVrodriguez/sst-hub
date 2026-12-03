package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompanyRepositoryIT extends PersistenceIT {

    private static final String[] VALID_CNPJS = {"11222333000181", "45723174000110", "12ABC34501DE35", "ABCDEFGHIJKL80"};

    static Company save(String legalName, String tradeName, String cnpj) {
        return inTransaction(em -> new JpaCompanyRepository(em).save(Company.register(legalName, tradeName, Cnpj.parse(cnpj))));
    }

    private static PageResult<Company> search(String term, int page, int size) {
        return inTransaction(em -> new JpaCompanyRepository(em).search(term, new PageRequest(page, size)));
    }

    @Test
    @DisplayName("saves a company with an alphanumeric CNPJ and finds it by id")
    void saveAndFind() {
        Company saved = save("Metalúrgica Exemplo Ltda", "Metal Exemplo", "12.abc.345/01de-35");

        Company found = inTransaction(em -> new JpaCompanyRepository(em).findById(saved.getId())).orElseThrow(AssertionError::new);

        assertNotNull(saved.getId());
        assertEquals("12ABC34501DE35", found.getCnpj().getValue());
        assertEquals("Metal Exemplo", found.getTradeName());
        boolean exists = inTransaction(em -> new JpaCompanyRepository(em).existsByCnpj(Cnpj.parse("12ABC34501DE35")));
        assertTrue(exists);
    }

    @Test
    @DisplayName("updates names of a persisted company")
    void update() {
        Company saved = save("Antiga Ltda", null, VALID_CNPJS[0]);

        inTransaction(em -> {
            Company company = new JpaCompanyRepository(em).findById(saved.getId()).orElseThrow(AssertionError::new);
            company.rename("Nova Ltda", "Nova");
            return new JpaCompanyRepository(em).save(company);
        });

        Company reloaded = inTransaction(em -> new JpaCompanyRepository(em).findById(saved.getId())).orElseThrow(AssertionError::new);
        assertEquals("Nova Ltda", reloaded.getLegalName());
    }

    @Test
    @DisplayName("the unique constraint turns a duplicate CNPJ into a conflict on cnpj")
    void duplicateCnpj() {
        save("Primeira Ltda", null, VALID_CNPJS[1]);

        ConflictException conflict = assertThrows(ConflictException.class,
                () -> save("Segunda Ltda", null, VALID_CNPJS[1]));

        assertEquals("cnpj", conflict.getField());
    }

    @Test
    @DisplayName("search is case- and accent-insensitive on legal and trade names")
    void searchByName() {
        save("Metalúrgica Exemplo Ltda", null, VALID_CNPJS[0]);
        save("Padaria Central", "Pão Quente", VALID_CNPJS[1]);

        assertEquals("Metalúrgica Exemplo Ltda", names(search("METALURGICA", 0, 20)));
        assertEquals("Padaria Central", names(search("pao", 0, 20)));
    }

    @Test
    @DisplayName("search by the beginning of a formatted CNPJ, letters included")
    void searchByCnpjPrefix() {
        save("Alfa Ltda", null, VALID_CNPJS[2]);
        save("Beta Ltda", null, VALID_CNPJS[0]);

        assertEquals("Alfa Ltda", names(search("12.abc.345", 0, 20)));
        assertEquals("Beta Ltda", names(search("11.222", 0, 20)));
    }

    @Test
    @DisplayName("LIKE wildcards typed by the user are matched literally")
    void wildcardsAreEscaped() {
        save("Alfa Ltda", null, VALID_CNPJS[0]);

        assertEquals(0, search("%", 0, 20).getTotalItems());
        assertEquals(0, search("_", 0, 20).getTotalItems());
    }

    @Test
    @DisplayName("results are ordered by legal name and paginated with totals")
    void pagination() {
        save("Delta Ltda", null, VALID_CNPJS[0]);
        save("Alfa Ltda", null, VALID_CNPJS[1]);
        save("Charlie Ltda", null, VALID_CNPJS[2]);
        save("Bravo Ltda", null, VALID_CNPJS[3]);

        PageResult<Company> second = search(null, 1, 3);

        assertEquals(4, second.getTotalItems());
        assertEquals(2, second.getTotalPages());
        assertEquals("Delta Ltda", names(second));
        assertEquals("Alfa Ltda,Bravo Ltda,Charlie Ltda", names(search(null, 0, 3)));
    }

    @Test
    @DisplayName("an unknown id is empty")
    void unknownId() {
        assertFalse(inTransaction(em -> new JpaCompanyRepository(em).findById(999_999L)).isPresent());
    }

    private static String names(PageResult<Company> page) {
        return page.getItems().stream().map(Company::getLegalName).collect(Collectors.joining(","));
    }
}
