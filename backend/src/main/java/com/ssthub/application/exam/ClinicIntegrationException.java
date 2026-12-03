package com.ssthub.application.exam;

/** A clinic request that did not produce a usable answer; the exam must stay unchanged. */
public abstract class ClinicIntegrationException extends RuntimeException {

    protected ClinicIntegrationException(String message) {
        super(message);
    }

    /** Outcome recorded in the clinic request log. */
    public abstract ClinicRequestOutcome getOutcome();
}
