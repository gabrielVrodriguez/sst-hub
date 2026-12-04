package com.ssthub.application.outbox;

import java.time.Instant;

/** Read model of a stored outbox event: identity and delivery state. */
public final class OutboxEventView {

    private final String eventId;
    private final String eventType;
    private final OutboxEventStatus status;
    private final int attempts;
    private final String lastError;
    private final Instant createdAt;
    private final Instant processedAt;

    public OutboxEventView(String eventId, String eventType, OutboxEventStatus status, int attempts, String lastError,
                           Instant createdAt, Instant processedAt) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.status = status;
        this.attempts = attempts;
        this.lastError = lastError;
        this.createdAt = createdAt;
        this.processedAt = processedAt;
    }

    public String getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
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

    /** Present once the event was delivered. */
    public Instant getProcessedAt() {
        return processedAt;
    }
}
