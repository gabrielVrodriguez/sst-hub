package com.ssthub.domain.aso;

import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.ProfessionalConclusion;

import java.time.Instant;

/** Domain event: an ASO was issued. Carries identifiers and the conclusion only, no personal data. */
public final class AsoIssued {

    public static final String TYPE = "ASO_ISSUED";

    private final Long asoId;
    private final Long examId;
    private final Long employeeId;
    private final Long companyId;
    private final ExamType examType;
    private final ProfessionalConclusion conclusion;
    private final Instant issuedAt;

    AsoIssued(Long asoId, Long examId, Long employeeId, Long companyId, ExamType examType,
              ProfessionalConclusion conclusion, Instant issuedAt) {
        this.asoId = asoId;
        this.examId = examId;
        this.employeeId = employeeId;
        this.companyId = companyId;
        this.examType = examType;
        this.conclusion = conclusion;
        this.issuedAt = issuedAt;
    }

    public Long getAsoId() {
        return asoId;
    }

    public Long getExamId() {
        return examId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public ExamType getExamType() {
        return examType;
    }

    public ProfessionalConclusion getConclusion() {
        return conclusion;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }
}
