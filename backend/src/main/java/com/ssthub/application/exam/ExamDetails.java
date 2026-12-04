package com.ssthub.application.exam;

import com.ssthub.domain.company.Company;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.exam.ExamStatusChange;
import com.ssthub.domain.exam.OccupationalExam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An exam with its employee, company and full status history (oldest first). */
public final class ExamDetails {

    private final OccupationalExam exam;
    private final Employee employee;
    private final Company company;
    private final List<ExamStatusChange> history;

    public ExamDetails(OccupationalExam exam, Employee employee, Company company, List<ExamStatusChange> history) {
        this.exam = exam;
        this.employee = employee;
        this.company = company;
        this.history = Collections.unmodifiableList(new ArrayList<>(history));
    }

    public OccupationalExam getExam() {
        return exam;
    }

    public Employee getEmployee() {
        return employee;
    }

    public Company getCompany() {
        return company;
    }

    public List<ExamStatusChange> getHistory() {
        return history;
    }
}
