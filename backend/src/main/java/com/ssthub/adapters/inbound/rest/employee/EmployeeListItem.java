package com.ssthub.adapters.inbound.rest.employee;

import com.ssthub.application.employee.EmployeeSummary;

import java.time.LocalDate;

/** Employee list item: the CPF is masked ({@code ***.982.247-**}); there is no full CPF field. */
public class EmployeeListItem {

    private Long id;
    private String fullName;
    private String maskedCpf;
    private Long companyId;
    private String companyLegalName;
    private String jobTitle;
    private String department;
    private String registrationNumber;
    private LocalDate admissionDate;

    public static EmployeeListItem from(EmployeeSummary summary) {
        EmployeeListItem item = new EmployeeListItem();
        item.id = summary.getId();
        item.fullName = summary.getFullName();
        item.maskedCpf = summary.getCpf().masked();
        item.companyId = summary.getCompanyId();
        item.companyLegalName = summary.getCompanyLegalName();
        item.jobTitle = summary.getJobTitle();
        item.department = summary.getDepartment();
        item.registrationNumber = summary.getRegistrationNumber();
        item.admissionDate = summary.getAdmissionDate();
        return item;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getMaskedCpf() {
        return maskedCpf;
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
