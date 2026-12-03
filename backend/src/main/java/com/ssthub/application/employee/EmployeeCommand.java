package com.ssthub.application.employee;

import com.ssthub.domain.employee.EmployeeDetails;

/**
 * Input for registering or updating an employee. On update, {@code companyId} and {@code cpf} are
 * optional and, when present, must match the stored values (they cannot change).
 */
public final class EmployeeCommand {

    private final Long companyId;
    private final String cpf;
    private final EmployeeDetails details;

    public EmployeeCommand(Long companyId, String cpf, EmployeeDetails details) {
        this.companyId = companyId;
        this.cpf = cpf;
        this.details = details;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCpf() {
        return cpf;
    }

    public EmployeeDetails getDetails() {
        return details;
    }
}
