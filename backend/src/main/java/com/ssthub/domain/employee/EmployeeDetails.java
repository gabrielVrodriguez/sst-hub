package com.ssthub.domain.employee;

import java.time.LocalDate;

/** The mutable data of an employee, validated by {@link Employee}. */
public final class EmployeeDetails {

    private final String fullName;
    private final LocalDate birthDate;
    private final LocalDate admissionDate;
    private final String jobTitle;
    private final String department;
    private final String registrationNumber;

    public EmployeeDetails(String fullName, LocalDate birthDate, LocalDate admissionDate,
                           String jobTitle, String department, String registrationNumber) {
        this.fullName = fullName;
        this.birthDate = birthDate;
        this.admissionDate = admissionDate;
        this.jobTitle = jobTitle;
        this.department = department;
        this.registrationNumber = registrationNumber;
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

    public String getRegistrationNumber() {
        return registrationNumber;
    }
}
