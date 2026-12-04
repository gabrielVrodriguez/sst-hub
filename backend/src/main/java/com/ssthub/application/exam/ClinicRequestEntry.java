package com.ssthub.application.exam;

import java.time.Instant;

/** One logged request to the clinic. */
public final class ClinicRequestEntry {

    private final Instant requestedAt;
    private final ClinicRequestOutcome outcome;
    private final long durationMillis;
    private final String summary;

    public ClinicRequestEntry(Instant requestedAt, ClinicRequestOutcome outcome, long durationMillis, String summary) {
        this.requestedAt = requestedAt;
        this.outcome = outcome;
        this.durationMillis = durationMillis;
        this.summary = summary;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public ClinicRequestOutcome getOutcome() {
        return outcome;
    }

    public long getDurationMillis() {
        return durationMillis;
    }

    public String getSummary() {
        return summary;
    }
}
