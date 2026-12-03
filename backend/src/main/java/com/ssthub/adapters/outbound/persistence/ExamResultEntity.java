package com.ssthub.adapters.outbound.persistence;

import com.ssthub.domain.exam.ProfessionalConclusion;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.Instant;

/** JPA mapping of {@code exam_result}; keyed by the exam, so an exam has at most one result. */
@Entity
@Table(name = "exam_result")
public class ExamResultEntity {

    @Id
    @Column(name = "exam_id")
    private Long examId;

    @Column(name = "external_reference", nullable = false, length = 30, updatable = false)
    private String externalReference;

    @Enumerated(EnumType.STRING)
    @Column(name = "conclusion", nullable = false, length = 10, updatable = false)
    private ProfessionalConclusion conclusion;

    @Column(name = "result_at", nullable = false, updatable = false)
    private Instant resultAt;

    @Column(name = "professional_id", nullable = false, length = 40, updatable = false)
    private String professionalId;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    protected ExamResultEntity() {
    }

    ExamResultEntity(Long examId, String externalReference, ProfessionalConclusion conclusion, Instant resultAt,
                     String professionalId, Instant receivedAt) {
        this.examId = examId;
        this.externalReference = externalReference;
        this.conclusion = conclusion;
        this.resultAt = resultAt;
        this.professionalId = professionalId;
        this.receivedAt = receivedAt;
    }

    public String getExternalReference() {
        return externalReference;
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
}
