package com.ssthub.adapters.inbound.rest.employee;

import com.ssthub.adapters.inbound.rest.validation.OnCreate;
import com.ssthub.adapters.inbound.rest.validation.ValidCpf;
import com.ssthub.application.employee.EmployeeCommand;
import com.ssthub.domain.employee.EmployeeDetails;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Body of POST /api/employees and PUT /api/employees/{id}. Company and CPF are required only on
 * creation; on update they may be sent but cannot change. Dates use ISO format ({@code yyyy-MM-dd}).
 */
public class EmployeeRequest {

    @NotNull(groups = OnCreate.class, message = "Empresa é obrigatória.")
    private Long companyId;

    @NotBlank(groups = OnCreate.class, message = "CPF é obrigatório.")
    @ValidCpf
    private String cpf;

    @NotBlank(message = "Nome completo é obrigatório.")
    @Size(max = 150, message = "Nome completo deve ter no máximo 150 caracteres.")
    private String fullName;

    @NotNull(message = "Data de nascimento é obrigatória.")
    private LocalDate birthDate;

    @NotNull(message = "Data de admissão é obrigatória.")
    private LocalDate admissionDate;

    @NotBlank(message = "Cargo é obrigatório.")
    @Size(max = 100, message = "Cargo deve ter no máximo 100 caracteres.")
    private String jobTitle;

    @NotBlank(message = "Setor é obrigatório.")
    @Size(max = 100, message = "Setor deve ter no máximo 100 caracteres.")
    private String department;

    @Size(max = 30, message = "Matrícula deve ter no máximo 30 caracteres.")
    private String registrationNumber;

    public EmployeeCommand toCommand() {
        return new EmployeeCommand(companyId, cpf,
                new EmployeeDetails(fullName, birthDate, admissionDate, jobTitle, department, registrationNumber));
    }

    public Long getCompanyId() {
        return companyId;
    }

    public void setCompanyId(Long companyId) {
        this.companyId = companyId;
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = cpf;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public LocalDate getAdmissionDate() {
        return admissionDate;
    }

    public void setAdmissionDate(LocalDate admissionDate) {
        this.admissionDate = admissionDate;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getRegistrationNumber() {
        return registrationNumber;
    }

    public void setRegistrationNumber(String registrationNumber) {
        this.registrationNumber = registrationNumber;
    }
}
