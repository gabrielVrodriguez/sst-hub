package com.ssthub.application.employee;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.company.CompanyRepository;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    /** 2026-12-02 in São Paulo. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-02T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    private static final Cpf CPF = Cpf.parse("529.982.247-25");
    private static final Company COMPANY = Company.restore(1L, Cnpj.parse("11.222.333/0001-81"), "Metalúrgica Exemplo Ltda", null);

    @Mock
    private EmployeeRepository employees;

    @Mock
    private CompanyRepository companies;

    private EmployeeService service() {
        return new EmployeeService(employees, companies, CLOCK);
    }

    private static EmployeeDetails details(String registrationNumber) {
        return new EmployeeDetails("Ana Souza", LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6),
                "Soldadora", "Produção", registrationNumber);
    }

    private static Employee stored() {
        return Employee.restore(5L, 1L, CPF, details("M-1"));
    }

    @Test
    @DisplayName("registers an employee of an existing company")
    void register() {
        when(companies.findById(1L)).thenReturn(Optional.of(COMPANY));
        when(employees.existsByCompanyAndCpf(1L, CPF)).thenReturn(false);
        when(employees.existsByCompanyAndRegistrationNumber(1L, "M-1", null)).thenReturn(false);
        when(employees.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        EmployeeWithCompany result = service().register(new EmployeeCommand(1L, "529.982.247-25", details("M-1")));

        assertEquals("52998224725", result.getEmployee().getCpf().getValue());
        assertSame(COMPANY, result.getCompany());
    }

    @Test
    @DisplayName("an unknown company is a validation error on companyId")
    void unknownCompany() {
        when(companies.findById(42L)).thenReturn(Optional.empty());

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> service().register(new EmployeeCommand(42L, "529.982.247-25", details(null))));

        assertEquals("companyId", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("a missing company is a validation error on companyId")
    void missingCompany() {
        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> service().register(new EmployeeCommand(null, "529.982.247-25", details(null))));

        assertEquals("companyId", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("a CPF already used in the same company is a conflict on cpf")
    void duplicateCpf() {
        when(companies.findById(1L)).thenReturn(Optional.of(COMPANY));
        when(employees.existsByCompanyAndCpf(1L, CPF)).thenReturn(true);

        ConflictException conflict = assertThrows(ConflictException.class,
                () -> service().register(new EmployeeCommand(1L, "52998224725", details(null))));

        assertEquals("cpf", conflict.getField());
        verify(employees, never()).save(any());
    }

    @Test
    @DisplayName("a registration number already used in the company is a conflict on registrationNumber")
    void duplicateRegistrationNumber() {
        when(companies.findById(1L)).thenReturn(Optional.of(COMPANY));
        when(employees.existsByCompanyAndCpf(1L, CPF)).thenReturn(false);
        when(employees.existsByCompanyAndRegistrationNumber(1L, "M-1", null)).thenReturn(true);

        ConflictException conflict = assertThrows(ConflictException.class,
                () -> service().register(new EmployeeCommand(1L, "52998224725", details("M-1"))));

        assertEquals("registrationNumber", conflict.getField());
    }

    @Test
    @DisplayName("the age rule uses today's date from the injected clock")
    void ageRuleUsesClock() {
        when(companies.findById(1L)).thenReturn(Optional.of(COMPANY));
        EmployeeDetails underage = new EmployeeDetails("Joana", LocalDate.of(2013, 1, 1), LocalDate.of(2026, 12, 1),
                "Aprendiz", "Administração", null);

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> service().register(new EmployeeCommand(1L, "52998224725", underage)));

        assertEquals("admissionDate", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("update keeps company and CPF, and checks the registration number excluding itself")
    void update() {
        Employee employee = stored();
        when(employees.findById(5L)).thenReturn(Optional.of(employee));
        when(employees.existsByCompanyAndRegistrationNumber(1L, "M-2", 5L)).thenReturn(false);
        when(employees.save(employee)).thenReturn(employee);
        when(companies.findById(1L)).thenReturn(Optional.of(COMPANY));

        EmployeeWithCompany result = service().update(5L, new EmployeeCommand(1L, "529.982.247-25", details("M-2")));

        assertEquals("M-2", result.getEmployee().getRegistrationNumber());
        verify(employees).existsByCompanyAndRegistrationNumber(1L, "M-2", 5L);
    }

    @Test
    @DisplayName("update cannot move the employee to another company")
    void updateCannotChangeCompany() {
        when(employees.findById(5L)).thenReturn(Optional.of(stored()));

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> service().update(5L, new EmployeeCommand(2L, null, details(null))));

        assertEquals("companyId", error.getViolations().get(0).getField());
        verify(employees, never()).save(any());
    }

    @Test
    @DisplayName("update cannot change the CPF")
    void updateCannotChangeCpf() {
        when(employees.findById(5L)).thenReturn(Optional.of(stored()));

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> service().update(5L, new EmployeeCommand(null, "111.444.777-35", details(null))));

        assertEquals("cpf", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("an unknown employee is not found")
    void notFound() {
        when(employees.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service().get(9L));
    }
}
