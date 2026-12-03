package com.ssthub.application.employee;

import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;

import java.util.Optional;

/** Outbound port for employee persistence. */
public interface EmployeeRepository {

    /**
     * Inserts or updates the employee and returns it with its identifier.
     *
     * @throws com.ssthub.application.common.ConflictException on a CPF or registration number already used in the company
     */
    Employee save(Employee employee);

    Optional<Employee> findById(Long id);

    boolean existsByCompanyAndCpf(Long companyId, Cpf cpf);

    /** Whether another employee of the company (other than {@code excludedEmployeeId}, nullable) uses the number. */
    boolean existsByCompanyAndRegistrationNumber(Long companyId, String registrationNumber, Long excludedEmployeeId);

    /** Employees ordered by full name, with their company name (single query, no N+1). */
    PageResult<EmployeeSummary> search(EmployeeSearchCriteria criteria, PageRequest pageRequest);
}
