package com.ssthub.provider.clinic;

import java.time.Duration;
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
    private final Duration responseDelay;

    private SyntheticResult(String reference, Status status, Conclusion conclusion,
                            Instant resultTimestamp, String professionalId, Duration responseDelay) {
        this.reference = Objects.requireNonNull(reference, "reference");
        this.status = Objects.requireNonNull(status, "status");
        this.conclusion = conclusion;
        this.resultTimestamp = resultTimestamp;
        this.professionalId = professionalId;
        this.responseDelay = Objects.requireNonNull(responseDelay, "responseDelay");
    }

    public static SyntheticResult completed(String reference, Conclusion conclusion,
                                            Instant resultTimestamp, String professionalId) {
        return new SyntheticResult(reference, Status.COMPLETED,
                Objects.requireNonNull(conclusion, "conclusion"),
                Objects.requireNonNull(resultTimestamp, "resultTimestamp"),
                Objects.requireNonNull(professionalId, "professionalId"),
                Duration.ZERO);
    }

    public static SyntheticResult pending(String reference) {
        return new SyntheticResult(reference, Status.PENDING, null, null, null, Duration.ZERO);
    }

    /**
     * Deliberately malformed answer for integration tests and demos: COMPLETED without a professional
     * conclusion, which a well-behaved consumer must reject.
     */
    public static SyntheticResult completedWithoutConclusion(String reference, Instant resultTimestamp, String professionalId) {
        return new SyntheticResult(reference, Status.COMPLETED, null, resultTimestamp, professionalId, Duration.ZERO);
    }

    /** The same result, answered only after {@code delay} (simulates a slow clinic). */
    public SyntheticResult delayedBy(Duration delay) {
        return new SyntheticResult(reference, status, conclusion, resultTimestamp, professionalId, delay);
    }

    public String getReference() {
        return reference;
    }

    public Status getStatus() {
        return status;
    }

    /** Present for well-formed completed results. */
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

    /** How long the endpoint waits before answering. */
    public Duration getResponseDelay() {
        return responseDelay;
    }
}
