package com.ssthub.application.outbox;

/** Mode and counters of the simulated integration target. */
public final class TargetStatus {

    private final TargetMode mode;
    private final long received;
    private final long duplicatesIgnored;

    public TargetStatus(TargetMode mode, long received, long duplicatesIgnored) {
        this.mode = mode;
        this.received = received;
        this.duplicatesIgnored = duplicatesIgnored;
    }

    public TargetMode getMode() {
        return mode;
    }

    /** Distinct events received (one receipt per event id). */
    public long getReceived() {
        return received;
    }

    /** Repeated deliveries recognized by event id and not applied again. */
    public long getDuplicatesIgnored() {
        return duplicatesIgnored;
    }
}
