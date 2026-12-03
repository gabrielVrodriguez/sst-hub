package com.ssthub.adapters.inbound.rest.aso;

import com.ssthub.domain.aso.Aso;

import java.time.Instant;
import java.time.LocalDate;

/** One row of the ASO list. */
public class AsoListItem {

    private Long id;
    private Long examId;
    private Long employeeId;
    private String employeeName;
    private Long companyId;
    private String companyLegalName;
    private String examType;
    private LocalDate examDate;
    private String conclusion;
    private Instant issuedAt;

    public static AsoListItem from(Aso aso) {
        AsoListItem item = new AsoListItem();
        item.id = aso.getId();
        item.examId = aso.getExam().getExamId();
        item.employeeId = aso.getWorker().getEmployeeId();
        item.employeeName = aso.getWorker().getName();
        item.companyId = aso.getWorker().getCompanyId();
        item.companyLegalName = aso.getWorker().getCompanyLegalName();
        item.examType = aso.getExam().getType().name();
        item.examDate = aso.getExam().getDate();
        item.conclusion = aso.getExam().getConclusion().name();
        item.issuedAt = aso.getIssuedAt();
        return item;
    }

    public Long getId() {
        return id;
    }

    public Long getExamId() {
        return examId;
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

    public LocalDate getExamDate() {
        return examDate;
    }

    public String getConclusion() {
        return conclusion;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }
}
