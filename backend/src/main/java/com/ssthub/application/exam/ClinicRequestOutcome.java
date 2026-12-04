package com.ssthub.application.exam;

/** What happened when the clinic was asked for an exam result. */
public enum ClinicRequestOutcome {
    COMPLETED,
    PENDING,
    NOT_FOUND,
    UNAVAILABLE,
    INVALID_RESPONSE
}
