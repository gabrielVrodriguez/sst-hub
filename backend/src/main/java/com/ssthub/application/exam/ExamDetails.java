package com.ssthub.application.exam;

import com.ssthub.domain.company.Company;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.exam.ExamStatusChange;
import com.ssthub.domain.exam.OccupationalExam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** An exam with its employee, company, full status history (oldest first) and recent clinic requests. */
public final class ExamDetails {

    private final OccupationalExam exam;
    private final Employee employee;
    private final Company company;
    private final List<ExamStatusChange> history;
    private final List<ClinicRequestEntry> clinicRequests;
    private final Long asoId;

    public ExamDetails(OccupationalExam exam, Employee employee, Company company, List<ExamStatusChange> history,
                       List<ClinicRequestEntry> clinicRequests) {
        this(exam, employee, company, history, clinicRequests, null);
    }

    public ExamDetails(OccupationalExam exam, Employee employee, Company company, List<ExamStatusChange> history,
                       List<ClinicRequestEntry> clinicRequests, Long asoId) {
        this.asoId = asoId;
        this.exam = exam;
        this.employee = employee;
        this.company = company;
        this.history = Collections.unmodifiableList(new ArrayList<>(history));
        this.clinicRequests = Collections.unmodifiableList(new ArrayList<>(clinicRequests));
    }

    /** The exam's ASO, once issued. */
    public Long getAsoId() {
        return asoId;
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

    /** Most recent clinic requests first. */
    public List<ClinicRequestEntry> getClinicRequests() {
        return clinicRequests;
    }
}
