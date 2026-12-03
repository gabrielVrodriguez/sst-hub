package com.ssthub.application.outbox;

import java.time.Instant;

/** Read model of a stored outbox event: identity, aggregate and delivery state. */
public final class OutboxEventView {

    private final String eventId;
    private final String eventType;
    private final String aggregateType;
    private final Long aggregateId;
    private final OutboxEventStatus status;
    private final int attempts;
    private final String lastError;
    private final Instant createdAt;
    private final Instant nextAttemptAt;
    private final Instant processedAt;

    public OutboxEventView(String eventId, String eventType, String aggregateType, Long aggregateId, OutboxEventStatus status,
                           int attempts, String lastError, Instant createdAt, Instant nextAttemptAt, Instant processedAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.status = status;
        this.attempts = attempts;
        this.lastError = lastError;
        this.createdAt = createdAt;
        this.nextAttemptAt = nextAttemptAt;
        this.processedAt = processedAt;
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

    public OutboxEventStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    /** Summary of the last failed attempt, if any. */
    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** When a PENDING event is next due. */
    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    /** Present once the event was delivered. */
    public Instant getProcessedAt() {
        return processedAt;
    }
}
