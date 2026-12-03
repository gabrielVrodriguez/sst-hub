package com.ssthub.domain.aso;

import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.ProfessionalConclusion;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** The exam data an ASO attests, as recorded when it was issued. */
public final class AttestedExam {

    private final Long examId;
    private final ExamType type;
    private final LocalDate date;
    private final ProfessionalConclusion conclusion;
    private final Instant resultAt;
    private final String professionalId;
    private final String clinicReference;

    public AttestedExam(Long examId, ExamType type, LocalDate date, ProfessionalConclusion conclusion,
                        Instant resultAt, String professionalId, String clinicReference) {
        this.examId = Objects.requireNonNull(examId, "examId");
        this.type = Objects.requireNonNull(type, "type");
        this.date = Objects.requireNonNull(date, "date");
        this.conclusion = Objects.requireNonNull(conclusion, "conclusion");
        this.resultAt = Objects.requireNonNull(resultAt, "resultAt");
        this.professionalId = Objects.requireNonNull(professionalId, "professionalId");
        this.clinicReference = Objects.requireNonNull(clinicReference, "clinicReference");
    }

    public Long getExamId() {
        return examId;
    }

    public ExamType getType() {
        return type;
    }

    public LocalDate getDate() {
        return date;
    }

    public ProfessionalConclusion getConclusion() {
        return conclusion;
    }

    public Instant getResultAt() {
        return resultAt;
    }

    public String getProfessionalId() {
        return professionalId;
    }

    public String getClinicReference() {
        return clinicReference;
    }
}
