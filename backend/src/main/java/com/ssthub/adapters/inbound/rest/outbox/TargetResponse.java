package com.ssthub.adapters.inbound.rest.outbox;

import com.ssthub.application.outbox.TargetStatus;

/** Mode and counters of the simulated S-2220 receiver. */
public class TargetResponse {

    private String mode;
    private long received;
    private long duplicatesIgnored;

    public static TargetResponse from(TargetStatus status) {
        TargetResponse response = new TargetResponse();
        response.mode = status.getMode().name();
        response.received = status.getReceived();
        response.duplicatesIgnored = status.getDuplicatesIgnored();
        return response;
    }

    public String getMode() {
        return mode;
    }

    public long getReceived() {
        return received;
    }

    public long getDuplicatesIgnored() {
        return duplicatesIgnored;
    }
}
