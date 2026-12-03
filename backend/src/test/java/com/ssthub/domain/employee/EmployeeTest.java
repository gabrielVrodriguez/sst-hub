package com.ssthub.domain.employee;

import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.FieldViolation;
import com.ssthub.domain.document.Cpf;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EmployeeTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 2);
    private static final Cpf CPF = Cpf.parse("529.982.247-25");

    /** User input, with surrounding spaces to exercise trimming. */
    private static EmployeeDetails details(LocalDate birth, LocalDate admission) {
        return new EmployeeDetails(" Ana Souza ", birth, admission, " Soldadora ", " Produção ", "  ");
    }

    /** Data as stored in the database (already normalized), used to restore persisted employees. */
    private static EmployeeDetails stored() {
        return new EmployeeDetails("Ana Souza", LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6),
                "Soldadora", "Produção", null);
    }

    @Test
    @DisplayName("registration trims text and treats a blank registration number as absent")
    void register() {
        Employee employee = Employee.register(1L, CPF,
                details(LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6)), TODAY);

        assertNull(employee.getId());
        assertEquals(1L, employee.getCompanyId());
        assertEquals("Ana Souza", employee.getFullName());
        assertEquals("Soldadora", employee.getJobTitle());
        assertEquals("Produção", employee.getDepartment());
        assertNull(employee.getRegistrationNumber());
    }

    @Test
    @DisplayName("admission exactly on the 14th birthday is allowed")
    void admissionOnFourteenthBirthday() {
        LocalDate birth = LocalDate.of(2010, 3, 15);

        assertDoesNotThrow(() -> Employee.register(1L, CPF, details(birth, LocalDate.of(2024, 3, 15)), TODAY));
    }

    @Test
    @DisplayName("admission one day before the 14th birthday is rejected on admissionDate")
    void admissionBeforeFourteenthBirthday() {
        LocalDate birth = LocalDate.of(2010, 3, 15);

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> Employee.register(1L, CPF, details(birth, LocalDate.of(2024, 3, 14)), TODAY));

        assertEquals("admissionDate", fields(error));
    }

    @Test
    @DisplayName("an admission date in the future is allowed (pre-admission exams)")
    void futureAdmission() {
        assertDoesNotThrow(() -> Employee.register(1L, CPF,
                details(LocalDate.of(1995, 1, 1), TODAY.plusMonths(1)), TODAY));
    }

    @Test
    @DisplayName("a birth date today or in the future is rejected")
    void birthDateNotInPast() {
        DomainValidationException today = assertThrows(DomainValidationException.class,
                () -> Employee.register(1L, CPF, details(TODAY, TODAY.plusYears(20)), TODAY));
        DomainValidationException future = assertThrows(DomainValidationException.class,
                () -> Employee.register(1L, CPF, details(TODAY.plusDays(1), TODAY.plusYears(20)), TODAY));

        assertEquals("birthDate", fields(today));
        assertEquals("birthDate", fields(future));
    }

    @Test
    @DisplayName("missing company, name, dates, job title and department are all reported")
    void missingFields() {
        EmployeeDetails empty = new EmployeeDetails(null, null, null, "", null, null);

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> Employee.register(null, CPF, empty, TODAY));

        assertEquals("companyId,fullName,jobTitle,department,birthDate,admissionDate", fields(error));
    }

    @Test
    @DisplayName("an update changes the mutable data and keeps company and CPF")
    void update() {
        Employee employee = Employee.restore(5L, 1L, CPF, stored());

        employee.update(new EmployeeDetails("Ana Souza Lima", LocalDate.of(1990, 5, 10),
                LocalDate.of(2020, 1, 6), "Supervisora", "Produção", "M-0042"), TODAY);

        assertEquals("Supervisora", employee.getJobTitle());
        assertEquals("M-0042", employee.getRegistrationNumber());
        assertEquals(1L, employee.getCompanyId());
        assertEquals(CPF, employee.getCpf());
    }

    @Test
    @DisplayName("an invalid update leaves the employee unchanged")
    void invalidUpdateKeepsState() {
        Employee employee = Employee.restore(5L, 1L, CPF, stored());

        assertThrows(DomainValidationException.class, () -> employee.update(
                new EmployeeDetails("", LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "X", "Y", null), TODAY));

        assertEquals("Ana Souza", employee.getFullName());
    }

    private static String fields(DomainValidationException error) {
        return error.getViolations().stream().map(FieldViolation::getField).collect(Collectors.joining(","));
    }
}
