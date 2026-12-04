package com.ssthub.adapters.inbound.rest.exam;

import com.ssthub.application.exam.ExamSummary;

import java.time.LocalDate;

/** Exam list item with employee and company names. */
public class ExamListItem {

    private Long id;
    private Long employeeId;
    private String employeeName;
    private Long companyId;
    private String companyLegalName;
    private String examType;
    private LocalDate scheduledDate;
    private String status;
    private String clinicReference;

    public static ExamListItem from(ExamSummary summary) {
        ExamListItem item = new ExamListItem();
        item.id = summary.getId();
        item.employeeId = summary.getEmployeeId();
        item.employeeName = summary.getEmployeeName();
        item.companyId = summary.getCompanyId();
        item.companyLegalName = summary.getCompanyLegalName();
        item.examType = summary.getType().name();
        item.scheduledDate = summary.getScheduledDate();
        item.status = summary.getStatus().name();
        item.clinicReference = summary.getClinicReference();
        return item;
    }

    public Long getId() {
        return id;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyLegalName() {
        return companyLegalName;
    }

    public String getExamType() {
        return examType;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public String getStatus() {
        return status;
    }

    public String getClinicReference() {
        return clinicReference;
    }
}
