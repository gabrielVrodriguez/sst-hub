package com.ssthub.provider.clinic;

import java.time.Instant;
import java.util.Objects;

/**
 * A synthetic exam result held by the mock clinic.
 *
 * <p>Kept independent from the generated SOAP types so the catalog does not depend on
 * the transport contract; the endpoint maps it at the boundary.
 */
public final class SyntheticResult {

    public enum Status { COMPLETED, PENDING }

    public enum Conclusion { FIT, UNFIT }

    private final String reference;
    private final Status status;
    private final Conclusion conclusion;
    private final Instant resultTimestamp;
    private final String professionalId;

    private SyntheticResult(String reference, Status status, Conclusion conclusion,
                            Instant resultTimestamp, String professionalId) {
        this.reference = Objects.requireNonNull(reference, "reference");
        this.status = Objects.requireNonNull(status, "status");
        this.conclusion = conclusion;
        this.resultTimestamp = resultTimestamp;
        this.professionalId = professionalId;
    }

    public static SyntheticResult completed(String reference, Conclusion conclusion,
                                            Instant resultTimestamp, String professionalId) {
        return new SyntheticResult(reference, Status.COMPLETED,
                Objects.requireNonNull(conclusion, "conclusion"),
                Objects.requireNonNull(resultTimestamp, "resultTimestamp"),
                Objects.requireNonNull(professionalId, "professionalId"));
    }

    public static SyntheticResult pending(String reference) {
        return new SyntheticResult(reference, Status.PENDING, null, null, null);
    }

    public String getReference() {
        return reference;
    }

    public Status getStatus() {
        return status;
    }

    /** Present only for completed results. */
    public Conclusion getConclusion() {
        return conclusion;
    }

    /** Present only for completed results. */
    public Instant getResultTimestamp() {
        return resultTimestamp;
    }

    /** Present only for completed results. */
    public String getProfessionalId() {
        return professionalId;
    }
}
