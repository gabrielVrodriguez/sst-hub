package com.ssthub.adapters.inbound.rest.employee;

import com.ssthub.application.employee.EmployeeWithCompany;
import com.ssthub.domain.employee.Employee;

import java.time.LocalDate;

/** Single-employee representation (detail). This is the only place the full CPF is returned. */
public class EmployeeResponse {

    private Long id;
    private Long companyId;
    private String companyLegalName;
    private String fullName;
    private String cpf;
    private LocalDate birthDate;
    private LocalDate admissionDate;
    private String jobTitle;
    private String department;
    private String registrationNumber;

    public static EmployeeResponse from(EmployeeWithCompany source) {
        Employee employee = source.getEmployee();
        EmployeeResponse response = new EmployeeResponse();
        response.id = employee.getId();
        response.companyId = employee.getCompanyId();
        response.companyLegalName = source.getCompany().getLegalName();
        response.fullName = employee.getFullName();
        response.cpf = employee.getCpf().format();
        response.birthDate = employee.getBirthDate();
        response.admissionDate = employee.getAdmissionDate();
        response.jobTitle = employee.getJobTitle();
        response.department = employee.getDepartment();
        response.registrationNumber = employee.getRegistrationNumber();
        return response;
    }

    public Long getId() {
        return id;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyLegalName() {
        return companyLegalName;
    }

    public String getFullName() {
        return fullName;
    }

    public String getCpf() {
        return cpf;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public LocalDate getAdmissionDate() {
        return admissionDate;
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
}
