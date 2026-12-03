package com.ssthub.application.exam;

import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamType;

import java.time.LocalDate;

/** Read model for exam lists: the exam plus employee and company names (single query). */
public final class ExamSummary {

    private final Long id;
    private final Long employeeId;
    private final String employeeName;
    private final Long companyId;
    private final String companyLegalName;
    private final ExamType type;
    private final LocalDate scheduledDate;
    private final ExamStatus status;
    private final String clinicReference;

    public ExamSummary(Long id, Long employeeId, String employeeName, Long companyId, String companyLegalName,
                       ExamType type, LocalDate scheduledDate, ExamStatus status, String clinicReference) {
        this.id = id;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.companyId = companyId;
        this.companyLegalName = companyLegalName;
        this.type = type;
        this.scheduledDate = scheduledDate;
        this.status = status;
        this.clinicReference = clinicReference;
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

    public ExamType getType() {
        return type;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public ExamStatus getStatus() {
        return status;
    }

    public String getClinicReference() {
        return clinicReference;
    }
}
