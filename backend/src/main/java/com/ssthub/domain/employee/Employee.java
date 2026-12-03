package com.ssthub.domain.employee;

import com.ssthub.domain.Violations;
import com.ssthub.domain.document.Cpf;

import java.time.LocalDate;
import java.util.Objects;

/**
 * An employee of a company.
 *
 * <p>Invariants: the company and the CPF never change after registration; the birth date is in
 * the past; the employee is at least {@value #MINIMUM_ADMISSION_AGE} years old on the admission
 * date (minimum legal working age for apprentices in Brazil). Admission may be in the future,
 * because admission exams happen before admission. The company is referenced by identifier, not
 * by object: it is another aggregate.
 */
public class Employee {

    public static final int MINIMUM_ADMISSION_AGE = 14;

    private final Long id;
    private final Long companyId;
    private final Cpf cpf;
    private String fullName;
    private LocalDate birthDate;
    private LocalDate admissionDate;
    private String jobTitle;
    private String department;
    private String registrationNumber;

    private Employee(Long id, Long companyId, Cpf cpf) {
        this.id = id;
        this.companyId = companyId;
        this.cpf = cpf;
    }

    /**
     * Registers a new employee.
     *
     * @param today reference date for the date rules, supplied by the caller (clock-independent domain)
     */
    public static Employee register(Long companyId, Cpf cpf, EmployeeDetails details, LocalDate today) {
        Violations violations = new Violations();
        if (companyId == null) {
            violations.add("companyId", "Empresa é obrigatória.");
        }
        Employee employee = new Employee(null, companyId, Objects.requireNonNull(cpf, "cpf"));
        employee.apply(details, today, violations);
        return employee;
    }

    /** Rebuilds a persisted employee without re-running registration rules. */
    public static Employee restore(Long id, Long companyId, Cpf cpf, EmployeeDetails details) {
        Employee employee = new Employee(Objects.requireNonNull(id, "id"),
                Objects.requireNonNull(companyId, "companyId"), Objects.requireNonNull(cpf, "cpf"));
        employee.fullName = details.getFullName();
        employee.birthDate = details.getBirthDate();
        employee.admissionDate = details.getAdmissionDate();
        employee.jobTitle = details.getJobTitle();
        employee.department = details.getDepartment();
        employee.registrationNumber = details.getRegistrationNumber();
        return employee;
    }

    /** Updates the mutable data; company and CPF are immutable. */
    public void update(EmployeeDetails details, LocalDate today) {
        apply(details, today, new Violations());
    }

    private void apply(EmployeeDetails details, LocalDate today, Violations violations) {
        Objects.requireNonNull(today, "today");
        String validName = violations.requireText("fullName", details.getFullName(), 3, 150, "Nome completo");
        String validJobTitle = violations.requireText("jobTitle", details.getJobTitle(), 1, 100, "Cargo");
        String validDepartment = violations.requireText("department", details.getDepartment(), 1, 100, "Setor");
        String validRegistration = violations.optionalText("registrationNumber", details.getRegistrationNumber(), 30, "Matrícula");

        LocalDate birth = details.getBirthDate();
        LocalDate admission = details.getAdmissionDate();
        if (birth == null) {
            violations.add("birthDate", "Data de nascimento é obrigatória.");
        } else if (!birth.isBefore(today)) {
            violations.add("birthDate", "Data de nascimento deve estar no passado.");
        }
        if (admission == null) {
            violations.add("admissionDate", "Data de admissão é obrigatória.");
        } else if (birth != null && admission.isBefore(birth.plusYears(MINIMUM_ADMISSION_AGE))) {
            violations.add("admissionDate", "O funcionário deve ter ao menos " + MINIMUM_ADMISSION_AGE
                    + " anos na data de admissão.");
        }
        violations.throwIfAny();

        this.fullName = validName;
        this.birthDate = birth;
        this.admissionDate = admission;
        this.jobTitle = validJobTitle;
        this.department = validDepartment;
        this.registrationNumber = validRegistration;
    }

    public Long getId() {
        return id;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public Cpf getCpf() {
        return cpf;
    }

    public String getFullName() {
        return fullName;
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

    /** Optional; {@code null} when not informed. */
    public String getRegistrationNumber() {
        return registrationNumber;
    }
}
