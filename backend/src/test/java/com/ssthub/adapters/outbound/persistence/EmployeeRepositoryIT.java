package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.employee.EmployeeSearchCriteria;
import com.ssthub.application.employee.EmployeeSummary;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployeeRepositoryIT extends PersistenceIT {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);

    private Company metal;
    private Company padaria;

    @BeforeEach
    void companies() {
        metal = CompanyRepositoryIT.save("Metalúrgica Exemplo Ltda", null, "11222333000181");
        padaria = CompanyRepositoryIT.save("Padaria Central", null, "12ABC34501DE35");
    }

    private static Employee save(Company company, String name, String cpf, String registration) {
        Employee employee = Employee.register(company.getId(), Cpf.parse(cpf), new EmployeeDetails(name,
                LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "Operador", "Produção", registration), TODAY);
        return inTransaction(em -> new JpaEmployeeRepository(em).save(employee));
    }

    private static PageResult<EmployeeSummary> search(Long companyId, String term) {
        return inTransaction(em -> new JpaEmployeeRepository(em)
                .search(new EmployeeSearchCriteria(companyId, term), new PageRequest(0, 20)));
    }

    @Test
    @DisplayName("saves an employee and finds it with its company reference")
    void saveAndFind() {
        Employee saved = save(metal, "Ana Souza", "52998224725", "M-1");

        Employee found = inTransaction(em -> new JpaEmployeeRepository(em).findById(saved.getId())).orElseThrow(AssertionError::new);

        assertNotNull(saved.getId());
        assertEquals(metal.getId(), found.getCompanyId());
        assertEquals("52998224725", found.getCpf().getValue());
        assertEquals(LocalDate.of(1990, 5, 10), found.getBirthDate());
    }

    @Test
    @DisplayName("the same CPF can belong to employees of different companies")
    void sameCpfOtherCompany() {
        save(metal, "Ana Souza", "52998224725", null);
        save(padaria, "Ana Souza", "52998224725", null);

        assertEquals(2, search(null, null).getTotalItems());
    }

    @Test
    @DisplayName("a duplicate CPF in the same company is a conflict on cpf")
    void duplicateCpf() {
        save(metal, "Ana Souza", "52998224725", null);

        ConflictException conflict = assertThrows(ConflictException.class,
                () -> save(metal, "Outra Pessoa", "52998224725", null));

        assertEquals("cpf", conflict.getField());
    }

    @Test
    @DisplayName("a duplicate registration number in the same company is a conflict on registrationNumber")
    void duplicateRegistrationNumber() {
        save(metal, "Ana Souza", "52998224725", "M-1");

        ConflictException conflict = assertThrows(ConflictException.class,
                () -> save(metal, "Bruno Lima", "11144477735", "M-1"));

        assertEquals("registrationNumber", conflict.getField());
    }

    @Test
    @DisplayName("several employees without registration number coexist (NULL is not unique)")
    void missingRegistrationNumbers() {
        save(metal, "Ana Souza", "52998224725", null);
        save(metal, "Bruno Lima", "11144477735", null);

        assertEquals(2, search(metal.getId(), null).getTotalItems());
    }

    @Test
    @DisplayName("registration number check can exclude the employee being edited")
    void registrationNumberExcludingSelf() {
        Employee ana = save(metal, "Ana Souza", "52998224725", "M-1");

        boolean usedByAnyone = inTransaction(em -> new JpaEmployeeRepository(em).existsByCompanyAndRegistrationNumber(metal.getId(), "M-1", null));
        boolean usedByOthers = inTransaction(em -> new JpaEmployeeRepository(em).existsByCompanyAndRegistrationNumber(metal.getId(), "M-1", ana.getId()));

        assertTrue(usedByAnyone);
        assertFalse(usedByOthers);
    }

    @Test
    @DisplayName("search filters by company and matches name, CPF prefix or registration number")
    void search() {
        save(metal, "Ana Souza", "52998224725", "M-1");
        save(metal, "Bruno Lima", "11144477735", "M-2");
        save(padaria, "Carla Souza", "12345678909", null);

        assertEquals("Ana Souza,Bruno Lima", names(search(metal.getId(), null)));
        assertEquals("Ana Souza,Carla Souza", names(search(null, "SOUZA")));
        assertEquals("Bruno Lima", names(search(null, "111.444")));
        assertEquals("Bruno Lima", names(search(metal.getId(), "m-2")));
    }

    @Test
    @DisplayName("list items carry the company's legal name from the same query")
    void summaryCarriesCompanyName() {
        save(padaria, "Carla Souza", "12345678909", null);

        EmployeeSummary summary = search(null, null).getItems().get(0);

        assertEquals("Padaria Central", summary.getCompanyLegalName());
        assertEquals("***.456.789-**", summary.getCpf().masked());
    }

    private static String names(PageResult<EmployeeSummary> page) {
        return page.getItems().stream().map(EmployeeSummary::getFullName).collect(Collectors.joining(","));
    }
}
