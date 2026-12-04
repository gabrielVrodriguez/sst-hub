package com.ssthub.application.outbox;

/** Behavior of the simulated integration target (demonstrations and tests). */
public enum TargetMode {
    /** Receives every delivery. */
    NORMAL,
    /** Every delivery fails before reaching the target. */
    UNAVAILABLE,
    /** The first delivery of each event is received, but its acknowledgement is lost (reported as failed). */
    ACK_LOST
}
