package com.ssthub.application.outbox;

import java.util.Objects;

/** A claimed event as handed to the publisher: identity, JSON payload and the attempt number. */
public final class OutboxMessage {

    private final String eventId;
    private final String eventType;
    private final String aggregateType;
    private final Long aggregateId;
    private final String payload;
    private final int attempt;

    public OutboxMessage(String eventId, String eventType, String aggregateType, Long aggregateId, String payload, int attempt) {
        this.eventId = Objects.requireNonNull(eventId, "eventId");
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        this.aggregateType = Objects.requireNonNull(aggregateType, "aggregateType");
        this.aggregateId = Objects.requireNonNull(aggregateId, "aggregateId");
        this.payload = Objects.requireNonNull(payload, "payload");
        this.attempt = attempt;
    }

    /** Stable across attempts: consumers deduplicate by it. */
    public String getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public Long getAggregateId() {
        return aggregateId;
    }

    /** JSON document. */
    public String getPayload() {
        return payload;
    }

    /** 1-based number of this delivery attempt; also the fencing token for recording its outcome. */
    public int getAttempt() {
        return attempt;
    }
}
