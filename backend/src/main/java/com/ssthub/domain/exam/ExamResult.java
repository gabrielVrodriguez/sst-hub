package com.ssthub.domain.exam;

import java.time.Instant;
import java.util.Objects;

/** A validated clinic result: every field is required. */
public final class ExamResult {

    private final String externalReference;
    private final ProfessionalConclusion conclusion;
    private final Instant resultAt;
    private final String professionalId;

    public ExamResult(String externalReference, ProfessionalConclusion conclusion, Instant resultAt, String professionalId) {
        this.externalReference = Objects.requireNonNull(externalReference, "externalReference");
        this.conclusion = Objects.requireNonNull(conclusion, "conclusion");
        this.resultAt = Objects.requireNonNull(resultAt, "resultAt");
        this.professionalId = Objects.requireNonNull(professionalId, "professionalId");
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
