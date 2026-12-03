package com.ssthub.application.employee;

import com.ssthub.domain.company.Company;
import com.ssthub.domain.employee.Employee;

/** An employee together with the company it belongs to (detail view). */
public final class EmployeeWithCompany {

    private final Employee employee;
    private final Company company;

    public EmployeeWithCompany(Employee employee, Company company) {
        this.employee = employee;
        this.company = company;
    }

    public Employee getEmployee() {
        return employee;
    }

    public Company getCompany() {
        return company;
    }
}
