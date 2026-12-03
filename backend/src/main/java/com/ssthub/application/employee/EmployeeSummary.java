package com.ssthub.application.employee;

import com.ssthub.domain.document.Cpf;

import java.time.LocalDate;

/** Read model for employee lists: the employee plus its company's legal name. */
public final class EmployeeSummary {

    private final Long id;
    private final String fullName;
    private final Cpf cpf;
    private final Long companyId;
    private final String companyLegalName;
    private final String jobTitle;
    private final String department;
    private final String registrationNumber;
    private final LocalDate admissionDate;

    public EmployeeSummary(Long id, String fullName, Cpf cpf, Long companyId, String companyLegalName,
                           String jobTitle, String department, String registrationNumber, LocalDate admissionDate) {
        this.id = id;
        this.fullName = fullName;
        this.cpf = cpf;
        this.companyId = companyId;
        this.companyLegalName = companyLegalName;
        this.jobTitle = jobTitle;
        this.department = department;
        this.registrationNumber = registrationNumber;
        this.admissionDate = admissionDate;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public Cpf getCpf() {
        return cpf;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyLegalName() {
        return companyLegalName;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getDepartment() {
        return department;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public LocalDate getAdmissionDate() {
        return admissionDate;
    }
}
