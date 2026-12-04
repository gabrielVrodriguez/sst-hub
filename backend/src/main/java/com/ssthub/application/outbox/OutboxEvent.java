package com.ssthub.application.outbox;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * An integration event to be written to the outbox in the same transaction as the business change
 * that produced it. The event id is generated here, once, so every delivery attempt of the event
 * carries the same id (consumers deduplicate by it).
 */
public final class OutboxEvent {

    private final String eventId;
    private final String eventType;
    private final String aggregateType;
    private final Long aggregateId;
    private final Instant occurredAt;
    private final Map<String, Object> payload;

    private OutboxEvent(String eventId, String eventType, String aggregateType, Long aggregateId,
                        Instant occurredAt, Map<String, Object> payload) {
        this.eventId = Objects.requireNonNull(eventId, "eventId");
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        this.aggregateType = Objects.requireNonNull(aggregateType, "aggregateType");
        this.aggregateId = Objects.requireNonNull(aggregateId, "aggregateId");
        this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt");
        this.payload = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(payload, "payload")));
    }

    /** A new event with a random (version 4) UUID. The payload must hold JSON-friendly values only. */
    public static OutboxEvent create(String eventType, String aggregateType, Long aggregateId,
                                     Instant occurredAt, Map<String, Object> payload) {
        return new OutboxEvent(UUID.randomUUID().toString(), eventType, aggregateType, aggregateId, occurredAt, payload);
    }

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

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Map<String, Object> getPayload() {
        return payload;
    }
}
