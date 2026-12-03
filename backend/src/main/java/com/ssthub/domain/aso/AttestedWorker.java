package com.ssthub.domain.aso;

import java.util.Objects;

/** The worker (and employer) an ASO refers to, as registered when it was issued. */
public final class AttestedWorker {

    private final Long employeeId;
    private final String name;
    private final String jobTitle;
    private final String department;
    private final Long companyId;
    private final String companyLegalName;
    private final String companyCnpj;

    public AttestedWorker(Long employeeId, String name, String jobTitle, String department,
                          Long companyId, String companyLegalName, String companyCnpj) {
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId");
        this.name = Objects.requireNonNull(name, "name");
        this.jobTitle = Objects.requireNonNull(jobTitle, "jobTitle");
        this.department = Objects.requireNonNull(department, "department");
        this.companyId = Objects.requireNonNull(companyId, "companyId");
        this.companyLegalName = Objects.requireNonNull(companyLegalName, "companyLegalName");
        this.companyCnpj = Objects.requireNonNull(companyCnpj, "companyCnpj");
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getName() {
        return name;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getDepartment() {
        return department;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyLegalName() {
        return companyLegalName;
    }

    /** Normalized CNPJ (14 characters, letters allowed in the base). */
    public String getCompanyCnpj() {
        return companyCnpj;
    }
}
